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
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 2×2 바닥 블록 (룰렛 테이블). PART 0 = 본체(놓은 칸), 1 = 앞에서 봤을 때 오른쪽, 2 = 본체 뒤, 3 = 오른쪽 뒤.
 * 어느 칸을 눌러도 본체 화면이 열리고, 어느 칸을 부숴도 넷 다 사라지며 아이템은 본체 1개만 나온다.
 */
public class QuadBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    private final BiConsumer<ServerPlayer, BlockPos> opener;
    private final VoxelShape shape;

    public QuadBlock(Properties properties, BiConsumer<ServerPlayer, BlockPos> opener, VoxelShape shape) {
        super(properties);
        this.opener = opener;
        this.shape = shape;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** 본체 자리에서 part 칸의 자리 */
    public static BlockPos partPos(BlockPos main, Direction facing, int part) {
        BlockPos p = main;
        if ((part & 1) != 0) p = p.relative(facing.getCounterClockWise());
        if ((part & 2) != 0) p = p.relative(facing.getOpposite());
        return p;
    }

    public static BlockPos mainPos(BlockState state, BlockPos pos) {
        int part = state.getValue(PART);
        Direction f = state.getValue(FACING);
        BlockPos p = pos;
        if ((part & 1) != 0) p = p.relative(f.getClockWise());
        if ((part & 2) != 0) p = p.relative(f);
        return p;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        Level level = ctx.getLevel();
        for (int part = 1; part < 4; part++) {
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
        for (int part = 1; part < 4; part++) level.setBlock(partPos(pos, f, part), state.setValue(PART, part), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    /** 짝을 잃은 칸은 사라진다 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        int part = state.getValue(PART);
        Direction f = state.getValue(FACING);
        Direction side = (part & 1) == 0 ? f.getCounterClockWise() : f.getClockWise();
        Direction depth = (part & 2) == 0 ? f.getOpposite() : f;
        int expect = dir == side ? part ^ 1 : dir == depth ? part ^ 2 : -1;
        if (expect >= 0) {
            boolean ok = neighborState.is(this) && neighborState.getValue(PART) == expect && neighborState.getValue(FACING) == f;
            if (!ok) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighborState, random);
    }

    /** 본체가 아닌 칸을 부수면 본체를 부숴서 본체 아이템이 떨어지게 한다 */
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape s = ModShapes.of(state);
        return s != null ? s : shape;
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
