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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * 3×3 벽 블록 (금고 문). PART = 줄 × 3 + 칸, 0 = 본체(놓은 칸, 왼쪽 아래), 칸은 앞에서 봤을 때 오른쪽으로, 줄은 위로.
 * 어느 칸을 눌러도 본체 화면이 열리고, 어느 칸을 부숴도 아홉 칸이 다 사라지며 아이템은 본체 1개만 나온다.
 */
public class BigBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);
    private final BiConsumer<ServerPlayer, BlockPos> opener;

    public BigBlock(Properties properties, BiConsumer<ServerPlayer, BlockPos> opener) {
        super(properties);
        this.opener = opener;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    public static BlockPos partPos(BlockPos main, Direction facing, int part) {
        return main.relative(facing.getCounterClockWise(), part % 3).above(part / 3);
    }

    public static BlockPos mainPos(BlockState state, BlockPos pos) {
        int part = state.getValue(PART);
        return pos.relative(state.getValue(FACING).getClockWise(), part % 3).below(part / 3);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        Level level = ctx.getLevel();
        for (int part = 1; part < 9; part++) {
            BlockPos other = partPos(ctx.getClickedPos(), facing, part);
            if (level.isOutsideBuildHeight(other) || !level.getBlockState(other).canBeReplaced(ctx)) return null;
        }
        return this.defaultBlockState().setValue(FACING, facing).setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (state.getValue(PART) != 0) return;
        Direction f = state.getValue(FACING);
        for (int part = 1; part < 9; part++) level.setBlock(partPos(pos, f, part), state.setValue(PART, part), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    /** 짝을 잃은 칸은 사라진다 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        int part = state.getValue(PART), col = part % 3, row = part / 3;
        Direction f = state.getValue(FACING);
        int expect = -1;
        if (dir == f.getCounterClockWise() && col < 2) expect = part + 1;
        else if (dir == f.getClockWise() && col > 0) expect = part - 1;
        else if (dir == Direction.UP && row < 2) expect = part + 3;
        else if (dir == Direction.DOWN && row > 0) expect = part - 3;
        if (expect >= 0) {
            boolean ok = neighborState.is(this) && neighborState.getValue(PART) == expect && neighborState.getValue(FACING) == f;
            if (!ok) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighborState, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(PART) != 0) {
            BlockPos main = mainPos(state, pos);
            BlockState ms = level.getBlockState(main);
            if (ms.is(this) && ms.getValue(PART) == 0) level.destroyBlock(main, !player.isCreative(), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return state.getValue(PART) != 0 ? java.util.List.of() : super.getDrops(state, params);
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
}
