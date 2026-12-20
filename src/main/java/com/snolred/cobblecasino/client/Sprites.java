package com.snolred.cobblecasino.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** 새 게임 화면용 작은 픽셀 그림: 달리는 동물 · 몹 얼굴/몸 · 엘리트라 탄 사람 · 캡슐 · 광석 */
public final class Sprites {
    private Sprites() {}

    private static void px(GuiGraphicsExtractor g, int x, int y, int s, int c) {
        g.fill(x, y, x + s, y + s, c);
    }

    /** 문자열 그림: 글자마다 색 (팔레트), '.' 은 빈칸 */
    public static void art(GuiGraphicsExtractor g, String[] rows, int[] pal, String keys, int x, int y, int s, boolean flip) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int n = row.length();
            for (int c = 0; c < n; c++) {
                char ch = row.charAt(c);
                int k = keys.indexOf(ch);
                if (k < 0) continue;
                int cx = flip ? n - 1 - c : c;
                px(g, x + cx * s, y + r * s, s, pal[k]);
            }
        }
    }

    // ───────── 동물 (옆모습, 오른쪽을 봄) ─────────
    private static final String[] HORSE_A = {
            "..........HH",
            ".........HHHE",
            "BBBBBBBBBHH..",
            "BBBBBBBBBB...",
            "BBBBBBBBBB...",
            ".L..L..L..L..",
            "L....L....L.."};
    private static final String[] HORSE_B = {
            "..........HH",
            ".........HHHE",
            "BBBBBBBBBHH..",
            "BBBBBBBBBB...",
            "BBBBBBBBBB...",
            "..L..L..L..L.",
            "..L..L..L..L."};
    private static final String[] PIG_A = {
            "...........",
            "..BBBBBBBH.",
            ".BBBBBBBBHN",
            ".BBBBBBBBHH",
            "..L.L..L.L.",
            ".L...L..L.."};
    private static final String[] PIG_B = {
            "...........",
            "..BBBBBBBH.",
            ".BBBBBBBBHN",
            ".BBBBBBBBHH",
            "..L.L..L.L.",
            "..L.L..L.L."};
    private static final String[] CHICK_A = {
            "......RH.",
            ".....HHHN",
            ".BBBBBH..",
            "BBBBBBB..",
            ".BBBBB...",
            "..L..L...",
            ".L....L.."};
    private static final String[] CHICK_B = {
            "......RH.",
            ".....HHHN",
            ".BBBBBH..",
            "BBBBBBB..",
            ".BBBBB...",
            "..L..L...",
            "..L..L..."};

    /** kind: 0 말 · 1 당나귀 · 2 돼지 · 3 닭. frame 0/1 = 다리 바꾸기 */
    public static void animal(GuiGraphicsExtractor g, int kind, int color, int x, int y, int s, int frame) {
        int dark = UiKit.darker(color, 0.35F);
        if (kind == 2) {
            art(g, frame == 0 ? PIG_A : PIG_B, new int[]{color, UiKit.darker(color, 0.1F), 0xFFE0607E, dark}, "BHNL", x, y + s, s, false);
        } else if (kind == 3) {
            art(g, frame == 0 ? CHICK_A : CHICK_B, new int[]{color, color, 0xFFF2B233, 0xFFE5484D, 0xFFF2B233}, "BHNRL", x, y, s, false);
        } else {
            int mane = kind == 1 ? 0xFF4A4038 : UiKit.darker(color, 0.5F);
            art(g, frame == 0 ? HORSE_A : HORSE_B, new int[]{color, UiKit.lighter(color, 0.1F), 0xFF111111, mane}, "BHEL", x, y, s, false);
            px(g, x + 9 * s, y, s, mane);
            if (kind == 1) {
                px(g, x + 10 * s, y - s, s, color);
                px(g, x + 11 * s, y - s, s, color);
            }
        }
    }

    // ───────── 몹 얼굴 (8×8) ─────────
    private static final String[] FACE_ZOMBIE = {
            "GGGGGGGG", "GGGGGGGG", "GDGGGGDG", "GKKGGKKG", "GGGDDGGG", "GGDGGDGG", "GDDDDDDG", "GGGGGGGG"};
    private static final String[] FACE_SKELETON = {
            "WWWWWWWW", "WWWWWWWW", "WWWWWWWW", "WKKWWKKW", "WWWDDWWW", "WWWWWWWW", "WKKKKKKW", "WWWWWWWW"};
    private static final String[] FACE_SPIDER = {
            "KKKKKKKK", "KKKKKKKK", "KRRKKRRK", "KKKRRKKK", "KKKKKKKK", "KRKKKKRK", "KKKKKKKK", "KKKKKKKK"};

    /** kind: 0 좀비 · 1 스켈레톤 · 2 거미 · 3 허스크 · 4 스트레이 · 5 드라운드 */
    public static void face(GuiGraphicsExtractor g, int kind, int x, int y, int s, int flash) {
        if (kind >= 99) {
            beastFace(g, kind, x, y, s, flash);
            return;
        }
        String[] f = kind == 1 || kind == 4 ? FACE_SKELETON : kind == 2 ? FACE_SPIDER : FACE_ZOMBIE;
        int base = switch (kind) {
            case 0 -> 0xFF4E8A3A;
            case 1 -> 0xFFD8DDE2;
            case 2 -> 0xFF2B2420;
            case 3 -> 0xFFB59A6A;
            case 4 -> 0xFFA9C4C8;
            default -> 0xFF3E8C88;
        };
        if (flash > 0) base = UiKit.mix(base, 0xFFFF3A3A, Math.min(1F, flash / 6F));
        int[] pal = {base, base, UiKit.darker(base, 0.3F), 0xFF151515, 0xFFE5484D};
        art(g, f, pal, kind == 1 || kind == 4 ? "WGDKR" : "GWDKR", x, y, s, false);
        if (kind == 4) for (int i = 0; i < 8; i += 2) px(g, x + i * s, y, s, 0xFF5F7A86);
        if (kind == 5) {
            px(g, x + s, y + 3 * s, s, 0xFF5FE0D9);
            px(g, x + 6 * s, y + 3 * s, s, 0xFF5FE0D9);
        }
    }

    /** 몹 몸 전체 (얼굴 + 몸통 + 팔다리). swing 0~1 = 팔 휘두름 */
    // 0.11.0 전용 몹 10종 (투기장 화면용 단색 그림): 몸 색 · 눈 색
    private static final int[][] BEAST_COL = {
            {0xFFD23A44, 0xFF151515}, {0xFFF2F0EA, 0xFFC8243A}, {0xFFFBFAF6, 0xFF151515}, {0xFFB8212F, 0xFFE3B448}, {0xFF6A3D1C, 0xFFFF3B3B},
            {0xFF3A1A52, 0xFF3EF2FF}, {0xFF6B737C, 0xFF151515}, {0xFF6AA84F, 0xFFFFE14A}, {0xFFE9B949, 0xFFC8243A}, {0xFFCFD8EA, 0xFF1D2233}};

    private static void beastFace(GuiGraphicsExtractor g, int kind, int x, int y, int s, int flash) {
        int body = kind == 99 ? 0xFFE0B48A : BEAST_COL[Math.floorMod(kind - 100, BEAST_COL.length)][0];
        int eye = kind == 99 ? 0xFF2A1A10 : BEAST_COL[Math.floorMod(kind - 100, BEAST_COL.length)][1];
        if (flash > 0) body = UiKit.mix(body, 0xFFFF3A3A, Math.min(1F, flash / 6F));
        g.fill(x, y, x + 8 * s, y + 8 * s, body);
        g.fill(x, y + 7 * s, x + 8 * s, y + 8 * s, UiKit.darker(body, 0.25F));
        g.fill(x + s, y + 3 * s, x + 3 * s, y + 5 * s, eye);
        g.fill(x + 5 * s, y + 3 * s, x + 7 * s, y + 5 * s, eye);
        if (kind == 99) {
            g.fill(x, y, x + 8 * s, y + 2 * s, 0xFF3A2A1A);   // 머리카락
            g.fill(x + 3 * s, y + 6 * s, x + 5 * s, y + 7 * s, 0xFF8A4A3A);   // 겁먹은 입
        }
    }

    public static void mob(GuiGraphicsExtractor g, int kind, int x, int y, int s, boolean faceRight, float swing, int flash) {
        if (kind >= 100) {
            int body = BEAST_COL[Math.floorMod(kind - 100, BEAST_COL.length)][0];
            if (flash > 0) body = UiKit.mix(body, 0xFFFF3A3A, 0.6F);
            int bob = (int) (swing * 2 * s);
            g.fill(x - 2 * s, y + 8 * s - bob, x + 10 * s, y + 22 * s - bob, body);
            g.fill(x - 2 * s, y + 20 * s - bob, x + 10 * s, y + 22 * s - bob, UiKit.darker(body, 0.3F));
            g.fill(x, y + 22 * s, x + 3 * s, y + 26 * s, UiKit.darker(body, 0.45F));
            g.fill(x + 5 * s, y + 22 * s, x + 8 * s, y + 26 * s, UiKit.darker(body, 0.45F));
            beastFace(g, kind, x, y - bob, s, flash);
            return;
        }
        if (kind == 99) {
            int shirt = flash > 0 ? 0xFFB04A4A : 0xFF7A6A5A;
            beastFace(g, kind, x, y, s, flash);
            g.fill(x, y + 8 * s, x + 8 * s, y + 18 * s, shirt);
            g.fill(x + s, y + 18 * s, x + 4 * s - 1, y + 26 * s, 0xFF3A3A4A);
            g.fill(x + 4 * s + 1, y + 18 * s, x + 7 * s, y + 26 * s, 0xFF3A3A4A);
            int reach = (int) ((3 + swing * 5) * s);
            int ay = y + 10 * s;
            if (faceRight) g.fill(x + 8 * s, ay, x + 8 * s + reach, ay + 2 * s, 0xFFE0B48A);
            else g.fill(x - reach, ay, x, ay + 2 * s, 0xFFE0B48A);
            return;
        }
        if (kind == 2) {
            // 거미: 몸통 + 다리 8개
            int body = flash > 0 ? 0xFF8A2A2A : 0xFF2B2420;
            g.fill(x, y + 4 * s, x + 14 * s, y + 9 * s, body);
            face(g, 2, faceRight ? x + 10 * s : x - 4 * s, y + 3 * s, s, flash);
            for (int i = 0; i < 4; i++) {
                int lx = x + (1 + i * 3) * s;
                int up = (int) (swing * 2 * s) * (i % 2 == 0 ? 1 : -1);
                g.fill(lx, y + 9 * s + up, lx + s, y + 13 * s, 0xFF1A1512);
                g.fill(lx - s, y + 12 * s, lx + s, y + 13 * s, 0xFF1A1512);
            }
            return;
        }
        int shirt = switch (kind) {
            case 0 -> 0xFF2F8C8C;
            case 3 -> 0xFF8A6A3A;
            case 5 -> 0xFF2E6B6A;
            default -> 0xFFC9CED4;
        };
        int pants = switch (kind) {
            case 0 -> 0xFF3A3A8C;
            case 3 -> 0xFF5A4A2A;
            case 5 -> 0xFF3E8C88;
            default -> 0xFFB0B6BD;
        };
        int skin = kind == 1 || kind == 4 ? 0xFFD8DDE2 : kind == 3 ? 0xFFB59A6A : kind == 5 ? 0xFF3E8C88 : 0xFF4E8A3A;
        if (flash > 0) {
            shirt = UiKit.mix(shirt, 0xFFFF3A3A, 0.6F);
            pants = UiKit.mix(pants, 0xFFFF3A3A, 0.6F);
        }
        face(g, kind, x, y, s, flash);
        g.fill(x, y + 8 * s, x + 8 * s, y + 18 * s, shirt);
        g.fill(x + s, y + 18 * s, x + 4 * s - 1, y + 26 * s, pants);
        g.fill(x + 4 * s + 1, y + 18 * s, x + 7 * s, y + 26 * s, pants);
        // 앞으로 뻗은 팔 (좀비처럼), 휘두를 때 더 길게
        int reach = (int) ((6 + swing * 5) * s);
        int ay = y + 9 * s - (int) (swing * 3 * s);
        if (faceRight) g.fill(x + 8 * s, ay, x + 8 * s + reach, ay + 3 * s, skin);
        else g.fill(x - reach, ay, x, ay + 3 * s, skin);
    }

    // ───────── 엘리트라 탄 사람 ─────────
    public static void glider(GuiGraphicsExtractor g, int x, int y, int s, int frame, boolean falling) {
        int wing = 0xFF8E7CC3, wing2 = 0xFF6B5AA0;
        int flap = frame % 2 == 0 ? 0 : s;
        // 날개 (뒤로 벌어짐)
        g.fill(x - 6 * s, y - 3 * s + flap, x, y - s + flap, wing);
        g.fill(x - 8 * s, y - 5 * s + flap * 2, x - 4 * s, y - 3 * s + flap, wing2);
        g.fill(x - 6 * s, y + 2 * s - flap, x, y + 4 * s - flap, wing);
        // 몸 (수평으로 누운 사람)
        g.fill(x - 4 * s, y - s, x + 4 * s, y + 2 * s, 0xFF2F8CC8);
        g.fill(x - 7 * s, y - s, x - 4 * s, y + 2 * s, 0xFF3A3A8C);
        g.fill(x + 4 * s, y - 2 * s, x + 7 * s, y + 2 * s, 0xFFE0B48A);
        g.fill(x + 4 * s, y - 2 * s, x + 7 * s, y - s, 0xFF4A2E1A);
        if (!falling) {
            // 뒤로 나오는 폭죽 불꽃
            g.fill(x - 10 * s, y, x - 7 * s, y + s, 0xFFFFB020);
            g.fill(x - 13 * s, y, x - 10 * s, y + s, 0x88FF4FA3);
        }
    }

    // ───────── 캡슐 · 광석 ─────────
    public static void capsule(GuiGraphicsExtractor g, int x, int y, int d, int top, boolean open) {
        int h = d / 2;
        if (open) {
            UiKit.round(g, x - 2, y - 4, d, h, 2, top);
            UiKit.round(g, x, y + h + 3, d, h, 2, 0xFFF4EFE6);
        } else {
            UiKit.round(g, x, y, d, h, 2, top);
            UiKit.round(g, x, y + h, d, d - h, 2, 0xFFF4EFE6);
            g.fill(x + 2, y + 1, x + 4, y + 3, 0x88FFFFFF);
        }
    }

    public static void ore(GuiGraphicsExtractor g, int x, int y, int s, long t) {
        for (int yy = 0; yy < 8; yy++) {
            for (int xx = 0; xx < 8; xx++) {
                int c = (xx + yy * 3) % 5 == 0 ? 0xFF6A6A6A : 0xFF7E7E7E;
                px(g, x + xx * s, y + yy * s, s, c);
            }
        }
        int[][] spots = {{1, 2}, {5, 1}, {4, 5}, {1, 6}, {6, 6}};
        int[] cols = {0xFF5FE0D9, 0xFFE9B949, 0xFF2ECC71, 0xFFFF4FA3, 0xFFFFFFFF};
        for (int i = 0; i < spots.length; i++) {
            boolean on = ((t / 6 + i * 3) % 7) < 4;
            px(g, x + spots[i][0] * s, y + spots[i][1] * s, s, on ? cols[i] : UiKit.darker(cols[i], 0.45F));
        }
        px(g, x + 3 * s, y + 3 * s, s, ((t / 4) % 3 == 0) ? 0xFFFFFFFF : 0xFF9A9A9A);
    }
}
