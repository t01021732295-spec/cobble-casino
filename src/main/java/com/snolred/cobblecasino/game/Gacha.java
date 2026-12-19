package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 경품 뽑기 (뽑기 머신): 한 번 100칩, 10번 1,000칩. 경품처럼 깨끗한 칩으로만 돌린다 (더러운 칩으로 경품을 사는 세탁 길을 막으려고).
 * 등급: 전설 0.5% · 희귀 3% · 고급 12% · 일반. 50번 안에 전설이 안 나오면 50번째는 전설 확정 (보장 카운트는 사람마다 저장).
 * 경품 가치(경품 상점 가격) 기준 환수율 약 86%.
 */
public final class Gacha {
    private Gacha() {}

    public static final long PRICE = 100;
    public static final int PITY = 50;
    public static final String[] GRADE = {"전설", "희귀", "고급", "일반"};
    public static final int[] GRADE_COLOR = {0xFFFFC83D, 0xFFB26BFF, 0xFF4FC3FF, 0xFFC9C0B3};
    /** 1만 분의 몇: 전설 · 희귀 · 고급 (나머지 일반) */
    public static final int[] CHANCE = {50, 300, 1200};

    public record Prize(int grade, String name, int value, Supplier<Item> item, int count) {}

    private static Item v(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(path));
    }

    public static final List<Prize> ALL = List.of(
            new Prize(0, "샹들리에", 1800, ModItems.CHANDELIER::get, 1),
            new Prize(0, "미니 슬롯머신 + 골드 바 의자", 1800, ModItems.MINI_SLOT::get, 1),
            new Prize(0, "경험치 병 32개", 1800, () -> Items.EXPERIENCE_BOTTLE, 32),
            new Prize(1, "골드 바 의자", 600, ModItems.GOLD_STOOL::get, 1),
            new Prize(1, "네온 간판 블록 2개", 800, ModItems.NEON_SIGN::get, 2),
            new Prize(1, "안장", 600, () -> Items.SADDLE, 1),
            new Prize(1, "경험치 병 8개", 450, () -> Items.EXPERIENCE_BOTTLE, 8),
            new Prize(2, "카지노 지도", 150, ModItems.CASINO_MAP::get, 1),
            new Prize(2, "칩 무늬 타일 6개", 150, ModItems.CHIP_TILE::get, 6),
            new Prize(2, "레드 카펫 30장", 150, () -> v("red_carpet"), 30),
            new Prize(3, "레드 카펫 2장", 10, () -> v("red_carpet"), 2),
            new Prize(3, "폭죽 로켓 2개", 10, () -> Items.FIREWORK_ROCKET, 2),
            new Prize(3, "쿠키 4개", 8, () -> Items.COOKIE, 4),
            new Prize(3, "칩 무늬 타일 1개", 25, ModItems.CHIP_TILE::get, 1));

    public static int pity(CasinoState cs, ServerPlayer p) {
        return cs.perk(p.getUUID()).getIntOr("gacha_pity", 0);
    }

    /** 한 번 뽑기 (보장 카운트 반영). 경품 인덱스 */
    public static int pull(CasinoState cs, ServerPlayer p, RandomSource r) {
        int pity = pity(cs, p) + 1;
        int grade;
        if (pity >= PITY) grade = 0;
        else {
            int roll = r.nextInt(10000), acc = 0;
            grade = 3;
            for (int g = 0; g < 3; g++) {
                acc += CHANCE[g];
                if (roll < acc) {
                    grade = g;
                    break;
                }
            }
        }
        cs.perk(p.getUUID()).putInt("gacha_pity", grade == 0 ? 0 : pity);
        cs.setDirty();
        return pick(grade, r);
    }

    static int pick(int grade, RandomSource r) {
        List<Integer> in = new ArrayList<>();
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).grade() == grade) in.add(i);
        return in.get(r.nextInt(in.size()));
    }

    /** 건넬 아이템 (미니 슬롯 경품에는 골드 바 의자가 같이) */
    public static List<ItemStack> stacks(int idx) {
        Prize p = ALL.get(idx);
        List<ItemStack> out = new ArrayList<>();
        out.add(new ItemStack(p.item().get(), p.count()));
        if (p.name().startsWith("미니 슬롯머신 +")) out.add(new ItemStack(ModItems.GOLD_STOOL.get(), 1));
        return out;
    }

    /** 점검: 보장 포함 기대 가치 */
    public static String check(int n, RandomSource r) {
        long value = 0;
        int pity = 0, leg = 0;
        for (int i = 0; i < n; i++) {
            pity++;
            int grade;
            if (pity >= PITY) grade = 0;
            else {
                int roll = r.nextInt(10000), acc = 0;
                grade = 3;
                for (int g = 0; g < 3; g++) {
                    acc += CHANCE[g];
                    if (roll < acc) {
                        grade = g;
                        break;
                    }
                }
            }
            if (grade == 0) {
                pity = 0;
                leg++;
            }
            value += ALL.get(pick(grade, r)).value();
        }
        return String.format("RTP_GACHA %.2f%% · 전설 %.2f%%", value * 100.0 / (n * PRICE), leg * 100.0 / n);
    }
}
