package com.snolred.cobblecasino.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 플레이어 카지노의 손님 NPC (경영). 게임 기계 앞에 서 있다가 가끔 다른 기계로 옮긴다(서버가 1분마다 옮김).
 * 걸어 다니지 않고 다치지 않는다. 사무실 블록이 없어지면 사라진다 (game.Business).
 */
public class GuestEntity extends DealerEntity {
    public static final String OFFICE = "cc_office";
    private static final String[] LINES = {"오늘은 느낌이 좋아요!", "여기 음료 맛있네요", "잭팟 한 번만…", "사장님 카지노 분위기 좋네요", "한 판만 더 하고 갈게요"};

    public GuestEntity(EntityType<? extends GuestEntity> type, Level level) {
        super(type, level);
    }

    public String office() {
        return this.getPersistentData().getStringOr(OFFICE, "");
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("🙂 손님: " + LINES[Math.floorMod(this.getUUID().hashCode() + this.tickCount / 200, LINES.length)])
                    .withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void aiStep() {
        super.baseAiStep();
        if (this.level().isClientSide() || this.tickCount % 200 != 11) return;
        if (!com.snolred.cobblecasino.game.Business.guestValid(this)) this.discard();
    }
}
