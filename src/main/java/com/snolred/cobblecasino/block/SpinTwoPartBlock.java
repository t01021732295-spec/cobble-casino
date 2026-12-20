package com.snolred.cobblecasino.block;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** 두 칸 게임 블록 중 판과 맞춰 움직이는 것 (슬롯머신 · 빅 휠) */
public class SpinTwoPartBlock extends TwoPartBlock {
    public SpinTwoPartBlock(Properties properties, BiConsumer<ServerPlayer, BlockPos> opener, boolean vertical) {
        super(properties, opener, vertical);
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
