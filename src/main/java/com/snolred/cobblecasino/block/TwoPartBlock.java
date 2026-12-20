package com.snolred.cobblecasino.block;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * 두 칸짜리 블록. 본체(EXTRA=false)와 짝 칸(EXTRA=true)으로 이루어진다.
 * ATM 은 위로 두 칸(1×2), 은행 창구는 옆으로 두 칸(2×1, 앞에서 봤을 때 오른쪽).
 * 짝 칸을 눌러도 본체 화면이 열리고, 어느 쪽을 부숴도 둘 다 사라진다.
 */
public class TwoPartBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty EXTRA = BooleanProperty.create("extra");
    private final BiConsumer<ServerPlayer, BlockPos> opener;
    private final boolean vertical;

    public TwoPartBlock(Properties properties, BiConsumer<ServerPlayer, BlockPos> opener, boolean vertical) {
        super(properties);
        this.opener = opener;
        this.vertical = vertical;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EXTRA, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EXTRA);
    }

    /** 본체에서 짝 칸으로 가는 방향 */
    public Direction toExtra(Direction facing) {
        return vertical ? Direction.UP : facing.getCounterClockWise();
    }

    public BlockPos mainPos(BlockState state, BlockPos pos) {
        return state.getValue(EXTRA) ? pos.relative(toExtra(state.getValue(FACING)).getOpposite()) : pos;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos other = ctx.getClickedPos().relative(toExtra(facing));
        Level level = ctx.getLevel();
        if (level.isOutsideBuildHeight(other) || !level.getBlockState(other).canBeReplaced(ctx)) return null;
        return this.defaultBlockState().setValue(FACING, facing).setValue(EXTRA, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!state.getValue(EXTRA)) {
            level.setBlock(pos.relative(toExtra(state.getValue(FACING))), state.setValue(EXTRA, true), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    /** 짝을 잃은 칸은 사라진다 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        Direction toPartner = state.getValue(EXTRA) ? toExtra(state.getValue(FACING)).getOpposite() : toExtra(state.getValue(FACING));
        if (dir == toPartner) {
            boolean ok = neighborState.is(this) && neighborState.getValue(EXTRA) != state.getValue(EXTRA)
                    && neighborState.getValue(FACING) == state.getValue(FACING);
            if (!ok) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighborState, random);
    }

    /** 짝 칸을 부수면 본체를 부숴서 본체 아이템이 떨어지게 한다 */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(EXTRA)) {
            BlockPos main = mainPos(state, pos);
            BlockState ms = level.getBlockState(main);
            if (ms.is(this) && !ms.getValue(EXTRA)) level.destroyBlock(main, !player.isCreative(), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** 짝 칸은 아무것도 떨어뜨리지 않는다 (본체만 블록 아이템 1개) */
    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return state.getValue(EXTRA) ? java.util.List.of() : super.getDrops(state, params);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) opener.accept(sp, mainPos(state, pos).immutable());
        return InteractionResult.SUCCESS;
    }

    /** 모델 모양대로 (ModShapes 표) */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                                                                 net.minecraft.world.phys.shapes.CollisionContext ctx) {
        net.minecraft.world.phys.shapes.VoxelShape s = ModShapes.of(state);
        return s != null ? s : super.getShape(state, level, pos, ctx);
    }
}
