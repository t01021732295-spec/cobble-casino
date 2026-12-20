package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * 여럿이 한 테이블에 같이 거는 판 (룰렛 · 대소 주사위).
 * 아무나 칸에 칩을 올리면 카운트다운(기본 20초)이 시작되고, 시간이 다 되거나 건 사람이 모두 SPIN(준비)을 누르면 한 번에 돌린다.
 * 혼자면 SPIN을 누르는 즉시 돈다. 칩은 돌리는 순간 각자의 가방에서 가져가고, 모자라면 그 사람은 이번 판에서 빠진다.
 * 결과는 서버가 한 번 정하고, 테이블 화면을 연 모두가 같은 결과를 본다.
 */
public final class TableRound {
    public interface Rules {
        String game();

        boolean validKey(String key);

        long[] units();

        /** 결과 하나 (룰렛: [n], 주사위: [a, b, c]) */
        int[] roll(net.minecraft.util.RandomSource rnd);

        /** 이 칸이 결과에서 몇 배로 돌아오나 (원금 포함) */
        int mult(String key, int[] result);

        String label(String key);

        String describe(int[] result);

        /** 하우스 최악 손실 계산용: 가능한 모든 결과 */
        int[][] outcomes();
    }

    /** 연출 시간 (틱): 이 동안은 다음 판 베팅을 못 함 */
    public static final int ANIM_TICKS = 70;

    private static final Map<String, TableRound> ROUNDS = new HashMap<>();

    public final Rules rules;
    public final ServerLevel level;
    public final BlockPos pos;
    public final String key;
    public final Map<UUID, LinkedHashMap<String, Long>> bets = new LinkedHashMap<>();
    public final Map<UUID, String> names = new HashMap<>();
    public final Set<UUID> ready = new HashSet<>();
    public final Map<UUID, LinkedHashMap<String, Long>> lastBets = new HashMap<>();
    /** 지난 판 내 결과: [건 칩, 받은 칩] */
    public final Map<UUID, long[]> lastResult = new HashMap<>();
    public final Map<UUID, String> lastMsg = new HashMap<>();
    public long deadline = -1, spunAt = -1000;
    public int spinId;
    public int @Nullable [] result;
    /** 마지막 올인으로 올린 칩 (화면 안내용) */
    public long lastAllIn;

    private TableRound(Rules rules, ServerLevel level, BlockPos pos) {
        this.rules = rules;
        this.level = level;
        this.pos = pos;
        this.key = House.key(level, pos);
    }

    public static TableRound get(ServerLevel level, BlockPos pos, Rules rules) {
        return ROUNDS.computeIfAbsent(House.key(level, pos) + "#" + System.identityHashCode(rules), k -> new TableRound(rules, level, pos));
    }

    public long now() {
        return level.getGameTime();
    }

    public boolean animating() {
        return now() - spunAt < ANIM_TICKS;
    }

    public long total(UUID p) {
        long t = 0;
        var m = bets.get(p);
        if (m != null) for (long v : m.values()) t += v;
        return t;
    }

    public long tableTotal() {
        long t = 0;
        for (UUID u : bets.keySet()) t += total(u);
        return t;
    }

    public int secondsLeft() {
        return deadline < 0 ? -1 : (int) Math.max(0, (deadline - now() + 19) / 20);
    }

    public CasinoState.@Nullable House house() {
        return House.of(level, pos);
    }

    /** 하우스가 낼 수 있는 최악의 손실 */
    private long exposure(Map<UUID, LinkedHashMap<String, Long>> all) {
        long worst = 0;
        for (int[] r : rules.outcomes()) {
            long net = 0;
            for (var m : all.values()) for (var e : m.entrySet()) net += e.getValue() * (rules.mult(e.getKey(), r) - 1L);
            worst = Math.max(worst, net);
        }
        return worst;
    }

    /** 칸에 칩 올리기. 문제가 있으면 그 이유 */
    public @Nullable String bet(ServerPlayer sp, String k, long amount) {
        if (!rules.validKey(k)) return "";
        if (amount != Wager.ALL_IN) {
            if (!Wager.isUnit(amount, rules.units())) return "";
        }
        if (animating()) return "지난 판 결과가 나오는 중이에요";
        CasinoState.House h = house();
        String blocked = House.blocked(sp, h);
        if (blocked != null) return blocked;
        BankData d = BankData.get(level.getServer());
        long max = House.maxBetAt(d, sp, h);
        if (amount == Wager.ALL_IN) {
            // 올인: 가진 칩(한 판 최대까지)에서 이미 건 칩을 뺀 나머지를 이 칸에 몽땅
            amount = Wager.allInRoom(sp, max, total(sp.getUUID()));
            if (amount <= 0) return Wager.allInBlocked(sp, max, total(sp.getUUID()));
            lastAllIn = amount;
            AllIn.intend(sp);
        }
        long t = total(sp.getUUID()) + amount;
        if (t > max) return (h != null ? "이 하우스 테이블은 " : "지금 등급은 ") + "한 판에 " + fmt(max) + "칩까지예요";
        if (t > Wager.available(sp)) return "가진 칩이 모자라요";
        if (h != null) {
            Map<UUID, LinkedHashMap<String, Long>> after = new LinkedHashMap<>();
            bets.forEach((u, m) -> after.put(u, new LinkedHashMap<>(m)));
            after.computeIfAbsent(sp.getUUID(), u -> new LinkedHashMap<>()).merge(k, amount, Long::sum);
            if (exposure(after) > h.bank) return h.ownerName + " 님 하우스 금고로는 그만큼 받아 줄 수 없어요";
        }
        bets.computeIfAbsent(sp.getUUID(), u -> new LinkedHashMap<>()).merge(k, amount, Long::sum);
        names.put(sp.getUUID(), sp.getName().getString());
        ready.remove(sp.getUUID());
        if (deadline < 0) deadline = now() + CasinoConfig.ROUND_SECONDS.get() * 20L;
        return null;
    }

    public void clear(UUID p) {
        AllIn.cancel(p);
        bets.remove(p);
        ready.remove(p);
        if (bets.isEmpty()) deadline = -1;
    }

    public @Nullable String rebet(ServerPlayer sp) {
        var last = lastBets.get(sp.getUUID());
        if (last == null || last.isEmpty()) return "지난 판 기록이 없어요";
        clear(sp.getUUID());
        for (var e : last.entrySet()) {
            String err = bet(sp, e.getKey(), e.getValue());
            if (err != null) {
                clear(sp.getUUID());
                return err.isEmpty() ? "지난 판처럼 걸 수 없어요" : err;
            }
        }
        return null;
    }

    /** SPIN: 준비 완료. 건 사람이 모두 준비되면 바로 돌린다 */
    public @Nullable String ready(ServerPlayer sp) {
        if (animating()) return "";
        if (total(sp.getUUID()) <= 0) return "먼저 칸에 칩을 걸어 주세요";
        ready.add(sp.getUUID());
        if (ready.containsAll(bets.keySet())) spin();
        return null;
    }

    private static String fmt(long n) {
        return String.format("%,d", n);
    }

    /** 돌리고 모두 정산 */
    public void spin() {
        MinecraftServer server = level.getServer();
        int[] r = rules.roll(Wager.RNG);
        CasinoState.House h = house();
        result = r;
        spinId++;
        spunAt = now();
        // 테이블 블록도 같이 돈다 (룰렛 휠 · 빅 휠)
        com.snolred.cobblecasino.block.Spinning.spin(level, pos, "빅 휠".equals(rules.game()) ? 66 : 72);
        if ("큰 룰렛".equals(rules.game())) GiantWheel.spin(level, pos, r[0]);
        deadline = -1;
        lastResult.clear();
        lastMsg.clear();
        for (var e : bets.entrySet()) {
            UUID u = e.getKey();
            var m = e.getValue();
            ServerPlayer sp = server.getPlayerList().getPlayer(u);
            if (sp == null) continue;
            long t = 0;
            for (long v : m.values()) t += v;
            Wager.Stake stake = Wager.take(sp, t);
            if (stake == null) {
                lastMsg.put(u, "칩이 모자라 이번 판에서 빠졌어요");
                continue;
            }
            long back = 0;
            for (var b : m.entrySet()) back += b.getValue() * rules.mult(b.getKey(), r);
            Wager.pay(sp, stake, back);
            StringBuilder sb = new StringBuilder(rules.describe(r)).append(':');
            for (var b : m.entrySet()) sb.append(' ').append(rules.label(b.getKey())).append(' ').append(b.getValue());
            if (h != null) House.settle(sp, h, rules.game(), t, back, sb.toString());
            else Wager.settle(sp, rules.game(), t, back, sb.toString());
            if (rules.game().startsWith("VVIP")) Progress.unlock(sp, "vvip_room");
            lastResult.put(u, new long[]{t, back});
            for (var b : m.entrySet()) {
                int mu = rules.mult(b.getKey(), r);
                if (mu == 36 && rules.game().endsWith("룰렛")) Progress.unlock(sp, "roulette_number");
                if (rules.game().equals("큰 룰렛")) Progress.unlock(sp, "giant_roulette");
                if (mu == 9 && b.getKey().equals("tie") && rules.game().equals("바카라")) Progress.unlock(sp, "baccarat_tie");
                if (mu == 41 && rules.game().equals("빅 휠")) Progress.unlock(sp, "wheel_40");
            }
            lastBets.put(u, new LinkedHashMap<>(m));
            String head = rules.describe(r);
            lastMsg.put(u, back > t ? head + "! " + fmt(back) + "칩을 받았어요 (이익 " + fmt(back - t) + "칩은 더러운 칩)"
                    : back > 0 ? head + ". " + fmt(back) + "칩을 돌려받았어요" : head + ". 하우스가 가져갔어요");
        }
        bets.clear();
        ready.clear();
    }

    /** 서버 틱마다: 시간이 다 된 판을 돌린다 */
    public static void tickAll() {
        for (Iterator<TableRound> it = ROUNDS.values().iterator(); it.hasNext(); ) {
            TableRound r = it.next();
            if (r.deadline >= 0 && r.now() >= r.deadline) r.spin();
        }
    }
}
