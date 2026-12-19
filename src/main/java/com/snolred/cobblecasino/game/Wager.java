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
        MinecraftServer server = p.level().getServer();
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        d.addBet(p.getUUID(), bet);
        long net = payout - bet;
        if (net > 0) d.mint(day, net);
        else if (net < 0) {
            d.burn(day, -net);
            long add = Math.round(-net * CasinoConfig.LOST_VAULT_SHARE.get() * 100);
            d.lostVault100 = Math.min(CasinoConfig.LOST_VAULT_CAP.get() * 100L, d.lostVault100 + add);
        }
        d.record(day, p.getName().getString(), game, bet, payout, detail);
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
        d.jackpot100 += Math.round(bet * CasinoConfig.JACKPOT_RATE.get() * 100);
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
