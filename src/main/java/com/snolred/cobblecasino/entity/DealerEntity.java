package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 딜러 NPC: 카드 테이블 뒤에 서서 블랙잭을 진행한다. 딜러가 붙은 카드 테이블은 블랙잭, 없으면 텍사스 홀덤.
 * 카드 테이블 화면의 '딜러 부르기'로 오고 '딜러 돌려보내기'로 간다. 다치지 않고, 걸어 다니지 않으며, 사라지지 않는다.
 * 딜러를 우클릭해도 테이블 화면이 열린다.
 */
public class DealerEntity extends WanderingTrader {
    public static final String TABLE = "cc_table";

    public DealerEntity(EntityType<? extends WanderingTrader> type, Level level) {
        super(type, level);
        this.setDespawnDelay(0);
        this.setPersistenceRequired();
    }

    /** 딜러는 다치지 않는다 (/kill 만 통함) */
    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) && super.hurtServer(level, source, amount);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public void bind(BlockPos table) {
        this.getPersistentData().putLong(TABLE, table.asLong());
    }

    public @Nullable BlockPos table() {
        long v = this.getPersistentData().getLongOr(TABLE, Long.MIN_VALUE);
        return v == Long.MIN_VALUE ? null : BlockPos.of(v);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            BlockPos t = table();
            if (t != null && this.level().getBlockState(t).is(ModBlocks.CARD_TABLE.get())) {
                com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.CardTables::open).accept(sp, t);
            } else {
                sp.sendOverlayMessage(Component.literal("🃏 딜러: 제 테이블이 없어졌네요. 카드 테이블에서 다시 불러 주세요").withStyle(ChatFormatting.GRAY));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** 직원 NPC가 딜러용 테이블 검사 없이 기본 동작만 쓰도록 */
    protected void baseAiStep() {
        super.aiStep();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || this.tickCount % 100 != 7) return;
        BlockPos t = table();
        if (t != null && this.level().isLoaded(t) && !this.level().getBlockState(t).is(ModBlocks.CARD_TABLE.get())) this.discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
