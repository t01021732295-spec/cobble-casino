package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.RouletteGame;
import com.snolred.cobblecasino.menu.RouletteMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 룰렛 테이블 화면 (디자인 시안: 왼쪽 휠 · 결과, 오른쪽 초록 펠트 배팅판 0~36 + 바깥 칸 6개, 아래 칩 단위).
 * 칸을 누르면 고른 단위만큼 칩이 올라가고, SPIN 하면 휠이 약 3.4초 돌다가 서버가 정한 칸에서 멈춘다.
 */
public class RouletteScreen extends CasinoScreen<RouletteMenu> {
    private static final int CX = 66, CY = 82, R = 50;
    private static final int BX = 128, BY = 30, CELL = 15;
    private static final long SPIN_MS = 3400;
    private static final UiButton.Style RED_CELL = new UiButton.Style(0xFFC8243A, 0xFFC8243A, 0xFF5C0F1C, 0xFFFFFFFF, false, UiButton.Shape.FLAT);
    private static final UiButton.Style BLACK_CELL = new UiButton.Style(0xFF1B1B1F, 0xFF1B1B1F, 0xFF4A4A52, 0xFFFFFFFF, false, UiButton.Shape.FLAT);
    private static final UiButton.Style ZERO_CELL = new UiButton.Style(0xFF1F8A4C, 0xFF1F8A4C, 0xFF0F5A32, 0xFFFFFFFF, false, UiButton.Shape.FLAT);
    private static final UiButton.Style FELT_CELL = new UiButton.Style(0xFF14653A, 0xFF14653A, 0xFFE9B949, 0xFFF4EFE6, false, UiButton.Shape.FLAT);

    private static final long ALL = com.snolred.cobblecasino.game.Wager.ALL_IN;
    private long unit = 10;
    private boolean big;
    private int seenSpin = -1;
    private long animStart = -1;
    private float fromBase, toBase;
    private boolean landed = true;
    private final List<UiButton> lockable = new ArrayList<>();

    public RouletteScreen(RouletteMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 330, 214);
    }

    private boolean spinning() {
        return animStart >= 0 && Util.getMillis() - animStart < SPIN_MS;
    }

    private long betOn(String key) {
        return st().getCompoundOrEmpty("bets").getLongOr(key, 0L);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return unit + "|" + big + "|" + t.getCompoundOrEmpty("bets") + "|" + t.getBooleanOr("has_last", false) + "|" + t.getLongOr("max", 500L)
                + "|" + t.getBooleanOr("ready", false);
    }

    private void cell(String key, String label, int x, int y, int cw, int ch, UiButton.Style style) {
        UiButton b = button(label, x, y, cw, ch, style, () -> {
            if (!spinning()) send(RouletteMenu.A_BET, unit, key);
        });
        long on = betOn(key);
        String pay = key.startsWith("n") ? "맞으면 36배 (35:1)" : "맞으면 2배 (1:1), 0이 나오면 하우스";
        b.setTooltip(Tooltip.create(Component.literal(RouletteGame.label(key) + (on > 0 ? " · 건 칩 " + fmt(on) : "") + "\n" + pay)));
        lockable.add(b);
    }

    @Override
    protected void build() {
        lockable.clear();
        CompoundTag t = st();
        cell("n0", "0", BX, BY, 14, CELL * 3 - 1, ZERO_CELL);
        for (int c = 0; c < 12; c++) {
            for (int r = 0; r < 3; r++) {
                int n = c * 3 + (3 - r);
                cell("n" + n, String.valueOf(n), BX + 16 + c * CELL, BY + r * CELL, 14, 14, RouletteGame.isRed(n) ? RED_CELL : BLACK_CELL);
            }
        }
        for (int i = 0; i < RouletteGame.OUTSIDE.length; i++) {
            String k = RouletteGame.OUTSIDE[i];
            UiButton.Style s = k.equals("red") ? RED_CELL : k.equals("black") ? BLACK_CELL : FELT_CELL;
            cell(k, RouletteGame.OUTSIDE_NAME[i], BX + i * 33, BY + 48, 32, 16, s);
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949};
        long max = t.getLongOr("max", 500L);
        boolean vvip = t.getBooleanOr("vvip", false);
        long[] units = vvip || big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : RouletteGame.UNITS;
        if (big && !vvip) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        if (unit != ALL && java.util.Arrays.stream(units).noneMatch(x -> x == unit)) unit = units[0];
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), BX + 20 + i * 28, BY + 72, 26, 18, UiButton.chip(colors[i], text[i]), () -> {
                unit = u;
                rebuild();
            });
            chip.setSelected(u == unit);
            chip.active = u <= max;
        }
        if (!vvip) {
            UiButton tg = button(big ? "기본" : "큰칩", BX + 134, BY + 72, 28, 18, UiButton.bigToggle(), () -> {
                big = !big;
                rebuild();
            });
            tg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        }
        UiButton allChip = button("올인", BX + 166, BY + 72, 30, 18, UiButton.allIn(), () -> {
            unit = ALL;
            rebuild();
        });
        allChip.setSelected(unit == ALL);
        allChip.setTooltip(Tooltip.create(Component.literal("고른 뒤 칸을 누르면 가진 칩을 몽땅 그 칸에 (한 판 최대까지)")));
        UiButton clear = button("칩 거두기", 10, 184, 56, 20, UiButton.DARK, () -> send(RouletteMenu.A_CLEAR));
        clear.active = t.getLongOr("total", 0L) > 0;
        lockable.add(clear);
        UiButton again = button("다시 걸기", 70, 184, 56, 20, UiButton.DARK, () -> send(RouletteMenu.A_REBET));
        again.active = t.getBooleanOr("has_last", false);
        lockable.add(again);
        boolean ready = t.getBooleanOr("ready", false);
        UiButton spin = button(ready ? "준비됨" : "SPIN", 250, 184, 70, 22, ready ? UiButton.DARK : UiButton.RED, () -> {
            if (!spinning()) send(RouletteMenu.A_SPIN);
        });
        spin.active = !ready;
        lockable.add(spin);
    }

    @Override
    protected void onState() {
        int spin = st().getIntOr("spin", 0);
        if (seenSpin < 0) {
            seenSpin = spin;
            int res = st().getIntOr("result", -1);
            if (res >= 0) fromBase = toBase = -indexOf(res) * seg();
            return;
        }
        if (spin != seenSpin) {
            seenSpin = spin;
            int res = st().getIntOr("result", 0);
            fromBase = base();
            float target = -indexOf(res) * seg();
            float k = (float) Math.floor((fromBase - target) / 360F) + 3;
            toBase = target + k * 360F;
            animStart = Util.getMillis();
            landed = false;
            ClientFx.sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6F);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean busy = spinning();
        for (UiButton b : lockable) {
            String m = b.getMessage().getString();
            if (m.equals("SPIN")) b.active = !busy;
        }
        if (animStart >= 0 && busy && (Util.getMillis() / 120) % 2 == 0 && ease() < 0.85F) {
            ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8F);
        }
        if (!landed && !busy && animStart >= 0) {
            landed = true;
            CompoundTag t = st();
            long pay = t.getLongOr("payout", 0L), stake = t.getLongOr("stake", 0L);
            if (pay > stake) ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.5F);
            else if (pay > 0) ClientFx.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
            else ClientFx.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
        }
    }

    private static float seg() {
        return 360F / RouletteGame.WHEEL.length;
    }

    private static int indexOf(int n) {
        for (int i = 0; i < RouletteGame.WHEEL.length; i++) if (RouletteGame.WHEEL[i] == n) return i;
        return 0;
    }

    private float ease() {
        if (animStart < 0) return 1F;
        float p = Math.min(1F, (Util.getMillis() - animStart) / (float) SPIN_MS);
        return 1F - (1F - p) * (1F - p) * (1F - p);
    }

    private float base() {
        return fromBase + (toBase - fromBase) * ease();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, st().getBooleanOr("giant", false) ? "★ 카지노 중앙 큰 룰렛 ★" : st().getBooleanOr("vvip", false) ? "♛ VVIP 하이리밋 룰렛 ♛" : "♦ 룰렛 · EUROPEAN ROULETTE ♦");
        // 휠: 나무 테 · 칸 37개 · 금색 가운데
        int cx = x + CX, cy = y + CY;
        UiKit.circle(g, cx - R - 8, cy - R - 8, (R + 8) * 2, 0xFF3A2410);
        UiKit.circle(g, cx - R - 6, cy - R - 6, (R + 6) * 2, 0xFF6B3F1D);
        UiKit.circle(g, cx - R + 5, cy - R + 5, (R - 5) * 2, 0xFF2A1A0E);
        float b = base();
        float sg = seg();
        for (int i = 0; i < RouletteGame.WHEEL.length; i++) {
            int n = RouletteGame.WHEEL[i];
            double a = Math.toRadians(-90 + b + i * sg);
            int px = cx + (int) Math.round(Math.cos(a) * R) - 4, py = cy + (int) Math.round(Math.sin(a) * R) - 4;
            int c = n == 0 ? 0xFF1F8A4C : RouletteGame.isRed(n) ? 0xFFC8243A : 0xFF1B1B1F;
            UiKit.round(g, px, py, 9, 9, 1, 0xFFE9B949);
            UiKit.round(g, px + 1, py + 1, 7, 7, 1, c);
        }
        UiKit.circle(g, cx - 22, cy - 22, 44, 0xFF8A6A1E);
        UiKit.circle(g, cx - 20, cy - 20, 40, 0xFFE9B949);
        UiKit.circle(g, cx - 8, cy - 8, 16, 0xFFFFF1A8);
        // 화살표 (위)
        g.fill(cx - 3, cy - R - 13, cx + 4, cy - R - 10, 0xFFFFF1A8);
        g.fill(cx - 2, cy - R - 10, cx + 3, cy - R - 8, 0xFFFFF1A8);
        g.fill(cx - 1, cy - R - 8, cx + 2, cy - R - 6, 0xFFFFF1A8);
        // 공: 반대로 돌다가 위에서 멈춤
        float e = ease();
        double ba = Math.toRadians(-90 - (1F - e) * 900);
        double br = R - 10 + (1F - e) * 10;
        // 공이 느려지면서 칸 벽에 부딪혀 통통 튄다
        if (e > 0.55F && e < 0.97F) {
            double k = (e - 0.55) / 0.42;
            br += Math.abs(Math.sin(k * Math.PI * 7)) * 6 * (1 - k);
            ba += Math.sin(k * Math.PI * 7) * 0.08 * (1 - k);
        }
        UiKit.circle(g, cx + (int) Math.round(Math.cos(ba) * br) - 2, cy + (int) Math.round(Math.sin(ba) * br) - 2, 6, 0x55000000);
        UiKit.circle(g, cx + (int) Math.round(Math.cos(ba) * br) - 3, cy + (int) Math.round(Math.sin(ba) * br) - 3, 6, 0xFFFFFFFF);
        // 배팅판 펠트
        UiKit.round(g, x + BX - 5, y + BY - 5, 206, 98, 3, 0xFF0B0A0D);
        UiKit.round(g, x + BX - 4, y + BY - 4, 204, 96, 3, 0xFF0F5A32);
        UiKit.outline(g, x + BX - 3, y + BY - 3, 202, 94, 0xFF8A6A1E);
        // 결과판
        UiKit.screen(g, x + 22, y + 150, 88, 26, 0xFF0B0B0B, 0xFF151515);
        // 정보판
        UiKit.round(g, x + BX - 4, y + 128, 204, 50, 3, 0xFF0B0A0D);
        UiKit.round(g, x + BX - 3, y + 129, 202, 48, 3, FELT2);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        boolean busy = spinning();
        int res = t.getIntOr("result", -1);
        boolean show = !busy && res >= 0;
        // 칸 위 칩 표시
        CompoundTag bets = t.getCompoundOrEmpty("bets");
        for (String k : bets.keySet()) {
            long v = bets.getLongOr(k, 0L);
            if (v <= 0) continue;
            int[] r = rect(k);
            int c = v >= 500 ? 0xFF6B2FA3 : v >= 100 ? 0xFF22262A : v >= 50 ? 0xFF2E8B45 : v >= 25 ? 0xFF2E8B45 : 0xFFE9B949;
            UiKit.circle(g, r[0] + r[2] - 8, r[1] + r[3] - 8, 8, 0xFFFFFFFF);
            UiKit.circle(g, r[0] + r[2] - 7, r[1] + r[3] - 7, 6, c);
        }
        // 남들이 올린 칩 (왼쪽 위 작은 점)
        CompoundTag others = t.getCompoundOrEmpty("others");
        for (String k : others.keySet()) {
            if (others.getLongOr(k, 0L) <= 0) continue;
            int[] r = rect(k);
            UiKit.circle(g, r[0] + 1, r[1] + 1, 6, 0xFFFFFFFF);
            UiKit.circle(g, r[0] + 2, r[1] + 2, 4, 0xFF5FE0D9);
        }
        // 당첨 칸 테두리
        if (show) {
            int[] r = rect("n" + res);
            int c = (Util.getMillis() / 200) % 2 == 0 ? 0xFFFFE9A8 : 0xFFFFCF4A;
            UiKit.outline(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, c);
            for (String k : RouletteGame.OUTSIDE) {
                if (RouletteGame.mult(k, res) > 0) {
                    int[] o = rect(k);
                    UiKit.outline(g, o[0] - 1, o[1] - 1, o[2] + 2, o[3] + 2, c);
                }
            }
        }
        // 결과
        UiKit.text(g, "결과", 26, 153, 0xFF9A8F84);
        if (show) {
            int col = res == 0 ? 0xFF3EE07A : RouletteGame.isRed(res) ? 0xFFFF5A6E : 0xFFFFFFFF;
            String num = String.valueOf(res);
            UiKit.big(g, num, 104 - UiKit.bigWidth(num, 2), 157, 2, col);
            UiKit.text(g, res == 0 ? "초록" : RouletteGame.isRed(res) ? "빨강" : "검정", 26, 165, col);
        } else {
            UiKit.right(g, busy ? "…" : "-", 104, 160, 0xFFE6DDD0);
        }
        // 정보
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L), total = t.getLongOr("total", 0L);
        UiKit.text(g, "칩", BX + 4, BY + 77, 0xFFC9C0B3);
        UiKit.text(g, "가진 칩 " + fmt(clean + dirty) + " (더러운 " + fmt(dirty) + ")", BX + 2, 132, 0xFFFFC34D);
        UiKit.text(g, "건 칩 " + fmt(total), BX + 2, 142, total > 0 ? 0xFF7FE8F0 : 0xFFC9C0B3);
        int secs0 = t.getIntOr("secs", -1);
        if (secs0 < 0 || busy) UiKit.right(g, "한 판 최대 " + fmt(t.getLongOr("max", 500L)), BX + 196, 142, 0xFF9A8F84);
        if (busy) UiKit.text(g, "공이 굴러가는 중…", BX + 2, 156, 0xFFFFE9A8);
        else message(g, BX + 2, 154, 194);
        int secs = t.getIntOr("secs", -1);
        if (secs >= 0 && !busy) UiKit.right(g, "⏱ " + secs + "초 뒤 돌려요", BX + 196, 142, 0xFFFF7FBF);
        String house = t.getStringOr("house", "");
        if (!house.isEmpty()) UiKit.right(g, house + " 님 하우스", w - 10, 20, 0xFFFFE9A8);
        var people = t.getListOrEmpty("people");
        if (!people.isEmpty()) {
            StringBuilder sb = new StringBuilder("같이 거는 사람:");
            for (int i = 0; i < people.size(); i++) {
                if (!(people.get(i) instanceof CompoundTag pt)) continue;
                sb.append(' ').append(pt.getStringOr("name", "?")).append(' ').append(fmt(pt.getLongOr("total", 0L)))
                        .append(pt.getBooleanOr("ready", false) ? "✓" : "");
            }
            String line = sb.toString();
            if (font.width(line) > 196) line = font.plainSubstrByWidth(line, 190) + "…";
            UiKit.text(g, line, BX + 2, 168, 0xFF9EE7F0);
        }
    }

    /** 칸의 [x, y, w, h] (화면 안 좌표) */
    private static int[] rect(String key) {
        if (key.startsWith("n")) {
            int n = Integer.parseInt(key.substring(1));
            if (n == 0) return new int[]{BX, BY, 14, CELL * 3 - 1};
            int c = (n - 1) / 3, r = 2 - (n - 1) % 3;
            return new int[]{BX + 16 + c * CELL, BY + r * CELL, 14, 14};
        }
        for (int i = 0; i < RouletteGame.OUTSIDE.length; i++) {
            if (RouletteGame.OUTSIDE[i].equals(key)) return new int[]{BX + i * 33, BY + 48, 32, 16};
        }
        return new int[]{0, 0, 0, 0};
    }
}
