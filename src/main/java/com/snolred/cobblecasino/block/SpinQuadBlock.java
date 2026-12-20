package com.snolred.cobblecasino.block;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 2×2 룰렛 테이블: 누가 돌릴 때만 휠이 돈다 */
public class SpinQuadBlock extends QuadBlock {
    public SpinQuadBlock(Properties properties, BiConsumer<ServerPlayer, BlockPos> opener, VoxelShape shape) {
        super(properties, opener, shape);
        this.registerDefaultState(this.defaultBlockState().setValue(Spinning.SPIN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(Spinning.SPIN);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Spinning.stop(level, pos);
    }
}
