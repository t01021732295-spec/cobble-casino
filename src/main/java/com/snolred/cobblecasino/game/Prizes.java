package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.registry.ModItems;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;

/**
 * 경품 15종 (꾸미기 8 · 편의 4 · 한정 3). 이름 · 값 · 설명은 서버와 화면이 같이 쓰고, 재고와 할인은 서버가 정해 보낸다.
 * 네더라이트 · 엘리트라 · 네더의 별 · 보스 드롭처럼 야생 진행의 핵심은 넣지 않는다.
 */
public final class Prizes {
    private Prizes() {}

    public static final String[] TABS = {"꾸미기", "편의", "한정"};

    /** weekly = 한 주 재고 (-1 = 언제나 있음) */
    public record Prize(String id, int tab, String name, long price, int weekly, int count, Supplier<Item> item, String desc) {}

    public static final List<Prize> ALL = List.of(
            new Prize("neon_sign", 0, "네온 간판 블록", 400, -1, 1, ModItems.NEON_SIGN::get, "빛 레벨 15로 빛나는 분홍 네온 블록이에요."),
            new Prize("chip_tile", 0, "칩 무늬 타일 8개", 200, -1, 8, ModItems.CHIP_TILE::get, "빨강·흰 칩 무늬 바닥 타일 8개예요."),
            new Prize("carpet", 0, "레드 카펫 16장", 80, -1, 16, () -> vanilla("red_carpet"), "카지노 바닥용 빨간 카펫 16장이에요."),
            new Prize("mini_slot", 0, "미니 슬롯머신 장식", 1200, -1, 1, ModItems.MINI_SLOT::get, "작게 빛나는 장식용 슬롯머신이에요. 돌릴 수는 없어요."),
            new Prize("gold_stool", 0, "골드 바 의자", 600, -1, 1, ModItems.GOLD_STOOL::get, "카운터 앞에 두는 금색 바 의자예요."),
            new Prize("chandelier", 0, "샹들리에", 1800, -1, 1, ModItems.CHANDELIER::get, "천장에 다는 금빛 샹들리에, 빛 레벨 15예요."),
            new Prize("rabbit_statue", 0, "행운의 토끼 조각상", 3500, -1, 1, ModItems.RABBIT_STATUE::get, "카지노 입구용 하얀 토끼 조각상이에요."),
            new Prize("banner", 0, "잭팟 깃발", 300, -1, 1, () -> vanilla("yellow_banner"), "빨강 무늬가 들어간 금색 잭팟 깃발이에요."),
            new Prize("xp", 1, "경험치 병 16개", 900, -1, 16, () -> Items.EXPERIENCE_BOTTLE, "마법 부여에 쓸 경험치를 모으는 데 좋아요."),
            new Prize("name_tag", 1, "이름표", 250, -1, 1, () -> Items.NAME_TAG, "몹이나 아이템에 이름을 붙여요."),
            new Prize("saddle", 1, "안장", 350, -1, 1, () -> Items.SADDLE, "말이나 돼지를 탈 때 필요해요."),
            new Prize("casino_map", 1, "카지노 지도", 150, -1, 1, ModItems.CASINO_MAP::get, "우클릭하면 가장 가까운 카지노의 방향과 거리를 알려 줘요."),
            new Prize("rabbit_foot", 2, "행운의 토끼발", 5000, 3, 1, ModItems.LUCKY_RABBIT_FOOT::get, "손에 들고 있으면 행운 I이 붙어 낚시 보물이 조금 더 잘 나와요."),
            new Prize("neon_jacket", 2, "네온 재킷", 12000, 1, 1, ModItems.NEON_JACKET::get, "분홍·보라로 빛나는 재킷. 입으면 네온 불꽃이 따라다녀요."),
            new Prize("party_hat", 2, "금빛 파티 모자", 8000, 2, 1, ModItems.GOLD_PARTY_HAT::get, "반짝이는 금색 고깔모자예요. 부서지지 않아요."));

    /** 바닐라 아이템을 이름으로 (색 있는 블록은 26.x 에서 상수 이름이 바뀌어서) */
    private static Item vanilla(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(path));
    }

    public static Prize byId(String id) {
        for (Prize p : ALL) if (p.id().equals(id)) return p;
        return null;
    }

    /** 실제로 건넬 아이템 (서버) */
    public static ItemStack make(Prize p, HolderLookup.Provider reg) {
        ItemStack s = new ItemStack(p.item().get(), p.count());
        if (p.id().equals("banner")) {
            var pats = reg.lookupOrThrow(Registries.BANNER_PATTERN);
            BannerPatternLayers layers = new BannerPatternLayers.Builder()
                    .add(pats.getOrThrow(BannerPatterns.STRIPE_BOTTOM), DyeColor.RED)
                    .add(pats.getOrThrow(BannerPatterns.RHOMBUS_MIDDLE), DyeColor.RED)
                    .add(pats.getOrThrow(BannerPatterns.CIRCLE_MIDDLE), DyeColor.YELLOW)
                    .add(pats.getOrThrow(BannerPatterns.BORDER), DyeColor.ORANGE)
                    .build();
            s.set(DataComponents.BANNER_PATTERNS, layers);
            s.set(DataComponents.CUSTOM_NAME, Component.literal("잭팟 깃발").withStyle(ChatFormatting.GOLD));
        }
        return s;
    }

    /** 이번 주 키: 이번 주 일요일의 날짜 (서버 컴퓨터 시각 기준, 일요일 0시에 바뀜) */
    public static long weekKey() {
        return LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).toEpochDay();
    }
}
