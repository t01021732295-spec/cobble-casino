package com.snolred.cobblecasino.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * 실제 판과 맞춰 움직이는 블록 (슬롯 릴 · 룰렛 휠 · 빅 휠). 평소엔 멈춘 그림, 누가 돌리면 SPIN=true 로 움직이는 그림이 되고
 * 정해진 틱 뒤에 다시 멈춘다. 블록 상태 하나만 바꾸므로 렉이 없다.
 */
public final class Spinning {
    private Spinning() {}

    public static final BooleanProperty SPIN = BooleanProperty.create("spin");

    /** 이 자리(어느 칸이든)의 게임 블록을 ticks 동안 돌린다. 돌릴 수 없는 블록이면 아무것도 안 함 */
    public static void spin(ServerLevel level, BlockPos pos, int ticks) {
        List<BlockPos> parts = parts(level, pos);
        if (parts.isEmpty()) return;
        set(level, parts, true);
        BlockPos main = parts.get(0);
        level.scheduleTick(main, level.getBlockState(main).getBlock(), ticks);
    }

    static void stop(ServerLevel level, BlockPos main) {
        List<BlockPos> parts = parts(level, main);
        if (!parts.isEmpty()) set(level, parts, false);
    }

    private static void set(ServerLevel level, List<BlockPos> parts, boolean on) {
        for (BlockPos p : parts) {
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(SPIN) && s.getValue(SPIN) != on) level.setBlock(p, s.setValue(SPIN, on), Block.UPDATE_CLIENTS);
        }
    }

    /** 본체가 맨 앞 */
    private static List<BlockPos> parts(ServerLevel level, BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        BlockState s = level.getBlockState(pos);
        if (!s.hasProperty(SPIN)) return out;
        if (s.getBlock() instanceof SpinTwoPartBlock b) {
            BlockPos main = b.mainPos(s, pos);
            out.add(main);
            out.add(main.relative(b.toExtra(s.getValue(TwoPartBlock.FACING))));
        } else if (s.getBlock() instanceof SpinQuadBlock) {
            BlockPos main = QuadBlock.mainPos(s, pos);
            Direction f = s.getValue(QuadBlock.FACING);
            for (int part = 0; part < 4; part++) out.add(QuadBlock.partPos(main, f, part));
        }
        return out;
    }
}
