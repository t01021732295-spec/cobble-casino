package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.game.TableGames;
import com.snolred.cobblecasino.menu.StreakMenu;
import com.snolred.cobblecasino.menu.TableGameMenu;
import com.snolred.cobblecasino.registry.ModBlocks;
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

/**
 * 0.11.0 딜러 피에레트 (아프테리아의 종이 광대 정령): 흰/검 반반 단발, 빨간 눈, 미니 실크햇, 할리퀸 레오타드.
 * 2층 하이로우 테이블 · 빅 휠 뒤에 선다. 우클릭하면 그 테이블 화면이 열린다. 다치지 않고 움직이지 않는다.
 */
public class PierretteEntity extends DealerEntity {
    private static final String[] LINES = {"자, 쇼 타임! 다음 카드는 위일까 아래일까?", "웃어요. 광대 앞에서 우는 손님은 없거든요", "종이 가면 뒤의 제 표정이 궁금해요?"};

    public PierretteEntity(EntityType<? extends PierretteEntity> type, Level level) {
        super(type, level);
    }

    private static int kindOf(BlockState s) {
        if (s.is(ModBlocks.HILO_TABLE.get())) return 100;
        if (s.is(ModBlocks.BIG_WHEEL.get())) return TableGames.BIG_WHEEL;
        return -1;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            BlockPos t = table();
            int k = t == null ? -1 : kindOf(this.level().getBlockState(t));
            if (k == 100) com.snolred.cobblecasino.game.Games.inZone((p, pos) -> StreakMenu.open(p, pos, StreakMenu.HILO)).accept(sp, t);
            else if (k >= 0) com.snolred.cobblecasino.game.Games.inZone(TableGameMenu.opener(k)).accept(sp, t);
            else sp.sendOverlayMessage(Component.literal("🎭 피에레트: " + LINES[Math.floorMod(this.tickCount / 100, LINES.length)]).withStyle(ChatFormatting.RED));
        }
        return InteractionResult.SUCCESS;
    }

    /** 테이블 뒤(앞면 반대쪽)에 피에레트를 세운다 */
    public static void spawn(ServerLevel level, BlockPos table) {
        BlockState st = level.getBlockState(table);
        Direction f = st.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? st.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        BlockPos at = table.relative(f.getOpposite());
        PierretteEntity e = com.snolred.cobblecasino.registry.ModEntities.PIERRETTE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        float yaw = f.toYRot();
        e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(table);
        e.setCustomName(Component.literal("딜러 피에레트").withStyle(ChatFormatting.RED));
        level.addFreshEntity(e);
    }

    @Override
    public void aiStep() {
        super.baseAiStep();
        if (this.level().isClientSide() || this.tickCount % 100 != 17) return;
        BlockPos t = table();
        if (t != null && this.level().isLoaded(t) && kindOf(this.level().getBlockState(t)) < 0) this.discard();
    }
}
