package com.snolred.cobblecasino.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 0.13.0 챌린지 기록지: 우클릭하면 엔드리스 챌린지 기록지 화면이 열린다 (시작 · 포기도 여기서) */
public class ChallengeSheetItem extends Item {
    public ChallengeSheetItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) com.snolred.cobblecasino.menu.ChallengeMenu.open(sp);
        return InteractionResult.SUCCESS;
    }
}
