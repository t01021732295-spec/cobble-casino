package com.snolred.cobblecasino.game;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 미확인 광석: 광석 상자에서 한 개 200칩(깨끗한 칩)에 사서 바닥에 놓고 곡괭이로 캐면 광물이 무작위로 나온다.
 * 칩 가치(환전소 기본 환율) 기준 환수율 약 90%. 나온 광물을 다시 환전하면 동적 환율이 내려간다.
 */
public final class MysteryOre {
    private MysteryOre() {}

    public static final long PRICE = 200;
    public static final String[] NAME = {"다이아몬드", "에메랄드", "금 주괴", "철 블록", "석탄"};
    public static final int[] CHANCE = {4, 10, 26, 40, 20};
    public static final int[][] COUNT = {{8, 16}, {15, 25}, {30, 50}, {22, 33}, {8, 24}};
    /** 칩 가치 (기본 환율: 다이아 40 · 에메랄드 10 · 금 4 · 철 블록 9) */
    public static final int[] VALUE = {40, 10, 4, 9, 0};

    public record Drop(int kind, int count) {}

    public static Drop roll(RandomSource r) {
        int x = r.nextInt(100), acc = 0;
        for (int k = 0; k < CHANCE.length; k++) {
            acc += CHANCE[k];
            if (x < acc) return new Drop(k, COUNT[k][0] + r.nextInt(COUNT[k][1] - COUNT[k][0] + 1));
        }
        return new Drop(4, 8);
    }

    public static List<ItemStack> stacks(Drop d) {
        var item = switch (d.kind()) {
            case 0 -> Items.DIAMOND;
            case 1 -> Items.EMERALD;
            case 2 -> Items.GOLD_INGOT;
            case 3 -> Items.IRON_BLOCK;
            default -> Items.COAL;
        };
        List<ItemStack> out = new ArrayList<>();
        int left = d.count();
        while (left > 0) {
            int n = Math.min(64, left);
            out.add(new ItemStack(item, n));
            left -= n;
        }
        return out;
    }

    public static String check(int n, RandomSource r) {
        long v = 0;
        for (int i = 0; i < n; i++) {
            Drop d = roll(r);
            v += (long) d.count() * VALUE[d.kind()];
        }
        return String.format("RTP_ORE %.2f%%", v * 100.0 / (n * PRICE));
    }
}
