package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 도박 전용 모드: 야생 없이 도박만 할 때. 켜져 있으면
 * - 처음 들어온 사람에게 시작 칩 5,000 (깨끗한 칩, 한 번만)
 * - 손에 든 칩 + 계좌가 100칩 아래로 떨어지면 하루 한 번 기본 칩 1,000
 * 새로 만든 칩은 경제 기록에 '만든 칩'으로 잡힌다.
 */
public final class GambleMode {
    public static final long START = 5_000, DAILY = 1_000, BROKE = 100;

    private GambleMode() {}

    public static void tick(ServerPlayer p) {
        var server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        if (!cs.gambleMode) return;
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        CompoundTag pk = cs.perk(p.getUUID());
        if (!pk.getBooleanOr("gm_start", false)) {
            pk.putBoolean("gm_start", true);
            pk.putLong("gm_day", day);
            Chips.give(p, START, false);
            d.mint(day, START);
            cs.setDirty();
            p.sendSystemMessage(Component.literal("🎰 도박 전용 모드: 시작 칩 " + GameTime.fmt(START) + "칩을 드렸어요. 다 잃으면 하루 한 번 " + GameTime.fmt(DAILY) + "칩을 받아요")
                    .withStyle(ChatFormatting.GOLD));
            return;
        }
        if (pk.getLongOr("gm_day", -1L) == day) return;
        long wealth = Wager.available(p) + d.account(p.getUUID()).map(a -> a.balance).orElse(0L);
        if (wealth >= BROKE) return;
        pk.putLong("gm_day", day);
        Chips.give(p, DAILY, false);
        d.mint(day, DAILY);
        cs.setDirty();
        p.sendSystemMessage(Component.literal("🎁 오늘의 기본 칩 " + GameTime.fmt(DAILY) + "칩이 들어왔어요 (하루 한 번)").withStyle(ChatFormatting.GREEN));
    }
}
