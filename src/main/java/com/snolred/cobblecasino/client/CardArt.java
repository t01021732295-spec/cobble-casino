package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Cards;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** 트럼프 카드 · 주사위 · 칩 더미 그리기 */
public final class CardArt {
    private CardArt() {}

    public static final int W = 22, H = 30;

    /** card < 0 이면 뒷면 */
    public static void card(GuiGraphicsExtractor g, int x, int y, int card) {
        UiKit.round(g, x, y + 1, W, H, 2, 0x55000000);
        UiKit.round(g, x, y, W, H, 2, 0xFF8E959D);
        if (card < 0) {
            UiKit.round(g, x + 1, y + 1, W - 2, H - 2, 2, 0xFF8A1A2C);
            for (int i = 0; i < W - 4; i += 3) g.fill(x + 2 + i, y + 2, x + 3 + i, y + H - 2, 0xFFC8243A);
            UiKit.outline(g, x + 3, y + 3, W - 6, H - 6, 0xFFE9B949);
            return;
        }
        UiKit.round(g, x + 1, y + 1, W - 2, H - 2, 2, 0xFFFBF7EF);
        int c = Cards.red(card) ? 0xFFC8243A : 0xFF1B1B1F;
        String r = Cards.RANK[Cards.rank(card)], s = Cards.SUIT[Cards.suit(card)];
        UiKit.text(g, r, x + 3, y + 3, c);
        UiKit.center(g, s, x + W / 2 + 1, y + H / 2 - 3, c);
        UiKit.right(g, s, x + W - 3, y + H - 10, c);
    }

    /** 작은 카드 (홀덤 자리용) */
    public static void small(GuiGraphicsExtractor g, int x, int y, int card) {
        int w = 15, h = 20;
        UiKit.round(g, x, y, w, h, 1, 0xFF8E959D);
        if (card < 0) {
            UiKit.round(g, x + 1, y + 1, w - 2, h - 2, 1, 0xFF8A1A2C);
            UiKit.outline(g, x + 2, y + 2, w - 4, h - 4, 0xFFE9B949);
            return;
        }
        UiKit.round(g, x + 1, y + 1, w - 2, h - 2, 1, 0xFFFBF7EF);
        int c = Cards.red(card) ? 0xFFC8243A : 0xFF1B1B1F;
        UiKit.center(g, Cards.RANK[Cards.rank(card)], x + w / 2 + 1, y + 2, c);
        UiKit.center(g, Cards.SUIT[Cards.suit(card)], x + w / 2 + 1, y + 11, c);
    }

    /** 주사위 (눈 1~6, 크기 s) */
    public static void die(GuiGraphicsExtractor g, int x, int y, int s, int n, boolean red) {
        UiKit.round(g, x, y + 1, s, s, 3, 0x66000000);
        UiKit.round(g, x, y, s, s, 3, 0xFFB9B2A4);
        UiKit.roundGradient(g, x + 1, y + 1, s - 2, s - 2, 3, 0xFFFFFFFF, 0xFFEDE7DA);
        int pip = Math.max(2, s / 6);
        int c = red || n == 1 ? 0xFFC8243A : 0xFF1B1B1F;
        int lo = x + s / 4 - pip / 2, mid = x + s / 2 - pip / 2, hi = x + s * 3 / 4 - pip / 2;
        int ty = y + s / 4 - pip / 2, my = y + s / 2 - pip / 2, by = y + s * 3 / 4 - pip / 2;
        int[][] pts = switch (n) {
            case 1 -> new int[][]{{mid, my}};
            case 2 -> new int[][]{{lo, ty}, {hi, by}};
            case 3 -> new int[][]{{lo, ty}, {mid, my}, {hi, by}};
            case 4 -> new int[][]{{lo, ty}, {hi, ty}, {lo, by}, {hi, by}};
            case 5 -> new int[][]{{lo, ty}, {hi, ty}, {mid, my}, {lo, by}, {hi, by}};
            default -> new int[][]{{lo, ty}, {hi, ty}, {lo, my}, {hi, my}, {lo, by}, {hi, by}};
        };
        for (int[] p : pts) UiKit.round(g, p[0], p[1], pip, pip, 1, c);
    }

    /** 칩 하나 (지름 d) */
    public static void chip(GuiGraphicsExtractor g, int x, int y, int d, long value) {
        int c = value >= 1000 ? 0xFFE9B949 : value >= 500 ? 0xFF6B2FA3 : value >= 100 ? 0xFF22262A : value >= 25 ? 0xFF2E8B45 : value >= 5 ? 0xFFC8243A : 0xFFF2F2F2;
        UiKit.circle(g, x, y, d, 0xFFFFFFFF);
        UiKit.circle(g, x + 1, y + 1, d - 2, c);
    }
}
