package com.snolred.cobblecasino.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 모델 모양대로 고르기 · 충돌 상자를 만든다 (ShapeData 표, 북쪽 기준 → 블록 방향으로 돌림).
 * 블록 상태마다 한 번만 만들어 둔다.
 */
public final class ModShapes {
    private ModShapes() {}

    private static final Map<BlockState, VoxelShape> CACHE = new ConcurrentHashMap<>();

    /** 표에 없으면 null (원래 모양을 쓴다) */
    public static VoxelShape of(BlockState state) {
        VoxelShape s = CACHE.get(state);
        if (s != null) return s == NONE ? null : s;
        s = build(state);
        CACHE.put(state, s == null ? NONE : s);
        return s;
    }

    private static final VoxelShape NONE = Shapes.empty();

    private static VoxelShape build(BlockState state) {
        Block b = state.getBlock();
        String name = BuiltInRegistries.BLOCK.getKey(b).getPath();
        double[][][] parts = ShapeData.BOXES.get(name);
        if (parts == null) return null;
        int part = 0;
        if (state.hasProperty(TwoPartBlock.EXTRA)) part = state.getValue(TwoPartBlock.EXTRA) ? 1 : 0;
        else if (state.hasProperty(QuadBlock.PART)) part = state.getValue(QuadBlock.PART);
        if (part >= parts.length) part = 0;
        Direction f = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        VoxelShape out = Shapes.empty();
        for (double[] bx : parts[part]) out = Shapes.or(out, rotated(bx, f));
        return out.optimize();
    }

    /** 모델 회전(블록 상태 y)과 같은 방향: 위에서 봐서 시계 방향 */
    private static VoxelShape rotated(double[] b, Direction f) {
        double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        double nx0, nz0, nx1, nz1;
        switch (f) {
            case EAST -> { nx0 = 16 - z1; nx1 = 16 - z0; nz0 = x0; nz1 = x1; }
            case SOUTH -> { nx0 = 16 - x1; nx1 = 16 - x0; nz0 = 16 - z1; nz1 = 16 - z0; }
            case WEST -> { nx0 = z0; nx1 = z1; nz0 = 16 - x1; nz1 = 16 - x0; }
            default -> { nx0 = x0; nx1 = x1; nz0 = z0; nz1 = z1; }
        }
        return Block.box(nx0, y0, nz0, nx1, y1, nz1);
    }
}
