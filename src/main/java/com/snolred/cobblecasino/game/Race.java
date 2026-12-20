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
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.jspecify.annotations.Nullable;

/**
 * 동물 레이스 (레이스 출발대). 출전 동물 5마리가 출발대 뒤 트랙(14칸)을 실제로 달린다.
 * 동물마다 숨은 속도 · 지구력 · 변덕이 있고, 출전표에는 최근 5경기 순위만 보인다.
 * 풀 베팅: 이긴 동물에 건 사람들이 전체 풀의 90%를 건 비율대로 나눠 갖는다 (테이크 10%).
 * 혼자서도 할 수 있게 하우스가 승률만큼 기본 풀(1만 칩)을 깔아 둔다. 그래서 내가 건 쪽 배당은 언제나 0.9 ÷ 승률 이하라 환수율이 90%를 넘지 않는다.
 */
public final class Race {
    private Race() {}

    public static final long[] UNITS = {10, 50, 100, 500};
    public static final int LANES = 5, TRACK = 14, BET_SECONDS = 30, SHOW_TICKS = 100;
    public static final double TAKE = 0.10, SEED = 10000;

    /** 출전 동물: 이름 · 종류 · 화면 색 · 숨은 속도 · 지구력 · 변덕 */
    public record Runner(String name, int kind, int color, double speed, double stamina, double whim) {}

    public static final int HORSE = 0, DONKEY = 1, PIG = 2, CHICKEN = 3;
    public static final List<Runner> ROSTER = List.of(
            new Runner("말 바람", HORSE, 0xFFF3EFD9, 1.030, 0.80, 0.10),
            new Runner("말 번개", HORSE, 0xFF8A5A2B, 1.040, 0.60, 0.16),
            new Runner("말 그림자", HORSE, 0xFF3A3140, 1.015, 0.95, 0.08),
            new Runner("당나귀 뚝심", DONKEY, 0xFF9A8F84, 0.995, 1.00, 0.06),
            new Runner("돼지 핑키", PIG, 0xFFF4A6B8, 1.000, 0.85, 0.22),
            new Runner("돼지 꿀꿀", PIG, 0xFFE58FA6, 0.990, 0.90, 0.26),
            new Runner("닭 꼬꼬", CHICKEN, 0xFFFFFFFF, 0.985, 0.75, 0.34),
            new Runner("닭 볏돌이", CHICKEN, 0xFFE9D9A6, 0.990, 0.70, 0.30));

    /** 이름 → 최근 순위 (앞이 최신) */
    public static final Map<String, Deque<Integer>> FORM = new HashMap<>();

    public enum Phase { OPEN, RUNNING, DONE }

    private static final Map<String, Round> ROUNDS = new HashMap<>();

    public static Round get(ServerLevel level, BlockPos pos) {
        return ROUNDS.computeIfAbsent(House.key(level, pos), k -> new Round(level, pos));
    }

    /**
     * 경주 한 번 계산: 틱마다 각 동물의 위치(0~1)를 기록. 반환 [동물][틱].
     * 처음엔 속도대로 달리다 지구력이 낮으면 후반에 처지고, 변덕만큼 틱마다 흔들린다. 가끔 확 치고 나가거나 멈칫한다.
     */
    static double[][] simulate(Runner[] rs, RandomSource r) {
        int n = rs.length;
        double[] pos = new double[n];
        double[] day = new double[n];
        for (int i = 0; i < n; i++) day[i] = 1.0 + (r.nextDouble() - 0.5) * 0.20; // 그날 컨디션
        List<double[]> frames = new ArrayList<>();
        frames.add(pos.clone());
        boolean done = false;
        int t = 0;
        while (!done && t < 600) {
            t++;
            done = true;
            double[] next = frames.get(frames.size() - 1).clone();
            for (int i = 0; i < n; i++) {
                if (next[i] >= 1.0) continue;
                double p = next[i];
                double fatigue = p > 0.55 ? 1.0 - (p - 0.55) * (1.0 - rs[i].stamina()) * 0.9 : 1.0;
                double noise = 1.0 + (r.nextDouble() - 0.5) * 2 * rs[i].whim();
                if (r.nextFloat() < 0.012 * (1 + rs[i].whim() * 4)) noise *= r.nextBoolean() ? 1.9 : 0.2;
                double v = 0.0048 * rs[i].speed() * fatigue * noise * day[i];
                next[i] = Math.min(1.0, p + Math.max(0.0005, v));
                if (next[i] < 1.0) done = false;
            }
            frames.add(next);
        }
        double[][] out = new double[n][frames.size()];
        for (int k = 0; k < frames.size(); k++) for (int i = 0; i < n; i++) out[i][k] = frames.get(k)[i];
        return out;
    }

    /** 결승선 통과 순서 (같은 틱이면 더 멀리 간 쪽이 앞) */
    static int[] order(double[][] path) {
        int n = path.length;
        Integer[] idx = new Integer[n];
        int[] fin = new int[n];
        for (int i = 0; i < n; i++) {
            idx[i] = i;
            int k = 0;
            while (k < path[i].length && path[i][k] < 1.0) k++;
            fin[i] = k;
        }
        java.util.Arrays.sort(idx, (a, b) -> fin[a] != fin[b] ? Integer.compare(fin[a], fin[b])
                : Double.compare(path[b][Math.max(0, fin[b] - 1)], path[a][Math.max(0, fin[a] - 1)]));
        int[] o = new int[n];
        for (int i = 0; i < n; i++) o[i] = idx[i];
        return o;
    }

    /** 승률 어림 (몬테카를로) */
    static double[] winChance(Runner[] rs, RandomSource r, int sims) {
        double[] w = new double[rs.length];
        for (int s = 0; s < sims; s++) w[order(simulate(rs, r))[0]]++;
        for (int i = 0; i < w.length; i++) w[i] = Math.max(0.01, w[i] / sims);
        double sum = 0;
        for (double v : w) sum += v;
        for (int i = 0; i < w.length; i++) w[i] /= sum;
        return w;
    }

    public static final class Round {
        public final ServerLevel level;
        public final BlockPos pos;
        public Phase phase = Phase.OPEN;
        public Runner[] runners = new Runner[0];
        public double[] chance = new double[0];
        public long deadline = -1, start = -1, endTick = -1;
        public int raceId;
        public double @Nullable [][] path;
        public int[] order = new int[0];
        /** 플레이어 → 레인 → 건 칩 */
        public final Map<UUID, long[]> bets = new LinkedHashMap<>();
        public final Map<UUID, String> names = new HashMap<>();
        public final Map<UUID, Boolean> ready = new HashMap<>();
        public final Map<UUID, String> lastMsg = new HashMap<>();
        public final Map<UUID, long[]> lastResult = new HashMap<>();
        private final Mob[] actors = new Mob[LANES];

        Round(ServerLevel level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
            newCard();
        }

        public long now() {
            return level.getGameTime();
        }

        void newCard() {
            List<Runner> pool = new ArrayList<>(ROSTER);
            runners = new Runner[LANES];
            for (int i = 0; i < LANES; i++) runners[i] = pool.remove(Wager.RNG.nextInt(pool.size()));
            chance = winChance(runners, Wager.RNG, 1500);
            bets.clear();
            ready.clear();
            path = null;
            phase = Phase.OPEN;
            deadline = -1;
        }

        public long lane(int i) {
            long t = 0;
            for (long[] b : bets.values()) t += b[i];
            return t;
        }

        public long total(UUID u) {
            long t = 0;
            long[] b = bets.get(u);
            if (b != null) for (long v : b) t += v;
            return t;
        }

        /** 지금 배당 (원금 포함 몇 배) */
        public double odds(int i) {
            double all = SEED;
            for (int k = 0; k < LANES; k++) all += lane(k);
            return (1 - TAKE) * all / (SEED * chance[i] + lane(i));
        }

        public int secondsLeft() {
            return deadline < 0 ? -1 : (int) Math.max(0, (deadline - now() + 19) / 20);
        }

        /** 마지막 올인으로 올린 칩 (화면 안내용) */
        public long lastAllIn;

        public @Nullable String bet(ServerPlayer sp, int lane, long amount) {
            if (lane < 0 || lane >= LANES) return "";
            boolean all = amount == Wager.ALL_IN;
            boolean unit = all;
            for (long u : UNITS) unit |= u == amount;
            if (!unit) return "";
            if (phase != Phase.OPEN) return "지금은 경주 중이에요. 다음 경주에 거세요";
            long max = Wager.maxBet(BankData.get(level.getServer()), sp);
            if (all) {
                amount = Wager.allInRoom(sp, max, total(sp.getUUID()));
                if (amount <= 0) return Wager.allInBlocked(sp, max, total(sp.getUUID()));
                lastAllIn = amount;
                AllIn.intend(sp);
            }
            long t = total(sp.getUUID()) + amount;
            if (t > max) return "지금 등급은 한 경주에 " + fmt(max) + "칩까지예요";
            if (t > Wager.available(sp)) return "가진 칩이 모자라요";
            bets.computeIfAbsent(sp.getUUID(), u -> new long[LANES])[lane] += amount;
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
            if (total(sp.getUUID()) <= 0) return "먼저 동물에 칩을 거세요";
            ready.put(sp.getUUID(), true);
            if (ready.keySet().containsAll(bets.keySet())) startRace();
            return null;
        }

        private Direction facing() {
            var st = level.getBlockState(pos);
            return st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        }

        /** 레인 i 의 출발점 (블록 뒤로 i+1 칸) 과 달리는 방향 */
        private double[] laneStart(int i) {
            Direction f = facing();
            Direction back = f.getOpposite(), run = f.getCounterClockWise();
            BlockPos s = pos.relative(back, i + 1).relative(run, 1);
            return new double[]{s.getX() + 0.5, s.getY(), s.getZ() + 0.5, run.getStepX(), run.getStepZ(), run.toYRot()};
        }

        private void startRace() {
            lastMsg.clear();
            lastResult.clear();
            // 판돈은 출발 순간 가져간다
            for (var it = bets.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                long t = 0;
                for (long v : e.getValue()) t += v;
                Wager.Stake s = p == null ? null : Wager.take(p, t);
                if (s == null) {
                    lastMsg.put(e.getKey(), "칩이 모자라 이번 경주에서 빠졌어요");
                    it.remove();
                    continue;
                }
                stakes.put(e.getKey(), s);
            }
            if (bets.isEmpty()) {
                deadline = -1;
                return;
            }
            // 배당은 출발 순간 굳는다
            frozen = new double[LANES];
            for (int i = 0; i < LANES; i++) frozen[i] = odds(i);
            path = simulate(runners, Wager.RNG);
            order = Race.order(path);
            phase = Phase.RUNNING;
            start = now() + 30; // 3초 카운트다운 뒤 출발
            endTick = start + path[0].length + 10;
            deadline = -1;
            raceId++;
            for (int i = 0; i < LANES; i++) {
                double[] ls = laneStart(i);
                EntityType<?> type = switch (runners[i].kind()) {
                    case HORSE -> EntityTypes.HORSE;
                    case DONKEY -> EntityTypes.DONKEY;
                    case PIG -> EntityTypes.PIG;
                    default -> EntityTypes.CHICKEN;
                };
                actors[i] = Shows.spawn(level, type, ls[0], ls[1], ls[2], (float) ls[5], (i + 1) + "번 " + runners[i].name());
            }
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        private final Map<UUID, Wager.Stake> stakes = new HashMap<>();
        public double[] frozen = new double[LANES];

        private void finish() {
            int win = order[0];
            for (int k = 0; k < LANES; k++) {
                Deque<Integer> f = FORM.computeIfAbsent(runners[order[k]].name(), n -> new ArrayDeque<>());
                f.addFirst(k + 1);
                while (f.size() > 5) f.removeLast();
            }
            for (var e : bets.entrySet()) {
                UUID u = e.getKey();
                long[] b = e.getValue();
                long t = 0;
                for (long v : b) t += v;
                long back = (long) Math.floor(b[win] * frozen[win]);
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
                Wager.Stake s = stakes.get(u);
                if (p != null && s != null) {
                    Wager.pay(p, s, back);
                    Wager.settle(p, "동물 레이스", t, back, "우승 " + runners[win].name() + String.format(" (%.2f배)", frozen[win]));
                } else if (s != null) {
                    BankData.get(level.getServer()).burn(com.snolred.cobblecasino.bank.GameTime.day(level.getServer()), t);
                }
                lastResult.put(u, new long[]{t, back});
                lastMsg.put(u, back > t ? runners[win].name() + " 우승! " + fmt(back) + "칩을 받았어요 (이익 " + fmt(back - t) + "칩은 더러운 칩)"
                        : back > 0 ? runners[win].name() + " 우승. " + fmt(back) + "칩을 돌려받았어요" : runners[win].name() + " 우승. 이번엔 빗나갔어요");
                if (b[win] > 0 && chance[win] < 0.12 && p != null) {
                    level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🏇 " + p.getName().getString() + " 님이 꼴찌 후보 "
                            + runners[win].name() + "에 걸어 " + fmt(back) + "칩을 받았어요!").withStyle(ChatFormatting.GOLD), false);
                }
            }
            stakes.clear();
            bets.clear();
            ready.clear();
            phase = Phase.DONE;
            endTick = now() + SHOW_TICKS;
            if (actors[win] != null) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, actors[win].getX(), actors[win].getY() + 1.2, actors[win].getZ(), 20, 0.4, 0.4, 0.4, 0.1);
            }
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 1.2F);
        }

        /** 지금 경주 틱 (출발 전이면 음수) */
        public long raceTick() {
            return now() - start;
        }

        void tick() {
            long t = now();
            if (phase == Phase.OPEN) {
                if (deadline >= 0 && t >= deadline) startRace();
                return;
            }
            if (phase == Phase.RUNNING && path != null) {
                long k = t - start;
                for (int i = 0; i < LANES; i++) {
                    Mob a = actors[i];
                    if (a == null || a.isRemoved()) continue;
                    double p = k < 0 ? 0 : path[i][(int) Math.min(path[i].length - 1, k)];
                    double[] ls = laneStart(i);
                    Shows.move(a, ls[0] + ls[3] * p * (TRACK - 1), ls[1], ls[2] + ls[4] * p * (TRACK - 1), (float) ls[5]);
                }
                if (k == -20 || k == -10 || k == 0) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 1.0F, k == 0 ? 2.0F : 1.0F);
                if (k >= path[0].length + 6) finish();
                return;
            }
            if (phase == Phase.DONE && t >= endTick) {
                for (int i = 0; i < LANES; i++) {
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

    /** 점검: 한 사람이 승률대로 고른 동물에 계속 걸 때 환수율 (기본 풀만 있을 때) */
    public static double simulateRtp(int races, RandomSource r) {
        double bet = 0, back = 0;
        for (int n = 0; n < races; n++) {
            List<Runner> pool = new ArrayList<>(ROSTER);
            Runner[] rs = new Runner[LANES];
            for (int i = 0; i < LANES; i++) rs[i] = pool.remove(r.nextInt(pool.size()));
            double[] c = winChance(rs, r, 200);
            int pick = r.nextInt(LANES);
            double odds = (1 - TAKE) * (SEED + 100) / (SEED * c[pick] + 100);
            bet += 100;
            if (order(simulate(rs, r))[0] == pick) back += Math.floor(100 * odds);
        }
        return back / bet;
    }

    static String fmt(long n) {
        return String.format("%,d", n);
    }
}
