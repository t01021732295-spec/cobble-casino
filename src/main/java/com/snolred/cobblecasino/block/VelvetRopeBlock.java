package com.snolred.cobblecasino.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 벨벳 로프. 옆 칸의 벨벳 로프와 저절로 이어진다 (울타리처럼).
 * POST = 금색 기둥이 있는 칸. 웅크리고 놓으면 기둥 없이 로프만 걸린 칸이 된다.
 */
public class VelvetRopeBlock extends Block {
    public static final BooleanProperty POST = BooleanProperty.create("post");
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    private static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Direction.class);
    static {
        SIDES.put(Direction.NORTH, NORTH);
        SIDES.put(Direction.EAST, EAST);
        SIDES.put(Direction.SOUTH, SOUTH);
        SIDES.put(Direction.WEST, WEST);
    }

    private static final VoxelShape POST_SHAPE = Block.box(6.5D, 0D, 6.5D, 9.5D, 14D, 9.5D);
    private static final Map<Direction, VoxelShape> SIDE_SHAPE = new EnumMap<>(Direction.class);
    static {
        SIDE_SHAPE.put(Direction.NORTH, Block.box(7D, 7.5D, 0D, 9D, 11.5D, 8D));
        SIDE_SHAPE.put(Direction.SOUTH, Block.box(7D, 7.5D, 8D, 9D, 11.5D, 16D));
        SIDE_SHAPE.put(Direction.WEST, Block.box(0D, 7.5D, 7D, 8D, 11.5D, 9D));
        SIDE_SHAPE.put(Direction.EAST, Block.box(8D, 7.5D, 7D, 16D, 11.5D, 9D));
    }

    public VelvetRopeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(POST, true)
                .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POST, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        boolean post = ctx.getPlayer() == null || !ctx.getPlayer().isShiftKeyDown();
        return connect(ctx.getLevel(), ctx.getClickedPos(), this.defaultBlockState().setValue(POST, post));
    }

    /** 사방의 로프를 보고 이어진 면을 정한다 */
    public static BlockState connect(BlockGetter level, BlockPos pos, BlockState state) {
        for (Map.Entry<Direction, BooleanProperty> e : SIDES.entrySet()) {
            state = state.setValue(e.getValue(), level.getBlockState(pos.relative(e.getKey())).getBlock() instanceof VelvetRopeBlock);
        }
        return state;
    }

    /** 이미 놓인 로프 칸을 이웃에 맞게 다시 잇는다 (건물 짓기처럼 이웃 갱신 없이 놓았을 때) */
    public static void reconnect(LevelAccessor level, BlockPos pos, int flags) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof VelvetRopeBlock) level.setBlock(pos, connect(level, pos, s), flags);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BooleanProperty p = SIDES.get(dir);
        if (p != null) return state.setValue(p, neighborState.getBlock() instanceof VelvetRopeBlock);
        return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        boolean any = false;
        VoxelShape s = Shapes.empty();
        for (Map.Entry<Direction, BooleanProperty> e : SIDES.entrySet()) {
            if (state.getValue(e.getValue())) {
                s = Shapes.or(s, SIDE_SHAPE.get(e.getKey()));
                any = true;
            }
        }
        if (state.getValue(POST) || !any) s = Shapes.or(s, POST_SHAPE);
        return s;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        // 울타리처럼 넘어가지 못하게 1.5칸 높이로 막는다
        VoxelShape s = Shapes.empty();
        boolean any = false;
        for (Map.Entry<Direction, BooleanProperty> e : SIDES.entrySet()) {
            if (state.getValue(e.getValue())) {
                VoxelShape b = SIDE_SHAPE.get(e.getKey());
                s = Shapes.or(s, Block.box(b.min(Direction.Axis.X) * 16, 0D, b.min(Direction.Axis.Z) * 16,
                        b.max(Direction.Axis.X) * 16, 24D, b.max(Direction.Axis.Z) * 16));
                any = true;
            }
        }
        if (state.getValue(POST) || !any) s = Shapes.or(s, Block.box(6.5D, 0D, 6.5D, 9.5D, 24D, 9.5D));
        return s;
    }
}
