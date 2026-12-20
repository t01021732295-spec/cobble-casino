package com.snolred.cobblecasino.game;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * 0.8.0 음료 13종. 음료 자판기 · 커피 머신 · 칵테일 바에서 칩으로 산다 (칩이 빠져나가는 길).
 * 마시면 짧은 효과가 붙는다. 위스키는 골드, 샴페인은 VVIP, 블랙 다이아 칵테일은 블랙 다이아몬드 등급만 바에서 주문할 수 있다.
 * 해피 아워 사건 중에는 반값.
 */
public final class Drinks {
    private Drinks() {}

    public static final int MACHINE = 0, COFFEE = 1, BAR = 2;
    public static final String[] SHOP_NAME = {"음료 자판기", "커피 머신", "칵테일 바"};

    public record Fx(Holder<MobEffect> effect, int seconds, int amp) {
        public MobEffectInstance make() {
            return new MobEffectInstance(effect, Math.max(1, seconds * 20), amp);
        }
    }

    public record Drink(String id, String name, String nameEn, long price, int shop, int minTier, String desc, boolean glass, List<Fx> fx) {}

    public static final List<Drink> ALL = List.of(
            new Drink("cobble_cola", "코블 콜라", "Cobble Cola", 30, MACHINE, 1, "신속 I 60초", false,
                    List.of(new Fx(MobEffects.SPEED, 60, 0))),
            new Drink("energy_drink", "에너지 드링크", "Energy Drink", 60, MACHINE, 1, "성급함 I 2분 · 신속 I 30초", false,
                    List.of(new Fx(MobEffects.HASTE, 120, 0), new Fx(MobEffects.SPEED, 30, 0))),
            new Drink("orange_juice", "오렌지 주스", "Orange Juice", 40, MACHINE, 1, "재생 I 8초", false,
                    List.of(new Fx(MobEffects.REGENERATION, 8, 0))),
            new Drink("bottled_water", "생수", "Bottled Water", 10, MACHINE, 1, "포만감 조금", false,
                    List.of(new Fx(MobEffects.SATURATION, 1, 0))),
            new Drink("americano", "아메리카노", "Americano", 50, COFFEE, 1, "성급함 I 3분", true,
                    List.of(new Fx(MobEffects.HASTE, 180, 0))),
            new Drink("cafe_latte", "카페 라테", "Caffe Latte", 60, COFFEE, 1, "성급함 I 90초 · 흡수 I 60초", true,
                    List.of(new Fx(MobEffects.HASTE, 90, 0), new Fx(MobEffects.ABSORPTION, 60, 0))),
            new Drink("lucky_seven", "럭키 세븐 칵테일", "Lucky Seven", 150, BAR, 1, "행운 I 5분", true,
                    List.of(new Fx(MobEffects.LUCK, 300, 0))),
            new Drink("mojito", "모히토", "Mojito", 120, BAR, 1, "신속 I · 점프 강화 I 90초", true,
                    List.of(new Fx(MobEffects.SPEED, 90, 0), new Fx(MobEffects.JUMP_BOOST, 90, 0))),
            new Drink("blue_lagoon", "블루 라군", "Blue Lagoon", 120, BAR, 1, "야간 투시 · 수중 호흡 3분", true,
                    List.of(new Fx(MobEffects.NIGHT_VISION, 180, 0), new Fx(MobEffects.WATER_BREATHING, 180, 0))),
            new Drink("tequila_sunrise", "데킬라 선라이즈", "Tequila Sunrise", 120, BAR, 1, "화염 저항 2분", true,
                    List.of(new Fx(MobEffects.FIRE_RESISTANCE, 120, 0))),
            new Drink("whisky", "위스키 온더록", "Whisky on the Rocks", 300, BAR, 4, "힘 I 90초 · 잠깐 어지러움", true,
                    List.of(new Fx(MobEffects.STRENGTH, 90, 0), new Fx(MobEffects.NAUSEA, 6, 0))),
            new Drink("champagne", "샴페인", "Champagne", 800, BAR, 7, "행운 II 5분 · 흡수 II 2분 · 재생 I 10초", true,
                    List.of(new Fx(MobEffects.LUCK, 300, 1), new Fx(MobEffects.ABSORPTION, 120, 1), new Fx(MobEffects.REGENERATION, 10, 0))),
            new Drink("black_diamond_cocktail", "블랙 다이아 칵테일", "Black Diamond Cocktail", 3000, BAR, 10, "행운 III 10분 · 저항 I · 신속 I 5분", true,
                    List.of(new Fx(MobEffects.LUCK, 600, 2), new Fx(MobEffects.RESISTANCE, 300, 0), new Fx(MobEffects.SPEED, 300, 0))));

    public static Drink byId(String id) {
        for (Drink d : ALL) if (d.id().equals(id)) return d;
        return null;
    }
}
