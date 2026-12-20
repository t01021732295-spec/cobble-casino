package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Tiers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * 베팅 공통 계산 (서버 전용).
 * 판돈은 가방의 칩에서 받는다: 더러운 칩을 먼저 쓰고, 모자라면 깨끗한 칩.
 * 지급: 원금만큼은 낸 칩 종류 그대로(깨끗한 칩 먼저) 돌려주고, 이익은 모두 더러운 칩으로 준다.
 * 장부: 누적 베팅(등급), 경제 로그(순손익만 유입·유출), 잃은 칩 금고, 게임 기록.
 */
public final class Wager {
    private Wager() {}

    /** 게임 결과 전용 난수 (월드 난수와 따로 돌아서 결과를 미리 맞출 수 없음) */
    public static final net.minecraft.util.RandomSource RNG = net.minecraft.util.RandomSource.create();

    /** 낸 판돈: 깨끗한 칩 · 더러운 칩 */
    public record Stake(long clean, long dirty) {
        public long total() {
            return clean + dirty;
        }
    }

    /** 걸 수 있는 칩 (가방의 깨끗한 칩 + 더러운 칩) */
    public static long available(ServerPlayer p) {
        return Chips.cleanOn(p) + Chips.dirtyOn(p);
    }

    /** 화면이 "올인"으로 보내는 판돈 값. 서버가 실제 금액(가진 칩, 한 판 최대 베팅까지)으로 바꾼다 */
    public static final long ALL_IN = Long.MAX_VALUE;
    /** 모든 베팅 화면의 큰 칩 (작은 칩과 같이 받는다. 한 판 최대를 넘으면 화면에서 꺼진다) */
    public static final long[] BIG_UNITS = {1_000, 5_000, 10_000, 50_000};

    /** 이 게임의 칩이거나 큰 칩이면 true */
    public static boolean isUnit(long amount, long[] units) {
        for (long u : units) if (u == amount) return true;
        for (long u : BIG_UNITS) if (u == amount) return true;
        return false;
    }

    /**
     * 올인으로 더 올릴 수 있는 칩: min(가진 칩, 한 판 최대) - 이미 건 칩.
     * 0 이하면 더 걸 수 없음.
     */
    public static long allInRoom(ServerPlayer p, long max, long already) {
        return Math.min(available(p), max) - already;
    }

    /** 올인할 수 없을 때 안내 문구 */
    public static String allInBlocked(ServerPlayer p, long max, long already) {
        if (available(p) <= already) return "걸 칩이 없어요. 환전소에서 칩을 바꿔 오세요";
        return "이미 한 판 최대(" + String.format("%,d", max) + "칩)까지 걸었어요";
    }

    /** 한 판 최대 베팅 (VIP 등급) */
    public static long maxBet(BankData d, ServerPlayer p) {
        return Tiers.MAX_BET[d.tierOf(p.getUUID()) - 1];
    }

    /** 판돈을 가방에서 가져간다. 모자라면 아무것도 안 하고 null */
    public static @Nullable Stake take(ServerPlayer p, long amount) {
        if (amount <= 0) return null;
        long dirtyHave = Chips.dirtyOn(p), cleanHave = Chips.cleanOn(p);
        if (dirtyHave + cleanHave < amount) return null;
        long dirty = Math.min(dirtyHave, amount);
        long clean = amount - dirty;
        if (dirty > 0 && !Chips.take(p, dirty, true)) return null;
        if (clean > 0 && !Chips.take(p, clean, false)) {
            if (dirty > 0) Chips.give(p, dirty, true);
            return null;
        }
        // 가방이 비었으면 올인한 판 (정산 때 연출)
        AllIn.taken(p, available(p) == 0);
        return new Stake(clean, dirty);
    }

    /** 돌려줄 칩 계산: [깨끗한, 더러운] */
    public static long[] split(Stake s, long payout) {
        if (payout <= 0) return new long[]{0, 0};
        if (payout >= s.total()) return new long[]{s.clean(), s.dirty() + (payout - s.total())};
        long clean = Math.min(s.clean(), payout);
        return new long[]{clean, payout - clean};
    }

    public static void pay(ServerPlayer p, Stake s, long payout) {
        long[] back = split(s, payout);
        if (back[0] > 0) Chips.give(p, back[0], false);
        if (back[1] > 0) Chips.give(p, back[1], true);
    }

    /** 결과를 장부에 남긴다. payout 은 잭팟 상금까지 포함한 총 지급액 */
    public static void settle(ServerPlayer p, String game, long bet, long payout, String detail) {
        settle(p, game, bet, payout, detail, true);
    }

    /** vault = false 면 잃은 칩을 금고에 쌓지 않는다 (복권처럼 하우스 게임이 아닌 것) */
    public static void settle(ServerPlayer p, String game, long bet, long payout, String detail, boolean vault) {
        AllIn.resolve(p, game, bet, payout);
        MinecraftServer server = p.level().getServer();
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        d.addBet(p.getUUID(), bet);
        long net = payout - bet;
        if (net > 0) d.mint(day, net);
        else if (net < 0) {
            d.burn(day, -net);
            if (!vault) {
                d.record(day, p.getName().getString(), game, bet, payout, detail);
                var cs0 = com.snolred.cobblecasino.world.CasinoState.get(server);
                cs0.lastBetDay.put(p.getUUID(), day);
                cs0.setDirty();
                Progress.onGame(p, game, bet, payout);
                return;
            }
            long add = Math.round(-net * CasinoConfig.LOST_VAULT_SHARE.get() * 100);
            d.lostVault100 = Math.min(CasinoConfig.LOST_VAULT_CAP.get() * 100L, d.lostVault100 + add);
        }
        d.record(day, p.getName().getString(), game, bet, payout, detail);
        var cs = com.snolred.cobblecasino.world.CasinoState.get(server);
        cs.lastBetDay.put(p.getUUID(), day);
        if (net != 0) cs.weekLoss.merge(p.getUUID(), -net, Long::sum); // 순손실 (딴 판은 빼 줌)
        cs.setDirty();
        Progress.onGame(p, game, bet, payout);
    }

    /**
     * 플레이어끼리 겨루는 게임(홀덤 · 동전 결투) · 플레이어 하우스 테이블의 기록.
     * 칩이 사람 사이를 오갈 뿐이라 서버 칩 총량(유입·유출)과 잃은 칩 금고에는 넣지 않는다. 누적 베팅(등급)은 쌓인다.
     */
    public static void recordPvp(ServerPlayer p, String game, long bet, long payout, String detail) {
        AllIn.resolve(p, game, bet, payout);
        MinecraftServer server = p.level().getServer();
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        d.addBet(p.getUUID(), bet);
        d.record(day, p.getName().getString(), game, bet, payout, detail);
        var cs = com.snolred.cobblecasino.world.CasinoState.get(server);
        cs.lastBetDay.put(p.getUUID(), day);
        cs.setDirty();
        Progress.onGame(p, game, bet, payout);
    }

    /**
     * 칩을 내고 물건(복권 표 · 뽑기 · 광석)을 산 기록. 칩은 이미 가방에서 가져간 뒤.
     * 칩 총량에서 빠지고(유출) 누적 베팅(등급)은 쌓이지만, 잃은 칩 금고에는 넣지 않는다.
     */
    public static void spend(ServerPlayer p, String game, long cost, String detail) {
        AllIn.unmark(p);
        MinecraftServer server = p.level().getServer();
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        d.addBet(p.getUUID(), cost);
        d.burn(day, cost);
        d.record(day, p.getName().getString(), game, cost, 0, detail);
        var cs = com.snolred.cobblecasino.world.CasinoState.get(server);
        cs.lastBetDay.put(p.getUUID(), day);
        cs.setDirty();
    }

    /** 두 판돈 합치기 (더블 · 스플릿) */
    public static Stake plus(Stake a, Stake b) {
        if (a == null) return b;
        if (b == null) return a;
        return new Stake(a.clean() + b.clean(), a.dirty() + b.dirty());
    }

    /** 가방의 칩을 몽땅 (올인) */
    public static @Nullable Stake takeAll(ServerPlayer p) {
        long all = available(p);
        return all > 0 ? take(p, all) : null;
    }

    // ───────── 공유 잭팟 ─────────
    public static long jackpot(BankData d) {
        if (d.jackpot100 < 0) {
            d.jackpot100 = CasinoConfig.JACKPOT_SEED.get() * 100L;
            d.setDirty();
        }
        return d.jackpot100 / 100;
    }

    /** 베팅의 일부를 잭팟에 쌓는다 */
    public static void feedJackpot(BankData d, long bet) {
        jackpot(d);
        double boost = Happenings.happyHour(null) ? 2.0 : 1.0;
        d.jackpot100 += Math.round(bet * CasinoConfig.JACKPOT_RATE.get() * 100 * boost);
        d.setDirty();
    }

    /** 잭팟의 share(0~1) 만큼 터뜨린다. 다 터지면 하우스가 기본금을 다시 채운다 */
    public static long hitJackpot(BankData d, double share) {
        long pot = jackpot(d);
        long win = Math.max(1, (long) Math.floor(pot * Math.min(1.0, share)));
        d.jackpot100 -= win * 100;
        long seed = CasinoConfig.JACKPOT_SEED.get() * 100L;
        if (d.jackpot100 < seed) d.jackpot100 = seed;
        d.setDirty();
        return win;
    }
}
