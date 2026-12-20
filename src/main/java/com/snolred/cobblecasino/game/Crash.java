package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * 엘리트라 크래시 (크래시 발사대). 여럿이 한 판에 같이 탄다.
 * 첫 칩이 놓이면 10초 뒤(또는 모두 준비하면 바로) 날아오르고, 배수가 1.00배부터 오르다 폭죽이 터지는 순간 추락한다.
 * 그 전에 '착지하기'를 누른 사람(또는 자동 착지 배수에 닿은 사람)만 판돈 × 배수를 받는다.
 * 추락 배수 = 0.97 ÷ (0~1 난수) → 어떤 배수 m 이상 버틸 확률이 0.97/m 이라 어느 배수에서 내려도 환수율 97%.
 */
public final class Crash {
    private Crash() {}

    public static final long[] UNITS = {10, 50, 100, 500, 1000};
    /** 자동 착지 배수 (0 = 끔) */
    public static final double[] AUTO = {0, 1.5, 2, 3, 5, 10};
    public static final double EDGE = 0.97, MAX = 100.0, GROWTH = 0.08;
    public static final int BET_SECONDS = 10, SHOW_TICKS = 80;

    public enum Phase { WAIT, BETTING, FLYING, CRASHED }

    public static final class Seat {
        public final String name;
        public long bet;
        public double auto;
        public boolean ready;
        public Wager.@Nullable Stake stake;
        /** 착지한 배수 (0 = 아직 / 못 함) */
        public double cashed;
        public long payout;

        Seat(String name) {
            this.name = name;
        }
    }

    private static final Map<String, Round> ROUNDS = new HashMap<>();

    public static Round get(ServerLevel level, BlockPos pos) {
        return ROUNDS.computeIfAbsent(House.key(level, pos), k -> new Round(level, pos));
    }

    /** 경과 틱 → 배수 (소수 둘째 자리 내림) */
    public static double mult(long ticks) {
        double m = Math.exp(GROWTH * ticks / 20.0);
        return Math.min(MAX, Math.floor(m * 100.0 + 1e-9) / 100.0);
    }

    /** 이 배수에 닿는 틱 */
    public static long ticksTo(double m) {
        if (m <= 1.0) return 0;
        return (long) Math.ceil(Math.log(m) / GROWTH * 20.0 - 1e-9);
    }

    /** 추락 배수 */
    public static double rollCrash(net.minecraft.util.RandomSource r) {
        double u = r.nextDouble();
        double c = EDGE / (1.0 - u);
        c = Math.floor(c * 100.0) / 100.0;
        return Math.max(1.0, Math.min(MAX, c));
    }

    public static final class Round {
        public final ServerLevel level;
        public final BlockPos pos;
        public Phase phase = Phase.WAIT;
        public long deadline = -1, start = -1, crashTick = -1, showUntil = -1;
        public double crashAt = 1.0;
        public int roundId;
        public final Map<UUID, Seat> seats = new LinkedHashMap<>();
        /** 지난 판 결과 (화면 목록용) */
        public final Map<UUID, Seat> last = new LinkedHashMap<>();
        public final Map<UUID, String> lastMsg = new HashMap<>();
        public final Deque<Double> history = new ArrayDeque<>();

        Round(ServerLevel level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        public long now() {
            return level.getGameTime();
        }

        public long elapsed() {
            return start < 0 ? 0 : Math.max(0, now() - start);
        }

        public double current() {
            if (phase == Phase.CRASHED) return crashAt;
            if (phase != Phase.FLYING) return 1.0;
            return Math.min(mult(elapsed()), crashAt);
        }

        public int secondsLeft() {
            return deadline < 0 ? -1 : (int) Math.max(0, (deadline - now() + 19) / 20);
        }

        public @Nullable String bet(ServerPlayer sp, long amount) {
            boolean all = amount == Wager.ALL_IN;
            boolean unit = all;
            for (long u : UNITS) unit |= u == amount;
            if (!unit) return "";
            if (phase == Phase.FLYING) return "날아가는 중이에요. 다음 판에 거세요";
            BankData d = BankData.get(level.getServer());
            long max = Wager.maxBet(d, sp);
            if (all) {
                Seat cur = seats.get(sp.getUUID());
                long already = cur == null ? 0 : cur.bet;
                amount = Wager.allInRoom(sp, max, already);
                if (amount <= 0) return Wager.allInBlocked(sp, max, already);
                AllIn.intend(sp);
            }
            Seat s = seats.computeIfAbsent(sp.getUUID(), u -> new Seat(sp.getName().getString()));
            if (s.bet + amount > max) return "지금 등급은 한 판에 " + fmt(max) + "칩까지예요";
            if (s.bet + amount > Wager.available(sp)) return "가진 칩이 모자라요";
            s.bet += amount;
            s.ready = false;
            if (phase == Phase.WAIT) {
                phase = Phase.BETTING;
                deadline = now() + BET_SECONDS * 20L;
            }
            return null;
        }

        public void clear(UUID u) {
            if (phase == Phase.FLYING) return;
            AllIn.cancel(u);
            seats.remove(u);
            if (seats.isEmpty() && phase == Phase.BETTING) {
                phase = Phase.WAIT;
                deadline = -1;
            }
        }

        public void setAuto(UUID u, double a) {
            Seat s = seats.get(u);
            if (s != null && s.cashed == 0) s.auto = a;
        }

        public @Nullable String ready(ServerPlayer sp) {
            Seat s = seats.get(sp.getUUID());
            if (s == null || s.bet <= 0) return "먼저 칩을 거세요";
            if (phase == Phase.FLYING) return "";
            s.ready = true;
            if (phase == Phase.BETTING) {
                boolean all = true;
                for (Seat o : seats.values()) all &= o.ready;
                if (all) launch();
            }
            return null;
        }

        private void launch() {
            lastMsg.clear();
            long total = 0;
            for (Iterator<Map.Entry<UUID, Seat>> it = seats.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                Seat s = e.getValue();
                s.stake = p == null ? null : Wager.take(p, s.bet);
                if (s.stake == null) {
                    lastMsg.put(e.getKey(), "칩이 모자라 이번 판에서 빠졌어요");
                    it.remove();
                    continue;
                }
                total += s.bet;
            }
            if (seats.isEmpty()) {
                phase = Phase.WAIT;
                deadline = -1;
                return;
            }
            Wager.feedJackpot(BankData.get(level.getServer()), total);
            crashAt = rollCrash(Wager.RNG);
            phase = Phase.FLYING;
            start = now();
            crashTick = start + ticksTo(crashAt);
            deadline = -1;
            roundId++;
            level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 1.2F, 0.9F);
        }

        /** 지금 배수에서 내린다 */
        public @Nullable String cashout(ServerPlayer sp) {
            if (phase != Phase.FLYING) return "";
            Seat s = seats.get(sp.getUUID());
            if (s == null || s.stake == null) return "이번 판에 타지 않았어요";
            if (s.cashed > 0) return "";
            if (now() >= crashTick) return "";
            pay(sp, s, mult(elapsed()));
            return null;
        }

        private void pay(ServerPlayer sp, Seat s, double m) {
            s.cashed = m;
            s.payout = (long) Math.floor(s.bet * m);
            Wager.pay(sp, s.stake, s.payout);
            Wager.settle(sp, "엘리트라 크래시", s.bet, s.payout, String.format("%.2f배 착지 (추락 %.2f배)", m, crashAt));
            lastMsg.put(sp.getUUID(), String.format("%.2f배에서 착지! %s칩 (이익 %s칩은 더러운 칩)", m, fmt(s.payout), fmt(s.payout - s.bet)));
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6F, 1.6F);
            if (m >= 10.0) {
                level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(String.format("🪂 %s 님이 엘리트라 크래시 %.2f배에서 착지했어요! (%s칩)",
                        sp.getName().getString(), m, fmt(s.payout))).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
        }

        private void crash() {
            for (var e : seats.entrySet()) {
                Seat s = e.getValue();
                if (s.cashed > 0 || s.stake == null) continue;
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null) {
                    Wager.settle(p, "엘리트라 크래시", s.bet, 0, String.format("추락 %.2f배", crashAt));
                } else {
                    // 나간 사람: 판돈은 이미 가져갔으니 장부만
                    BankData d = BankData.get(level.getServer());
                    d.burn(com.snolred.cobblecasino.bank.GameTime.day(level.getServer()), s.bet);
                }
                lastMsg.put(e.getKey(), String.format("%.2f배에서 추락했어요. 판돈 %s칩을 잃었어요", crashAt, fmt(s.bet)));
            }
            last.clear();
            last.putAll(seats);
            seats.clear();
            history.addFirst(crashAt);
            while (history.size() > 12) history.removeLast();
            phase = Phase.CRASHED;
            showUntil = now() + SHOW_TICKS;
            double y = pos.getY() + 2 + Math.min(14, elapsed() / 12.0);
            level.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, y, pos.getZ() + 0.5, 80, 0.4, 0.4, 0.4, 0.25);
            level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1.4F, 1.0F);
            level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        void tick() {
            long t = now();
            switch (phase) {
                case BETTING -> {
                    if (deadline >= 0 && t >= deadline) launch();
                }
                case FLYING -> {
                    double m = mult(elapsed());
                    for (var e : seats.entrySet()) {
                        Seat s = e.getValue();
                        if (s.cashed > 0 || s.auto <= 0 || s.stake == null) continue;
                        if (m >= s.auto && t < crashTick) {
                            ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                            if (p != null) pay(p, s, s.auto);
                        }
                    }
                    if (t >= crashTick) {
                        crash();
                    } else if (elapsed() % 3 == 0) {
                        double y = pos.getY() + 1.2 + Math.min(14, elapsed() / 12.0);
                        level.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, y, pos.getZ() + 0.5, 3, 0.08, 0.15, 0.08, 0.01);
                        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, y + 0.3, pos.getZ() + 0.5, 1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
                case CRASHED -> {
                    if (t >= showUntil) {
                        if (seats.isEmpty()) {
                            phase = Phase.WAIT;
                            deadline = -1;
                        } else {
                            phase = Phase.BETTING;
                            deadline = t + BET_SECONDS * 20L;
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    public static void tickAll() {
        for (Round r : ROUNDS.values()) r.tick();
    }

    /** 확률 점검: 착지 배수 target 으로 n 판 */
    public static double simulate(double target, int n, net.minecraft.util.RandomSource r) {
        double back = 0;
        for (int i = 0; i < n; i++) if (rollCrash(r) >= target) back += Math.floor(100 * target) / 100.0;
        return back / n;
    }

    static String fmt(long n) {
        return String.format("%,d", n);
    }
}
