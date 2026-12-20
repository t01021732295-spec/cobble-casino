package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import com.snolred.cobblecasino.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.jspecify.annotations.Nullable;

/**
 * 몹 투기장 (투기장 우리). 몹 두 마리가 우리 안에서 싸우고, 이길 쪽에 건다.
 * 몹마다 숨은 힘이 있고 그날 컨디션이 붙는다. 화면에는 배당과 최근 5경기 전적만 보인다.
 * 배당 = 0.92 ÷ 승률 (0.05 단위 내림) 이라 어느 쪽에 걸어도 환수율 92% 이하.
 * 결과는 서버가 먼저 정하고, 그 결과대로 주고받는 공격 순서(대본)를 만들어 화면과 월드에서 똑같이 보여 준다.
 */
public final class Arena {
    private Arena() {}

    public static final long[] UNITS = {10, 50, 100, 500};
    public static final double RTP = 0.92;
    public static final int BET_SECONDS = 30, HIT_TICKS = 14, SHOW_TICKS = 80, HP = 20;

    public record Fighter(String name, int kind, double power) {}

    public static final int ZOMBIE = 0, SKELETON = 1, SPIDER = 2, HUSK = 3, STRAY = 4, DROWNED = 5;
    /** 0.11.0: 전용 몹 10종은 kind = BEAST + 순번, 끌려온 채무자는 DEBTOR */
    public static final int BEAST = 100, DEBTOR = 99;
    public static final double DEBTOR_CHANCE = 0.15;
    public static final List<Fighter> ROSTER = roster();

    private static List<Fighter> roster() {
        List<Fighter> r = new ArrayList<>(List.of(
                new Fighter("좀비", ZOMBIE, 1.00), new Fighter("스켈레톤", SKELETON, 0.92), new Fighter("거미", SPIDER, 1.10),
                new Fighter("허스크", HUSK, 1.05), new Fighter("스트레이", STRAY, 0.96), new Fighter("드라운드", DROWNED, 0.98)));
        for (int i = 0; i < Beasts.ALL.size(); i++) r.add(new Fighter(Beasts.ALL.get(i).ko(), BEAST + i, Beasts.ALL.get(i).power()));
        return List.copyOf(r);
    }

    private static final String[] DEBTOR_NAMES = {"김빚쟁", "박외상", "이연체", "최파산", "정대출", "강사채", "조이자", "윤독촉"};

    /** 사채를 못 갚아 끌려온 채무자: 약하지만 그만큼 배당이 크다 */
    static Fighter debtor() {
        String n = DEBTOR_NAMES[Wager.RNG.nextInt(DEBTOR_NAMES.length)];
        return new Fighter("끌려온 채무자 " + n, DEBTOR, 0.72 + Wager.RNG.nextDouble() * 0.12);
    }

    /** 몹 이름 → 최근 전적 (true = 승, 앞이 최신) */
    public static final Map<String, Deque<Boolean>> FORM = new HashMap<>();

    /** 공격 한 번: 누가(0/1) 얼마나 */
    public record Hit(int who, int dmg) {}

    public enum Phase { OPEN, FIGHT, DONE }

    private static final Map<String, Round> ROUNDS = new HashMap<>();

    public static Round get(ServerLevel level, BlockPos pos) {
        return ROUNDS.computeIfAbsent(House.key(level, pos), k -> new Round(level, pos));
    }

    /** 이긴 쪽 · 공격 순서 만들기: 진 쪽 체력이 마지막 일격에 정확히 0, 이긴 쪽은 1 이상 남는다 */
    static List<Hit> script(int winner, RandomSource r) {
        int loser = 1 - winner;
        List<Integer> wHits = split(HP, 3 + r.nextInt(3), r);
        int dealt = 3 + r.nextInt(HP - 5);
        List<Integer> lHits = split(dealt, 1 + r.nextInt(Math.min(4, dealt)), r);
        List<Hit> out = new ArrayList<>();
        int wi = 0, li = 0;
        int first = r.nextBoolean() ? winner : loser;
        int turn = first;
        while (wi < wHits.size() - 1 || li < lHits.size()) {
            boolean wLeft = wi < wHits.size() - 1, lLeft = li < lHits.size();
            int who = !wLeft ? loser : !lLeft ? winner : (r.nextFloat() < 0.6F ? turn : 1 - turn);
            if (who == winner) out.add(new Hit(winner, wHits.get(wi++)));
            else out.add(new Hit(loser, lHits.get(li++)));
            turn = 1 - who;
        }
        out.add(new Hit(winner, wHits.get(wHits.size() - 1)));
        return out;
    }

    private static List<Integer> split(int total, int parts, RandomSource r) {
        parts = Math.max(1, Math.min(parts, total));
        List<Integer> out = new ArrayList<>();
        int left = total;
        for (int i = 0; i < parts - 1; i++) {
            int maxHere = left - (parts - 1 - i);
            int v = Math.max(1, Math.min(maxHere, (int) Math.round(left / (double) (parts - i) * (0.6 + r.nextDouble() * 0.8))));
            out.add(v);
            left -= v;
        }
        out.add(left);
        return out;
    }

    public static double oddsFor(double p) {
        return Math.max(1.05, Math.floor(RTP / p * 20.0) / 20.0);
    }

    public static final class Round {
        public final ServerLevel level;
        public final BlockPos pos;
        public Phase phase = Phase.OPEN;
        public Fighter[] pair = new Fighter[2];
        public double chanceA;
        public double[] odds = new double[2];
        public long deadline = -1, start = -1, endTick = -1;
        public int fightId, winner = -1;
        public List<Hit> hits = List.of();
        public final Map<UUID, long[]> bets = new LinkedHashMap<>();
        public final Map<UUID, String> names = new HashMap<>();
        public final Map<UUID, Boolean> ready = new HashMap<>();
        public final Map<UUID, String> lastMsg = new HashMap<>();
        public final Map<UUID, long[]> lastResult = new HashMap<>();
        private final Map<UUID, Wager.Stake> stakes = new HashMap<>();
        private final Mob[] actors = new Mob[2];

        Round(ServerLevel level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
            newCard();
        }

        public long now() {
            return level.getGameTime();
        }

        void newCard() {
            List<Fighter> pool = new ArrayList<>(ROSTER);
            pair[0] = pool.remove(Wager.RNG.nextInt(pool.size()));
            pair[1] = pool.remove(Wager.RNG.nextInt(pool.size()));
            if (Wager.RNG.nextDouble() < DEBTOR_CHANCE) pair[Wager.RNG.nextInt(2)] = debtor();
            double a = pair[0].power() * (0.8 + Wager.RNG.nextDouble() * 0.4);
            double b = pair[1].power() * (0.8 + Wager.RNG.nextDouble() * 0.4);
            chanceA = Math.max(0.12, Math.min(0.88, a * a / (a * a + b * b)));
            odds[0] = oddsFor(chanceA);
            odds[1] = oddsFor(1 - chanceA);
            bets.clear();
            ready.clear();
            winner = -1;
            hits = List.of();
            phase = Phase.OPEN;
            deadline = -1;
        }

        public long total(UUID u) {
            long t = 0;
            long[] b = bets.get(u);
            if (b != null) t = b[0] + b[1];
            return t;
        }

        public long side(int i) {
            long t = 0;
            for (long[] b : bets.values()) t += b[i];
            return t;
        }

        public int secondsLeft() {
            return deadline < 0 ? -1 : (int) Math.max(0, (deadline - now() + 19) / 20);
        }

        /** 마지막 올인으로 올린 칩 (화면 안내용) */
        public long lastAllIn;

        public @Nullable String bet(ServerPlayer sp, int side, long amount) {
            if (side < 0 || side > 1) return "";
            boolean all = amount == Wager.ALL_IN;
            if (!all && !Wager.isUnit(amount, UNITS)) return "";
            if (phase != Phase.OPEN) return "지금은 싸우는 중이에요. 다음 경기에 거세요";
            long max = Wager.maxBet(BankData.get(level.getServer()), sp);
            if (all) {
                amount = Wager.allInRoom(sp, max, total(sp.getUUID()));
                if (amount <= 0) return Wager.allInBlocked(sp, max, total(sp.getUUID()));
                lastAllIn = amount;
                AllIn.intend(sp);
            }
            long t = total(sp.getUUID()) + amount;
            if (t > max) return "지금 등급은 한 경기에 " + fmt(max) + "칩까지예요";
            if (t > Wager.available(sp)) return "가진 칩이 모자라요";
            bets.computeIfAbsent(sp.getUUID(), u -> new long[2])[side] += amount;
            names.put(sp.getUUID(), sp.getName().getString());
            ready.remove(sp.getUUID());
            if (deadline < 0) deadline = now() + BET_SECONDS * 20L;
            return null;
        }

        public void clear(UUID u) {
            if (phase != Phase.OPEN) return;
            AllIn.cancel(u);
            bets.remove(u);
            ready.remove(u);
            if (bets.isEmpty()) deadline = -1;
        }

        public @Nullable String ready(ServerPlayer sp) {
            if (phase != Phase.OPEN) return "";
            if (total(sp.getUUID()) <= 0) return "먼저 이길 쪽에 칩을 거세요";
            ready.put(sp.getUUID(), true);
            if (ready.keySet().containsAll(bets.keySet())) startFight();
            return null;
        }

        private Direction facing() {
            var st = level.getBlockState(pos);
            return st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        }

        /** 몹 자리: 우리 가운데(블록 뒤 3칸)에서 좌우로 1.6칸 */
        private double[] spot(int i, double lunge) {
            Direction f = facing();
            Direction back = f.getOpposite(), side = f.getClockWise();
            BlockPos c = pos.relative(back, 3);
            double sgn = i == 0 ? -1 : 1;
            double off = sgn * (1.6 - lunge);
            float yaw = (i == 0 ? side : side.getOpposite()).toYRot();
            return new double[]{c.getX() + 0.5 + side.getStepX() * off, c.getY(), c.getZ() + 0.5 + side.getStepZ() * off, yaw};
        }

        private void startFight() {
            lastMsg.clear();
            lastResult.clear();
            for (var it = bets.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                long t = e.getValue()[0] + e.getValue()[1];
                Wager.Stake s = p == null ? null : Wager.take(p, t);
                if (s == null) {
                    lastMsg.put(e.getKey(), "칩이 모자라 이번 경기에서 빠졌어요");
                    it.remove();
                    continue;
                }
                stakes.put(e.getKey(), s);
            }
            if (bets.isEmpty()) {
                deadline = -1;
                return;
            }
            winner = Wager.RNG.nextDouble() < chanceA ? 0 : 1;
            hits = script(winner, Wager.RNG);
            phase = Phase.FIGHT;
            start = now() + 30;
            endTick = start + (long) hits.size() * HIT_TICKS + 20;
            deadline = -1;
            fightId++;
            for (int i = 0; i < 2; i++) {
                double[] s = spot(i, 0);
                int k = pair[i].kind();
                EntityType<?> type = k >= BEAST ? ModEntities.BEASTS.get(k - BEAST).get() : k == DEBTOR ? ModEntities.RUNNER.get() : switch (k) {
                    case ZOMBIE -> EntityTypes.ZOMBIE;
                    case SKELETON -> EntityTypes.SKELETON;
                    case SPIDER -> EntityTypes.SPIDER;
                    case HUSK -> EntityTypes.HUSK;
                    case STRAY -> EntityTypes.STRAY;
                    default -> EntityTypes.DROWNED;
                };
                actors[i] = Shows.spawn(level, type, s[0], s[1], s[2], (float) s[3], pair[i].name());
            }
            level.playSound(null, pos, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
        }

        private void finish() {
            for (int i = 0; i < 2; i++) {
                Mob a = actors[i];
                com.snolred.cobblecasino.CobbleCasino.LOGGER.info("ARENA_ACTOR {} {}", i, a == null ? "null" : (a.isRemoved() ? "removed:" + a.getRemovalReason() : "alive"));
            }
            for (int i = 0; i < 2; i++) {
                Deque<Boolean> f = FORM.computeIfAbsent(pair[i].name(), n -> new ArrayDeque<>());
                f.addFirst(i == winner);
                while (f.size() > 5) f.removeLast();
            }
            for (var e : bets.entrySet()) {
                UUID u = e.getKey();
                long[] b = e.getValue();
                long t = b[0] + b[1];
                long back = (long) Math.floor(b[winner] * odds[winner]);
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
                Wager.Stake s = stakes.get(u);
                if (p != null && s != null) {
                    Wager.pay(p, s, back);
                    Wager.settle(p, "몹 투기장", t, back, pair[0].name() + " vs " + pair[1].name() + " → " + pair[winner].name() + " 승");
                    if (pair[winner].kind() == DEBTOR && b[winner] > 0) Progress.unlock(p, "arena_debtor");
                } else if (s != null) {
                    BankData.get(level.getServer()).burn(com.snolred.cobblecasino.bank.GameTime.day(level.getServer()), t);
                }
                lastResult.put(u, new long[]{t, back});
                String w = pair[winner].name();
                lastMsg.put(u, back > t ? w + " 승! " + fmt(back) + "칩을 받았어요 (이익 " + fmt(back - t) + "칩은 더러운 칩)"
                        : back > 0 ? w + " 승. " + fmt(back) + "칩을 돌려받았어요" : w + " 승. 이번엔 반대쪽이었어요");
            }
            stakes.clear();
            bets.clear();
            ready.clear();
            phase = Phase.DONE;
            endTick = now() + SHOW_TICKS;
        }

        public long fightTick() {
            return now() - start;
        }

        void tick() {
            long t = now();
            if (phase == Phase.OPEN) {
                if (deadline >= 0 && t >= deadline) startFight();
                return;
            }
            if (phase == Phase.FIGHT) {
                long k = t - start;
                // 대본: HIT_TICKS 마다 한 번씩 때린다. 때리기 4틱 전 달려들고, 때린 뒤 물러난다
                int idx = k < 0 ? -1 : (int) (k / HIT_TICKS);
                int within = k < 0 ? 0 : (int) (k % HIT_TICKS);
                for (int i = 0; i < 2; i++) {
                    Mob a = actors[i];
                    if (a == null || a.isRemoved()) continue;
                    double lunge = 0;
                    if (idx >= 0 && idx < hits.size() && hits.get(idx).who() == i) {
                        lunge = within < 5 ? within / 5.0 * 0.9 : within < 9 ? 0.9 : Math.max(0, 0.9 - (within - 9) / 5.0 * 0.9);
                    }
                    double[] s = spot(i, lunge);
                    Shows.move(a, s[0], s[1], s[2], (float) s[3]);
                }
                if (idx >= 0 && idx < hits.size() && within == 5) {
                    Hit h = hits.get(idx);
                    Mob att = actors[h.who()], vic = actors[1 - h.who()];
                    if (vic != null && att != null) {
                        vic.hurtServer(level, level.damageSources().mobAttack(att), 0.01F);
                        vic.setHealth(vic.getMaxHealth());
                        level.sendParticles(ParticleTypes.CRIT, vic.getX(), vic.getY() + 1.0, vic.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
                        if (idx == hits.size() - 1) {
                            level.sendParticles(ParticleTypes.POOF, vic.getX(), vic.getY() + 0.6, vic.getZ(), 25, 0.4, 0.5, 0.4, 0.05);
                            level.playSound(null, vic.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.BLOCKS, 1.0F, 0.8F);
                            Shows.remove(vic);
                            actors[1 - h.who()] = null;
                        }
                    }
                }
                if (t >= endTick) finish();
                return;
            }
            if (phase == Phase.DONE && t >= endTick) {
                for (int i = 0; i < 2; i++) {
                    Shows.remove(actors[i]);
                    actors[i] = null;
                }
                newCard();
            }
        }
    }

    public static void tickAll() {
        for (Round r : ROUNDS.values()) r.tick();
    }

    /** 점검: 무작위 대진에서 한쪽에 계속 걸 때 환수율 · 대본이 맞는지 */
    public static String check(int n, RandomSource r) {
        double bet = 0, back = 0;
        int bad = 0;
        for (int i = 0; i < n; i++) {
            double a = 0.6 + r.nextDouble() * 0.8, b = 0.6 + r.nextDouble() * 0.8;
            double p = Math.max(0.12, Math.min(0.88, a * a / (a * a + b * b)));
            int side = r.nextInt(2);
            double pp = side == 0 ? p : 1 - p;
            int w = r.nextDouble() < p ? 0 : 1;
            bet += 100;
            if (w == side) back += Math.floor(100 * oddsFor(pp));
            List<Hit> s = script(w, r);
            int[] hp = {HP, HP};
            for (Hit h : s) hp[1 - h.who()] -= h.dmg();
            if (hp[1 - w] != 0 || hp[w] <= 0 || s.get(s.size() - 1).who() != w) bad++;
        }
        return String.format("RTP_ARENA %.2f%% · SCRIPT_BAD %d", back * 100 / bet, bad);
    }

    static String fmt(long n) {
        return String.format("%,d", n);
    }
}
