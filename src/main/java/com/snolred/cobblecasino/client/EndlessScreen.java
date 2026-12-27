package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.EndlessMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 0.12.0 엔드리스 챌린지 화면.
 * 왼쪽: 끝없는 탑 (층이 오르면 부드럽게 위로 스크롤, 떨어지면 표시가 아래로 추락).
 * 가운데: 이번 층의 선택지 (문 · 카드 · 컵 · 상자 · 보스 금고). 고르면 고른 것이 떨리다가 전부 열리고
 * 안전하면 금화 · 반짝임, 함정이면 해골 · 화면 흔들림 · 붉은 번쩍임. 연출이 끝나야 다음 층 버튼이 나온다.
 * 오른쪽: 탑 랭킹 (최고 층 5위까지) · 내 기록.
 */
public class EndlessScreen extends CasinoScreen<EndlessMenu> {
    private static final int W = 360, H = 202;
    /** 가운데 무대 */
    private static final int SX = 76, SW = 200, ART_Y = 64, ART_H = 50;
    /** 왼쪽 탑 · 오른쪽 랭킹 */
    private static final int TX = 10, TW = 60, TY = 24, TH = 144, RX = 282, RW = 68;
    private static final int FLOOR_H = 14;
    /** 연출 시간 (ms): 떨림 → 열림 → 결과 보여 주기 */
    private static final long SHAKE = 280, OPEN = 520, HOLD = 650, REVEAL = SHAKE + OPEN + HOLD;

    private int seenSeq = -1;
    private long revealAt = -100_000;
    private int rK, rMask, rPick = -1, rTheme, rFloor;
    private boolean rOk;
    /** 연출 중에 보여 줄 판돈 (고르기 전 값) · 마지막으로 받은 판돈 */
    private long rPot, seenPot;
    private boolean wasRevealing;
    /** 탑 카메라 (몇 층을 가운데에 둘지) */
    private float cam = 1F;
    private long lastFrame = 0;

    public EndlessScreen(EndlessMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, W, H);
    }

    private long now() {
        return Util.getMillis();
    }

    private boolean revealing() {
        return now() - revealAt < REVEAL;
    }

    @Override
    protected void onState() {
        CompoundTag t = st();
        int seq = t.getIntOr("seq", 0);
        if (seq != seenSeq) {
            if (seenSeq >= 0 && t.getIntOr("last_pick", -1) >= 0) {
                revealAt = now();
                rK = t.getIntOr("last_k", 3);
                rMask = t.getIntOr("last_mask", 0);
                rPick = t.getIntOr("last_pick", -1);
                rTheme = t.getIntOr("last_theme", 0);
                rFloor = t.getIntOr("last_floor", 1);
                rOk = t.getBooleanOr("last_ok", false);
                rPot = seenPot;
                wasRevealing = true;
                rebuild();
            } else if (seenSeq < 0) {
                cam = Math.max(1, t.getIntOr("floor", 1));
            }
            seenSeq = seq;
        }
        seenPot = t.getLongOr("pot", 0L);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (wasRevealing && !revealing()) {
            wasRevealing = false;
            rebuild();
        }
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getBooleanOr("playing", false) + "|" + t.getIntOr("unit", 0) + "|" + t.getIntOr("floor", 0) + "|" + t.getIntOr("seq", 0)
                + "|" + (t.getLongOr("chips", 0L) / 100) + "|" + t.getLongOr("max", 0L);
    }

    /** k 개 선택지의 x 위치 · 폭 */
    private static int itemW(int k) {
        return Math.min(36, (SW - (k - 1) * 6) / Math.max(1, k));
    }

    private static int itemX(int k, int i) {
        int iw = itemW(k);
        int total = k * iw + (k - 1) * 6;
        return SX + (SW - total) / 2 + i * (iw + 6);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean playing = t.getBooleanOr("playing", false);
        if (revealing()) return;   // 연출 중에는 버튼 없음
        if (!playing) {
            int sel = t.getIntOr("unit", 0);
            long chips = t.getLongOr("chips", 0L), max = t.getLongOr("max", Long.MAX_VALUE);
            for (int i = 0; i < EndlessMenu.UNITS.length; i++) {
                int k = i;
                long u = EndlessMenu.UNITS[i];
                UiButton b = button(UiButton.chipLabel(u), SX + i * 38, 150, 35, 18, i == sel ? UiButton.GOLD : UiButton.DARK,
                        () -> send(EndlessMenu.A_UNIT, k, ""));
                b.active = u <= max;
            }
            UiButton go = button("도전!", SX + 154, 150, 46, 18, UiButton.RED, () -> send(EndlessMenu.A_START));
            long u = EndlessMenu.UNITS[Math.max(0, Math.min(EndlessMenu.UNITS.length - 1, sel))];
            go.active = chips >= u && u <= max;
            return;
        }
        int k = t.getIntOr("k", 3);
        int iw = itemW(k);
        for (int i = 0; i < k; i++) {
            int idx = i;
            button("고르기", itemX(k, i), ART_Y + ART_H + 4, iw, 14, t.getIntOr("theme", 0) == EndlessMenu.BOSS ? UiButton.RED : UiButton.TEAL,
                    () -> send(EndlessMenu.A_PICK, idx, ""));
        }
        UiButton cash = button("챙기기  " + fmt(t.getLongOr("pot", 0L)) + "칩", SX, 150, SW, 18, UiButton.GOLD, () -> send(EndlessMenu.A_CASH));
        cash.active = t.getIntOr("cleared", 0) > 0;
    }

    // ───────── 그림 ─────────
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        CompoundTag t = st();
        long now = now();
        long dt = lastFrame == 0 ? 16 : Math.min(100, now - lastFrame);
        lastFrame = now;
        long since = now - revealAt;
        boolean rev = since < REVEAL;
        // 함정이면 화면 흔들림
        int shake = 0;
        if (!rOk && since >= SHAKE + OPEN / 2 && since < SHAKE + OPEN + 380) shake = (int) (Math.sin(since * 0.12) * 3);
        int x = leftPos + shake, y = topPos;
        boolean boss = (rev ? rTheme : t.getIntOr("theme", 0)) == EndlessMenu.BOSS && (rev || t.getBooleanOr("playing", false));
        UiKit.device(g, x, y, w, h, boss ? 0xFF3A1020 : 0xFF2B1840, boss ? 0xFF14060A : 0xFF0F0A18);
        // 위 네온 줄
        for (int i = 0; i < (w - 16) / 6; i++) {
            boolean on = ((now / 140) + i) % 4 == 0;
            g.fill(x + 8 + i * 6, y + 19, x + 11 + i * 6, y + 20, on ? 0xFFFF4FA3 : 0x55FF4FA3);
        }
        tower(g, x + TX, y + TY, t, dt);
        // 무대
        UiKit.round(g, x + SX - 4, y + 22, SW + 8, 124, 3, 0xFF130C1E);
        UiKit.outline(g, x + SX - 4, y + 22, SW + 8, 124, boss ? 0xFFF0595E : 0xFFD9A22E);
        stage(g, x, y, t, mouseX, mouseY, since);
        // 랭킹 판
        UiKit.round(g, x + RX, y + TY, RW, TH, 3, 0xFF130C1E);
        UiKit.outline(g, x + RX, y + TY, RW, TH, 0xFF8A6A1E);
        // 함정: 붉은 번쩍임
        if (rev && !rOk && since >= SHAKE + OPEN / 2) {
            float f = 1F - Math.min(1F, (since - SHAKE - OPEN / 2) / 600F);
            if (f > 0) g.fill(leftPos, topPos, leftPos + w, topPos + h, UiKit.alpha(0xFFE5484D, (int) (f * 90)));
        }
    }

    /** 왼쪽 탑: 층 막대들 (깬 층 금색, 지금 층 분홍 깜빡임, 보스 층 빨강) + 내 표시 + 최고 기록 점선 */
    private void tower(GuiGraphicsExtractor g, int x, int y, CompoundTag t, long dt) {
        UiKit.round(g, x, y, TW, TH, 3, 0xFF0B0712);
        UiKit.outline(g, x, y, TW, TH, 0xFF8A6A1E);
        boolean playing = t.getBooleanOr("playing", false);
        boolean rev = revealing();
        int floor = Math.max(1, t.getIntOr("floor", 1));
        int result = t.getIntOr("result", 0);
        // 카메라가 갈 곳: 연출 중엔 고른 층, 끝나면 새 층 (떨어졌으면 그 층)
        float target = rev ? rFloor : playing ? floor : result == 2 ? Math.max(1, rFloor) : Math.max(1, floor - 1);
        float a = 1F - (float) Math.exp(-dt / 140.0);
        cam += (target - cam) * a;
        int baseY = y + TH - 40;   // 카메라 층이 놓이는 높이
        long now = now();
        g.enableScissor(x + 1, y + 1, x + TW - 1, y + TH - 1);
        int lo = (int) Math.floor(cam) - 4, hi = (int) Math.ceil(cam) + 9;
        for (int f = Math.max(1, lo); f <= hi; f++) {
            int fy = (int) (baseY - (f - cam) * FLOOR_H);
            int inset = 6 + Math.min(10, (f % 10 == 0) ? 0 : 3);
            boolean bossF = f % 10 == 0;
            boolean opened = rev && now - revealAt >= SHAKE + OPEN / 2;
            boolean done = rev ? f < rFloor || (opened && rOk && f == rFloor) : f < floor || (!playing && result == 1 && f <= floor - 1);
            boolean cur = rev ? f == rFloor && !opened : playing && f == floor;
            int c = done ? 0xFFE9B949 : bossF ? 0xFF7A1F2E : 0xFF3A2258;
            if (cur) c = (now / 300) % 2 == 0 ? 0xFFFF4FA3 : 0xFFC03A85;
            if (opened && f == rFloor) c = rOk ? 0xFFFFDE85 : 0xFFE5484D;
            UiKit.round(g, x + inset, fy, TW - inset * 2, FLOOR_H - 3, 1, c);
            g.fill(x + inset, fy + FLOOR_H - 4, x + TW - inset, fy + FLOOR_H - 3, 0x55000000);
            String n = bossF ? "B" + f : String.valueOf(f);
            UiKit.center(g, n, x + TW / 2, fy + 2, done || cur ? 0xFF2A1D03 : 0xFFC9B8E0);
        }
        // 1층 아래 바닥
        int groundY = (int) (baseY - (0 - cam) * FLOOR_H) + 2;
        if (groundY < y + TH) g.fill(x + 2, groundY, x + TW - 2, y + TH - 1, 0xFF2A1D10);
        // 최고 기록 점선
        int best = t.getIntOr("best", 0);
        if (best > 0) {
            int by = (int) (baseY - (best - cam) * FLOOR_H) - 1;
            for (int i = 2; i < TW - 2; i += 4) g.fill(x + i, by, x + i + 2, by + 1, 0xFF7CFF9E);
        }
        // 내 표시 (작은 사람): 함정이면 아래로 떨어진다
        float mf = rev ? rFloor : playing ? floor : Math.max(1, floor - 1);
        int my = (int) (baseY - (mf - cam) * FLOOR_H) - 6;
        long since = now - revealAt;
        if (rev && !rOk && since > SHAKE + OPEN / 2) my += (int) Math.min(TH, (since - SHAKE - OPEN / 2) * (since - SHAKE - OPEN / 2) / 2500);
        int mx = x + TW - 12;
        if (playing || rev || result != 0) {
            UiKit.round(g, mx, my, 5, 5, 2, 0xFFFFE9A8);   // 머리
            g.fill(mx + 1, my + 5, mx + 4, my + 10, 0xFF4C8DF6);   // 몸
        }
        g.disableScissor();
    }

    /** 가운데 무대: 선택지 그림 + 연출 */
    private void stage(GuiGraphicsExtractor g, int x, int y, CompoundTag t, int mouseX, int mouseY, long since) {
        boolean rev = since < REVEAL;
        boolean playing = t.getBooleanOr("playing", false);
        int k, theme;
        if (rev) {
            k = rK;
            theme = rTheme;
        } else if (playing) {
            k = t.getIntOr("k", 3);
            theme = t.getIntOr("theme", 0);
        } else {
            // 기다리는 동안: 탑 입구 그림 (문 세 개가 천천히 빛난다)
            k = 3;
            theme = 0;
        }
        int iw = itemW(k);
        long now = now();
        for (int i = 0; i < k; i++) {
            int ix = x + itemX(k, i), iy = y + ART_Y;
            float p = 0F;            // 0 닫힘 → 1 열림
            boolean chosen = rev && i == rPick;
            boolean safe = rev && (rMask & (1 << i)) != 0;
            int dx = 0, dy = 0;
            if (rev) {
                if (since < SHAKE) {
                    if (chosen) dx = (int) (Math.sin(since * 0.25) * 2);
                } else {
                    // 고른 것이 먼저 열리고, 나머지는 조금 늦게
                    long st = since - SHAKE - (chosen ? 0 : 160);
                    p = Math.max(0F, Math.min(1F, st / (float) (OPEN - 160)));
                    p = 1F - (1F - p) * (1F - p);   // 끝에서 느려지게
                }
            } else if (playing) {
                boolean hover = mouseX >= ix && mouseX < ix + iw && mouseY >= iy && mouseY < iy + ART_H + 18;
                dy = hover ? -2 : (int) Math.round(Math.sin((now + i * 260) / 360.0) * 0.8);
            } else {
                dy = (int) Math.round(Math.sin((now + i * 260) / 500.0));
            }
            ix += dx;
            iy += dy;
            if (chosen && since >= SHAKE) {
                UiKit.round(g, ix - 3, iy - 3, iw + 6, ART_H + 6, 3, rOk ? 0x88FFDE85 : 0x88E5484D);
            }
            item(g, theme, ix, iy, iw, ART_H, p, safe, rev, chosen, now + i * 97);
        }
        // 반짝임 (통과)
        if (rev && rOk && since >= SHAKE + 100) {
            long s = since - SHAKE - 100;
            int cx = x + itemX(rK, Math.max(0, rPick)) + itemW(rK) / 2, cy = y + ART_Y + ART_H / 2;
            for (int j = 0; j < 14; j++) {
                double ang = j * Math.PI * 2 / 14 + j * 0.3;
                double r = s * (0.05 + (j % 3) * 0.02);
                int px = cx + (int) (Math.cos(ang) * r), py = cy + (int) (Math.sin(ang) * r) + (int) (s * s / 40000);
                int alpha = (int) Math.max(0, 255 - s * 0.3);
                if (alpha > 0) g.fill(px, py, px + 2, py + 2, UiKit.alpha(j % 2 == 0 ? 0xFFFFDE85 : 0xFFFF4FA3, alpha));
            }
        }
    }

    /** 선택지 하나 (안쪽 내용 → 덮개 순서로 그린다) */
    private void item(GuiGraphicsExtractor g, int theme, int x, int y, int iw, int ih, float p, boolean safe, boolean rev, boolean chosen, long seed) {
        switch (theme) {
            case 1 -> { // 카드: 뒤집기 (가로 폭이 줄었다가 늘며 앞면)
                float sx = (float) Math.abs(Math.cos(Math.PI * p));
                int cw = Math.max(2, (int) (iw * sx));
                int cx = x + (iw - cw) / 2;
                if (p < 0.5F) {
                    UiKit.card(g, cx, y, cw, ih, 0xFF5A3D8C, 0xFFE9B949);
                    for (int j = 0; j < 5 && cw > 8; j++) UiKit.round(g, cx + 3, y + 5 + j * 9, cw - 6, 4, 1, 0xFF7A5AB0);
                } else {
                    UiKit.card(g, cx, y, cw, ih, 0xFFFBFAF6, safe ? 0xFFE9B949 : 0xFFE5484D);
                    if (cw > 14) content(g, x + iw / 2, y + ih / 2, safe, 1F);
                }
            }
            case 2 -> { // 컵: 들어 올리면 아래가 보인다
                g.fill(x - 1, y + ih - 3, x + iw + 1, y + ih, 0xFF1B4D35);
                if (p > 0.05F) content(g, x + iw / 2, y + ih - 12, safe, Math.min(1F, p * 1.5F));
                int lift = (int) (p * 34);
                cup(g, x + 2, y + 10 - lift, iw - 4, ih - 13);
            }
            case 3 -> { // 상자: 뚜껑이 열리고 안의 것이 튀어 오른다
                int bodyY = y + ih / 2;
                if (p > 0.05F) content(g, x + iw / 2, bodyY - (int) (p * 10), safe, p);
                UiKit.round(g, x + 1, bodyY, iw - 2, ih / 2, 2, 0xFF7A4A1E);
                g.fill(x + 1, bodyY + 6, x + iw - 1, bodyY + 8, 0xFFD9A22E);
                g.fill(x + iw / 2 - 2, bodyY + 3, x + iw / 2 + 2, bodyY + 10, 0xFFFFDE85);
                int lidH = Math.max(2, (int) (14 * (1F - p * 0.85F)));
                int lidY = bodyY - lidH - (int) (p * 8);
                UiKit.round(g, x + 1, lidY, iw - 2, lidH, 2, 0xFF94592A);
                g.fill(x + 1, lidY + lidH - 2, x + iw - 1, lidY + lidH, 0xFFD9A22E);
            }
            case EndlessMenu.BOSS -> { // 보스 금고: 다이얼이 돌다가 문이 옆으로 밀린다
                UiKit.round(g, x, y, iw, ih, 3, 0xFF2A2E35);
                if (p > 0.3F) content(g, x + iw / 2, y + ih / 2, safe, (p - 0.3F) / 0.7F);
                int dw = (int) (iw * (1F - Math.max(0F, (p - 0.3F) / 0.7F)));
                if (dw > 1) {
                    UiKit.round(g, x, y, dw, ih, 3, 0xFF8A93A0);
                    UiKit.outline(g, x, y, dw, ih, 0xFF4A515C);
                    if (dw > iw / 2) {
                        int d = Math.min(iw - 8, 22);
                        int cx = x + iw / 2 - d / 2, cy = y + ih / 2 - d / 2;
                        UiKit.circle(g, cx, cy, d, 0xFF4A515C);
                        UiKit.circle(g, cx + 2, cy + 2, d - 4, 0xFFC9CED6);
                        double ang = (rev ? p * 12 : 0) + seed % 7;
                        int hx = x + iw / 2 + (int) (Math.cos(ang) * (d / 2 - 3)), hy = y + ih / 2 + (int) (Math.sin(ang) * (d / 2 - 3));
                        g.fill(hx - 1, hy - 1, hx + 2, hy + 2, 0xFFE5484D);
                    }
                }
            }
            default -> { // 문: 문짝이 왼쪽으로 접히며 열린다
                UiKit.round(g, x - 2, y - 2, iw + 4, ih + 4, 2, 0xFF3A2410);
                g.fill(x, y, x + iw, y + ih, 0xFF07050B);
                if (p > 0.15F) content(g, x + iw / 2, y + ih / 2, safe, Math.min(1F, (p - 0.15F) / 0.6F));
                int dw = (int) (iw * (1F - p * 0.85F));
                if (dw > 1) {
                    g.fill(x, y, x + dw, y + ih, 0xFF8A2A2A);
                    UiKit.outline(g, x + 2, y + 3, Math.max(1, dw - 4), ih / 2 - 4, 0xFF5E1A1A);
                    UiKit.outline(g, x + 2, y + ih / 2 + 1, Math.max(1, dw - 4), ih / 2 - 4, 0xFF5E1A1A);
                    if (dw > 8) g.fill(x + dw - 5, y + ih / 2 - 1, x + dw - 3, y + ih / 2 + 2, 0xFFFFDE85);
                }
            }
        }
    }

    private static void cup(GuiGraphicsExtractor g, int x, int y, int cw, int ch) {
        for (int j = 0; j < ch; j++) {
            int in = (ch - j) * 3 / Math.max(1, ch) + 0;
            int c = j < 4 ? 0xFFE9B949 : 0xFFC8243A;
            g.fill(x + in, y + j, x + cw - in, y + j + 1, c);
        }
        g.fill(x + 1, y + ch - 3, x + cw - 1, y + ch, 0xFFE9B949);
    }

    /** 안의 내용: 안전 = 금화 + 위 화살표, 함정 = 해골 */
    private static void content(GuiGraphicsExtractor g, int cx, int cy, boolean safe, float a) {
        int al = (int) (Math.max(0F, Math.min(1F, a)) * 255);
        if (al <= 8) return;
        if (safe) {
            UiKit.circle(g, cx - 7, cy - 7, 14, UiKit.alpha(0xFFE9B949, al));
            UiKit.circle(g, cx - 5, cy - 5, 10, UiKit.alpha(0xFFC99A2E, al));
            int c = UiKit.alpha(0xFFFFF1A8, al);
            g.fill(cx - 1, cy - 3, cx + 1, cy + 4, c);
            g.fill(cx - 3, cy - 1, cx + 3, cy, c);
            g.fill(cx - 2, cy - 2, cx + 2, cy - 1, c);
        } else {
            int w = UiKit.alpha(0xFFF2EEE6, al), b = UiKit.alpha(0xFF101014, al);
            UiKit.round(g, cx - 6, cy - 7, 12, 10, 3, w);
            g.fill(cx - 4, cy + 3, cx + 4, cy + 7, w);
            g.fill(cx - 4, cy - 4, cx - 1, cy - 1, b);
            g.fill(cx + 1, cy - 4, cx + 4, cy - 1, b);
            g.fill(cx - 1, cy + 4, cx, cy + 7, b);
            g.fill(cx + 1, cy + 4, cx + 2, cy + 7, b);
        }
    }

    // ───────── 글자 ─────────
    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        long since = now() - revealAt;
        boolean rev = since < REVEAL;
        boolean playing = t.getBooleanOr("playing", false);
        UiKit.bold(g, "엔드리스 챌린지", 10, 7, 0xFFF2F4F6);
        UiKit.text(g, "· 끝없는 탑", 92, 7, 0xFFB7BEC6);
        UiKit.right(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), w - 10, 7, 0xFFB08A7A);
        int fl = rev ? rFloor : t.getIntOr("floor", 1);
        if (playing || rev) {
            String fs = fl + "층";
            boolean boss = fl % 10 == 0;
            UiKit.big(g, fs, SX + 2, 28, 2, boss ? 0xFFFF7A7A : 0xFFFFE9A8);
            int ox = SX + 6 + UiKit.bigWidth(fs, 2);
            long potShown = rev && (since < SHAKE + OPEN / 2 || !rOk) ? rPot : t.getLongOr("pot", 0L);
            UiKit.text(g, "판돈 " + fmt(potShown) + "칩", ox, 28, 0xFFFFC34D);
            if (!rev) {
                UiKit.text(g, "깨면 " + fmt(t.getLongOr("next", 0L)) + " (×" + String.format("%.2f", t.getDoubleOr("mult", 1)) + ")", ox, 39, 0xFF7CFF9E);
                int k = t.getIntOr("k", 3), safe = t.getIntOr("safe", 1);
                String what = EndlessMenu.THEME[Math.max(0, Math.min(4, t.getIntOr("theme", 0)))];
                String line = (boss ? "보스! " : "") + what + " " + k + "개 중 " + (safe == 1 ? "하나만" : safe + "개") + " 안전";
                UiKit.center(g, line, SX + SW / 2, 51, boss ? 0xFFFF9AA2 : 0xFFE6EDF3);
            } else {
                UiKit.text(g, since < SHAKE ? "두근두근…" : rOk ? "통과!" : "함정!", ox, 39, since < SHAKE ? 0xFFC9C0B3 : rOk ? 0xFF7CFF9E : 0xFFFF7A7A);
            }
        } else {
            int result = t.getIntOr("result", 0);
            UiKit.center(g, result == 1 ? "무사히 내려왔어요!" : result == 2 ? "탑에서 떨어졌어요…" : "한 판 걸고 끝없는 탑을 올라요", SX + SW / 2, 28,
                    result == 2 ? 0xFFFF7A7A : 0xFFFFE9A8);
            UiKit.center(g, "층마다 안전한 것 하나 고르기 · 언제든 챙기기", SX + SW / 2, 40, 0xFFC9D1D9);
            UiKit.center(g, "오를수록 어려워지고 배당이 커져요 · 10층마다 보스", SX + SW / 2, 51, 0xFF9AA2AD);
            UiKit.center(g, "건 칩 " + fmt(t.getLongOr("bet", 0L)) + " · 한 판 최대 " + fmt(t.getLongOr("max", 0L)), SX + SW / 2, 136, 0xFFB7BEC6);
        }
        // 큰 결과 글자
        if (rev && since >= SHAKE + OPEN / 2) {
            String big = rOk ? (rFloor % 10 == 0 ? "보스 돌파!" : "통과!") : "함정!";
            long s = since - SHAKE - OPEN / 2;
            int sc = s < 120 ? 3 : 2;
            int bw = UiKit.bigWidth(big, sc);
            UiKit.big(g, big, SX + SW / 2 - bw / 2, ART_Y + ART_H / 2 - 4 * sc - (int) Math.min(8, s / 60), sc, rOk ? 0xFFFFDE85 : 0xFFFF5A5A);
        }
        // 오른쪽 랭킹
        UiKit.center(g, "탑 랭킹", RX + RW / 2, TY + 4, 0xFFFFD75E);
        ListTag rows = t.getListOrEmpty("board");
        if (rows.isEmpty()) UiKit.center(g, "기록 없음", RX + RW / 2, TY + 22, 0xFF9AA2AD);
        for (int i = 0; i < rows.size(); i++) {
            if (!(rows.get(i) instanceof CompoundTag c)) continue;
            int yy = TY + 18 + i * 12;
            boolean me = c.getBooleanOr("me", false);
            if (me) g.fill(RX + 2, yy - 1, RX + RW - 2, yy + 9, 0x44E9B949);
            String n = c.getStringOr("n", "?");
            if (font.width(n) > 36) n = font.plainSubstrByWidth(n, 33) + "…";
            UiKit.text(g, (i + 1) + " " + n, RX + 3, yy, i == 0 ? 0xFFFFD75E : 0xFFF4EFE6);
            UiKit.right(g, c.getLongOr("v", 0L) + "층", RX + RW - 3, yy, 0xFFC9B8E0);
        }
        int my = t.getIntOr("my_rank", -1);
        UiKit.text(g, my > 0 ? "내 순위 " + my + "위" : "내 순위 -", RX + 3, TY + 86, 0xFFFFC34D);
        UiKit.text(g, "최고 " + t.getIntOr("best", 0) + "층", RX + 3, TY + 98, 0xFF7CFF9E);
        UiKit.text(g, "최고 챙김", RX + 3, TY + 112, 0xFF9AA2AD);
        UiKit.text(g, fmt(t.getLongOr("best_cash", 0L)), RX + 3, TY + 122, 0xFFFFC34D);
        // 탑 아래 글
        UiKit.center(g, playing ? "깬 층 " + t.getIntOr("cleared", 0) : "최고 " + t.getIntOr("best", 0) + "층", TX + TW / 2, TY + TH + 4, 0xFFC9C0B3);
        if (!rev || since >= SHAKE + OPEN / 2) message(g, 10, 180, w - 20);   // 결과 글은 열린 뒤에
    }
}
