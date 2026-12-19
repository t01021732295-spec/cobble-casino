package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.Zones;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 게임 블록 공통: 카지노 인장 구역 안에서만 화면이 열린다 (설정으로 끌 수 있음) */
public final class Games {
    private Games() {}

    public static BiConsumer<ServerPlayer, BlockPos> inZone(BiConsumer<ServerPlayer, BlockPos> opener) {
        return (sp, pos) -> {
            if (CasinoConfig.GAMES_NEED_SEAL.get() && sp.level() instanceof ServerLevel level && !Zones.inside(level, pos)) {
                sp.sendOverlayMessage(Component.literal("🎰 카지노 인장 구역(반경 " + CasinoConfig.SEAL_RADIUS.get() + "칸) 안에서만 작동해요")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            opener.accept(sp, pos);
        };
    }
}
