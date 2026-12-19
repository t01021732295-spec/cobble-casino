package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** 잭팟 전광판: 불빛이 도는 간판. 우클릭하면 지금 슬롯 공유 잭팟과 잃은 칩 금고 금액을 보여 준다 */
public final class JackpotBoard {
    private JackpotBoard() {}

    public static void show(ServerPlayer sp, BlockPos pos) {
        BankData d = BankData.get(sp.level().getServer());
        long pot = Wager.jackpot(d), vault = d.lostVault100 / 100;
        sp.sendOverlayMessage(Component.literal("💰 슬롯 잭팟 " + String.format("%,d", pot) + "칩")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        sp.sendSystemMessage(Component.literal("🎰 공유 잭팟 " + String.format("%,d", pot) + "칩 · 🔒 잃은 칩 금고 "
                + String.format("%,d", vault) + "칩").withStyle(ChatFormatting.YELLOW));
        sp.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8F, 1.6F);
    }
}
