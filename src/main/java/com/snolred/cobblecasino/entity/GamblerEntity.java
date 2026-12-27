package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 0.11.0 도박하는 손님 NPC: /casino build 카지노의 슬롯머신 · 테이블 앞에 앉아 가끔 한 판 한다 (기계가 실제로 돌고,
 * 이기면 머리 위에 딴 칩, 지면 한숨). 움직이지 않고 다치지 않는다. 기계가 없어지면 사라진다.
 * 실제 칩은 오가지 않는다 (분위기용). 20틱마다 한 번만 확인해서 가볍다.
 */
public class GamblerEntity extends DealerEntity {
    private static final String[] NAMES = {"김행운", "박올인", "이잭팟", "최대박", "정칩스", "강럭키", "조세븐", "윤더블", "한하이롤", "임베팅"};
    private static final String[] TALK = {"이번엔 진짜 온다…", "한 판만 더!", "오늘 운 좋은 것 같아요", "딜러님 살살 해 주세요", "올인 각인가?"};
    private int nextPlay = 0, resultAt = -1;
    private String name = "";

    public GamblerEntity(EntityType<? extends GamblerEntity> type, Level level) {
        super(type, level);
    }

    public static void spawn(ServerLevel level, BlockPos machine, double x, double y, double z, float yaw) {
        GamblerEntity e = com.snolred.cobblecasino.registry.ModEntities.GAMBLER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        e.snapTo(x, y, z, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(machine);
        e.name = NAMES[level.getRandom().nextInt(NAMES.length)];
        e.setCustomName(Component.literal("손님 " + e.name).withStyle(ChatFormatting.GRAY));
        level.addFreshEntity(e);
    }

    private String baseName() {
        if (name.isEmpty()) {
            Component c = this.getCustomName();
            String s = c == null ? "" : c.getString();
            name = s.startsWith("손님 ") ? s.substring(3).split(" ")[0] : NAMES[Math.floorMod(this.getUUID().hashCode(), NAMES.length)];
        }
        return name;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("🎲 손님 " + baseName() + ": " + TALK[Math.floorMod(this.tickCount / 120 + this.getId(), TALK.length)])
                    .withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void aiStep() {
        super.baseAiStep();
        if (!(this.level() instanceof ServerLevel level) || this.tickCount % 20 != 7) return;
        BlockPos t = table();
        if (t == null || !level.isLoaded(t)) return;
        if (level.getBlockState(t).isAir()) {
            this.discard();
            return;
        }
        int now = this.tickCount;
        if (nextPlay == 0) {
            nextPlay = now + 40 + Math.floorMod(this.getId() * 37, 300);
            return;
        }
        if (resultAt > 0 && now >= resultAt) {
            resultAt = -1;
            boolean win = this.random.nextFloat() < 0.3F;
            if (win) {
                int got = (1 + this.random.nextInt(20)) * 100;
                this.setCustomName(Component.literal("손님 " + baseName() + " · +" + String.format("%,d", got) + "칩!").withStyle(ChatFormatting.GOLD));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 2.0, this.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
                level.playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.35F, 1.2F);
            } else {
                this.setCustomName(Component.literal("손님 " + baseName() + " · 꽝…").withStyle(ChatFormatting.DARK_GRAY));
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.0, this.getZ(), 3, 0.15, 0.1, 0.15, 0.0);
            }
            nextPlay = now + 160 + this.random.nextInt(240);
            return;
        }
        if (resultAt < 0 && now >= nextPlay) {
            this.setCustomName(Component.literal("손님 " + baseName()).withStyle(ChatFormatting.GRAY));
            boolean slot = level.getBlockState(t).is(ModBlocks.SLOT_MACHINE.get()) || level.getBlockState(t).is(ModBlocks.ENDLESS_TOWER.get());
            if (slot) com.snolred.cobblecasino.block.Spinning.spin(level, t, 50);
            level.playSound(null, t, slot ? SoundEvents.LEVER_CLICK : SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.4F, 1.2F);
            resultAt = now + 60;
        }
    }
}
