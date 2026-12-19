package com.snolred.cobblecasino.bank;

/** VIP 등급 10단계와 등급별 카드. 등급은 누적 베팅액으로 오른다 (0단계에서는 모두 1단계 그린). */
public final class Tiers {
    private Tiers() {}

    public static final String[] NAME = {"일반", "멤버", "실버", "골드", "플래티넘", "VIP", "VVIP", "다이아 VVIP", "로열", "블랙 다이아몬드"};
    public static final String[] CARD = {"그린 카드", "라임 카드", "실버 카드", "골드 카드", "플래티넘 카드", "VIP 카드", "VVIP 카드",
            "다이아 VVIP 카드", "로열 카드", "블랙 다이아몬드 카드"};
    public static final String[] SHORT = {"GREEN", "LIME", "SILVER", "GOLD", "PLATINUM", "VIP", "VVIP", "DIAMOND", "ROYAL", "BLACK"};
    public static final String[] ID = {"green", "lime", "silver", "gold", "platinum", "vip", "vvip", "diamond", "royal", "black"};
    /** 이 등급이 되는 누적 베팅(칩) */
    public static final long[] NEED = {0, 5_000, 20_000, 50_000, 100_000, 200_000, 400_000, 700_000, 1_000_000, 2_000_000};
    /** 카드 앞면 색 (화면 그림용) */
    public static final int[] COLOR = {0xFF0F7A42, 0xFF8CCF52, 0xFFC9CED4, 0xFFE0B54A, 0xFFDCE6F2, 0xFFB3122E, 0xFF5A2A8A,
            0xFF7CC8EE, 0xFF1B1B1F, 0xFF0A0A0C};
    public static final int[] TEXT = {0xFFFFFFFF, 0xFF102A08, 0xFF1D2125, 0xFF2A1D03, 0xFF1D2125, 0xFFF8DD85, 0xFFF4EBFF,
            0xFF0B2A40, 0xFFE9C46A, 0xFFFFFFFF};

    /** 1 ~ 10 */
    public static int tierFor(long totalBet) {
        int t = 1;
        for (int i = 0; i < NEED.length; i++) if (totalBet >= NEED[i]) t = i + 1;
        return t;
    }

    public static int clamp(int tier) {
        return Math.max(1, Math.min(10, tier));
    }
}
