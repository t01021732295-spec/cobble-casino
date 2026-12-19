package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * 창구 직원 NPC: 은행원(은행 창구) · 환전원(환전소). 창구를 웅크리고 빈손으로 우클릭하면 출근 / 퇴근.
 * 직원을 우클릭하면 그 창구 화면이 열린다. 딜러처럼 다치지 않고 움직이지 않는다.
 */
public class StaffEntity extends DealerEntity {
    public StaffEntity(EntityType<? extends StaffEntity> type, Level level) {
        super(type, level);
    }

    private boolean banker() {
        return this.getType() == ModEntities.BANKER.get();
    }

    private boolean counterOk(BlockState s) {
        return banker() ? s.is(ModBlocks.BANK_COUNTER.get()) : s.is(ModBlocks.EXCHANGE_COUNTER.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            BlockPos t = table();
            if (t != null && counterOk(this.level().getBlockState(t))) {
                if (banker()) com.snolred.cobblecasino.menu.BankMenu.open(sp, t);
                else com.snolred.cobblecasino.menu.ExchangeMenu.open(sp, t);
            } else {
                sp.sendOverlayMessage(Component.literal("창구가 없어졌어요").withStyle(ChatFormatting.GRAY));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void aiStep() {
        if (this.level().isClientSide() || this.tickCount % 100 != 9) {
            super.baseAiStep();
            return;
        }
        super.baseAiStep();
        BlockPos t = table();
        if (t != null && this.level().isLoaded(t) && !counterOk(this.level().getBlockState(t))) this.discard();
    }

    /** 창구 블록 동작을 감싼다: 웅크리고 빈손 우클릭 = 직원 부르기/보내기, 아니면 원래 화면 */
    public static java.util.function.BiConsumer<ServerPlayer, BlockPos> wrap(boolean banker, java.util.function.BiConsumer<ServerPlayer, BlockPos> opener) {
        return (sp, pos) -> {
            if (sp.isShiftKeyDown() && sp.getMainHandItem().isEmpty()) toggle(sp, pos, banker);
            else opener.accept(sp, pos);
        };
    }

    public static @Nullable StaffEntity find(ServerLevel level, BlockPos pos) {
        for (StaffEntity e : level.getEntitiesOfClass(StaffEntity.class, new AABB(pos).inflate(4))) {
            if (pos.equals(e.table())) return e;
        }
        return null;
    }

    private static void toggle(ServerPlayer sp, BlockPos pos, boolean banker) {
        ServerLevel level = (ServerLevel) sp.level();
        StaffEntity old = find(level, pos);
        String who = banker ? "은행원" : "환전원";
        if (old != null) {
            old.discard();
            sp.sendOverlayMessage(Component.literal(who + "이 퇴근했어요").withStyle(ChatFormatting.GRAY));
            return;
        }
        BlockState st = level.getBlockState(pos);
        Direction f = st.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? st.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        BlockPos at = pos.relative(f.getOpposite());
        StaffEntity e = (banker ? ModEntities.BANKER.get() : ModEntities.EXCHANGER.get()).create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        float yaw = f.toYRot();
        e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(pos);
        level.addFreshEntity(e);
        sp.sendOverlayMessage(Component.literal(who + "이 출근했어요. 직원을 우클릭해도 창구를 쓸 수 있어요").withStyle(ChatFormatting.GREEN));
    }
}
