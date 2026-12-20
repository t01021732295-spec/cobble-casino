package com.snolred.cobblecasino.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 0.11.0 카지노 가운데 큰 룰렛의 바닥 휠. 가운데 기둥(GIANT_ROULETTE_HUB) 둘레 반지름 RING 칸에
 * 초록 1칸 + 빨강 · 검정이 번갈아 깔려 있고, 판이 돌면 흰 공(카펫)이 둘레를 돌다가 결과 색 칸에 멈춘다.
 * 한 번에 블록 한 칸만 바꾸므로 렉이 거의 없다.
 */
public final class GiantWheel {
    private GiantWheel() {}

    public static final int RING = 5;
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    private static final List<Spin> SPINS = new ArrayList<>();

    private static final class Spin {
        final ServerLevel level;
        final List<BlockPos> ring;
        int at, left, wait, delay = 1;
        long next;

        Spin(ServerLevel level, List<BlockPos> ring, int target) {
            this.level = level;
            this.ring = ring;
            this.at = 0;
            int n = ring.size();
            this.left = n * 3 + Math.floorMod(target, n);
        }
    }

    /** 바닥 휠 칸들 (기둥과 같은 높이 = 공이 굴러가는 칸, 아래 칸이 색 블록) 각도 순서 */
    public static List<BlockPos> ring(BlockPos hub) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -RING - 1; dx <= RING + 1; dx++) {
            for (int dz = -RING - 1; dz <= RING + 1; dz++) {
                if ((int) Math.round(Math.hypot(dx, dz)) == RING) out.add(hub.offset(dx, 0, dz));
            }
        }
        out.sort(Comparator.comparingDouble(p -> Math.atan2(p.getZ() - hub.getZ(), p.getX() - hub.getX())));
        return out;
    }

    /** 칸 색: 0번 초록, 홀수 빨강, 짝수 검정 */
    public static Block color(int i) {
        return mc(i == 0 ? "lime_concrete" : i % 2 == 1 ? "red_concrete" : "black_concrete");
    }

    /** 색 블록은 26.x 에서 이름표가 바뀌어 아이디로 찾는다 */
    private static Block mc(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", id));
    }

    private static final Block BALL = mc("white_carpet");

    private static boolean red(int n) {
        for (int r : RouletteGame.REDS) if (r == n) return true;
        return false;
    }

    public static void spin(ServerLevel level, BlockPos hub, int number) {
        List<BlockPos> ring = ring(hub);
        if (ring.isEmpty()) return;
        int n = ring.size();
        int target = 0;
        if (number != 0) {
            List<Integer> same = new ArrayList<>();
            for (int i = 1; i < n; i++) if ((i % 2 == 1) == red(number)) same.add(i);
            if (!same.isEmpty()) target = same.get(Math.floorMod(number * 7, same.size()));
        }
        // 이미 돌고 있으면 그 공을 치우고 새로 시작
        for (Iterator<Spin> it = SPINS.iterator(); it.hasNext(); ) {
            Spin s = it.next();
            if (s.level == level && s.ring.equals(ring)) {
                clearBall(s);
                it.remove();
            }
        }
        Spin s = new Spin(level, ring, target);
        s.next = level.getGameTime() + 8;
        SPINS.add(s);
        level.playSound(null, hub, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.5F, 0.6F);
    }

    private static void clearBall(Spin s) {
        BlockPos p = s.ring.get(s.at);
        if (s.level.isLoaded(p) && s.level.getBlockState(p).is(BALL)) s.level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
    }

    private static void putBall(Spin s) {
        BlockPos p = s.ring.get(s.at);
        BlockState here = s.level.getBlockState(p);
        if (here.isAir()) s.level.setBlock(p, BALL.defaultBlockState(), FLAGS);
    }

    public static void tickAll() {
        for (Iterator<Spin> it = SPINS.iterator(); it.hasNext(); ) {
            Spin s = it.next();
            long now = s.level.getGameTime();
            if (now < s.next) continue;
            if (!s.level.isLoaded(s.ring.get(s.at))) {
                it.remove();
                continue;
            }
            if (s.left <= 0) {
                // 멈춘 뒤 6초 동안 공을 두었다가 치운다
                if (s.wait == 0) {
                    BlockPos p = s.ring.get(s.at);
                    s.level.sendParticles(ParticleTypes.FIREWORK, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 25, 0.3, 0.4, 0.3, 0.05);
                    s.level.playSound(null, p, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2F, 1.0F);
                    s.wait = 1;
                    s.next = now + 120;
                    continue;
                }
                clearBall(s);
                it.remove();
                continue;
            }
            clearBall(s);
            s.at = (s.at + 1) % s.ring.size();
            s.left--;
            putBall(s);
            if (s.left % 2 == 0) {
                BlockPos p = s.ring.get(s.at);
                s.level.playSound(null, p, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            // 끝으로 갈수록 느려진다
            int d = s.left > 30 ? 1 : s.left > 15 ? 2 : s.left > 6 ? 3 : 5;
            s.next = now + d;
        }
    }
}
