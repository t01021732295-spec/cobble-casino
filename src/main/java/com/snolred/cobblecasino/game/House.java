package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 플레이어 하우스 테이블 (룰렛 · 주사위 · 카드 테이블).
 * 주인이 계좌에서 테이블 금고에 칩을 넣으면 그 테이블은 주인이 하우스가 된다.
 * 손님이 잃은 칩은 금고로, 딴 칩은 금고에서 나간다. 서버 칩 총량 · 잃은 칩 금고에는 들어가지 않는다.
 * 한 판 베팅은 금고의 10%까지, 금고가 1,000칩 밑으로 내려가면 테이블이 닫힌다.
 * 주인이 금고에서 뺄 때는 넣은 원금까지 깨끗한 칩, 넘는 이익은 더러운 칩으로 나온다.
 */
public final class House {
    private House() {}

    public static String key(Level level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.asLong();
    }

    public static CasinoState.@Nullable House of(ServerLevel level, @Nullable BlockPos pos) {
        if (pos == null) return null;
        return CasinoState.get(level.getServer()).houses.get(key(level, pos));
    }

    public static boolean open(CasinoState.House h) {
        return h.bank >= CasinoConfig.HOUSE_MIN.get();
    }

    /** 금고가 아직 다른 판에 묶이지 않은 몫 */
    public static long free(CasinoState.House h) {
        return Math.max(0, h.bank - h.reserved);
    }

    /** 한 판 최대 베팅 */
    public static long maxBet(CasinoState.House h) {
        return (long) Math.floor(h.bank * CasinoConfig.HOUSE_MAX_SHARE.get());
    }

    public static boolean reserve(CasinoState.House h, long amount) {
        if (amount <= 0) return true;
        if (free(h) < amount) return false;
        h.reserved += amount;
        return true;
    }

    public static void release(CasinoState.House h, long amount) {
        h.reserved = Math.max(0, h.reserved - Math.max(0, amount));
    }

    /** 손님 한 판의 결과를 금고에 반영하고 기록 (칩은 Wager.take · Wager.pay 로 이미 오갔음) */
    public static void settle(ServerPlayer p, CasinoState.House h, String game, long bet, long payout, String detail) {
        var server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        long net = bet - payout;
        h.bank += net;
        h.profit += net;
        if (h.bank < 0) h.bank = 0;
        cs.setDirty();
        Wager.recordPvp(p, game + " (" + h.ownerName + " 하우스)", bet, payout, detail);
        ServerPlayer owner = server.getPlayerList().getPlayer(h.owner);
        if (owner != null && Math.abs(net) >= 1000) {
            owner.sendSystemMessage(net > 0
                    ? net("🎲 내 " + game + " 테이블이 " + p.getName().getString() + " 님에게서 " + GameTime.fmt(net) + "칩을 땄어요 (금고 " + GameTime.fmt(h.bank) + ")", 0x7FE8A0)
                    : net("🎲 내 " + game + " 테이블에서 " + p.getName().getString() + " 님이 " + GameTime.fmt(-net) + "칩을 가져갔어요 (금고 " + GameTime.fmt(h.bank) + ")", 0xFF9A7A));
        }
        if (!open(h) && owner != null) {
            owner.sendSystemMessage(net("🎲 내 " + game + " 테이블 금고가 " + GameTime.fmt(CasinoConfig.HOUSE_MIN.get()) + "칩 밑으로 내려가 문을 닫았어요", 0xFF7A7A));
        }
    }

    private static net.minecraft.network.chat.Component net(String s, int color) {
        return net.minecraft.network.chat.Component.literal(s).withColor(color);
    }

    /** 이 테이블에서 이 사람이 걸 수 있는 최대 (등급 한도와 하우스 한도 중 작은 쪽) */
    public static long maxBetAt(BankData d, ServerPlayer p, CasinoState.@Nullable House h) {
        long m = Wager.maxBet(d, p);
        return h == null ? m : Math.min(m, maxBet(h));
    }

    /** 하우스 테이블에서 베팅을 막아야 하면 그 이유, 아니면 null */
    public static @Nullable String blocked(ServerPlayer p, CasinoState.@Nullable House h) {
        if (h == null) return null;
        if (h.owner.equals(p.getUUID())) return "내 하우스 테이블에서는 걸 수 없어요 (Shift+우클릭으로 금고 관리)";
        if (!open(h)) return h.ownerName + " 님 하우스 금고가 바닥나 문을 닫았어요";
        return null;
    }
}
