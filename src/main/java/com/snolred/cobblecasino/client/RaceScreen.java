package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Race;
import com.snolred.cobblecasino.menu.RaceMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 동물 레이스 화면: 위는 트랙(레인 5개, 동물이 다리를 번갈아 내디디며 달림), 아래는 출전표(최근 순위 · 배당 · 건 칩).
 * 출발 전 3·2·1 카운트, 결승선을 넘으면 순위 깃발.
 */
public class RaceScreen extends CasinoScreen<RaceMenu> {
    private static final int TX = 10, TY = 24, TW = 280, LANE_H = 15;
    private static final int CY = 108;
    private static final long ALL = com.snolred.cobblecasino.game.Wager.ALL_IN;
    private boolean big;
    private long unit = 10;
    private long recvMs = Util.getMillis();
    private int seenPhase = -1;
    private long lastHoof;
    private int lastCount = 99;

    public RaceScreen(RaceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 226);
    }

    private int phase() {
        return st().getIntOr("phase", 0);
    }

    private List<CompoundTag> lanes() {
        List<CompoundTag> out = new ArrayList<>();
        for (Tag tg : st().getListOrEmpty("lanes")) if (tg instanceof CompoundTag c) out.add(c);
        return out;
    }

    private double rt() {
        long base = st().getLongOr("rt", -999L);
        if (base == -999L) return -999;
        if (phase() != Race.Phase.RUNNING.ordinal()) return base;
        return base + (Util.getMillis() - recvMs) / 50.0;
    }

    /** 레인 i 의 진행 (0~1) */
    private double progress(CompoundTag lane, double t) {
        int[] p = lane.getIntArray("path").orElse(new int[0]);
        if (p.length == 0 || t <= 0) return 0;
        double k = t / 4.0;
        int a = (int) Math.floor(k);
        if (a >= p.length - 1) return p[p.length - 1] / 1000.0;
        double f = k - a;
        return (p[a] * (1 - f) + p[a + 1] * f) / 1000.0;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        StringBuilder sb = new StringBuilder();
        for (CompoundTag l : lanes()) sb.append(l.getStringOr("name", "")).append(l.getLongOr("mine", 0L));
        return phase() + "|" + unit + "|" + big + "|" + sb + "|" + t.getBooleanOr("ready", false) + "|" + t.getLongOr("total", 0L) + "|" + t.getLongOr("max", 500L);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean open = phase() == Race.Phase.OPEN.ordinal();
        List<CompoundTag> ls = lanes();
        for (int i = 0; i < ls.size(); i++) {
            final int lane = i;
            UiButton b = button("걸기", 252, CY + 12 + i * 11, 38, 10, UiButton.FLAT_DARK, () -> send(RaceMenu.A_BET, unit, String.valueOf(lane)));
            b.active = open;
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949};
        long max = t.getLongOr("max", 500L);
        long[] units = big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : Race.UNITS;
        if (big) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        if (unit != ALL && java.util.Arrays.stream(units).noneMatch(x -> x == unit)) unit = units[0];
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), 10 + i * 27, 176, 25, 18, UiButton.chip(colors[i], text[i]), () -> {
                unit = u;
                rebuild();
            });
            chip.setSelected(u == unit);
            chip.active = u <= max;
        }
        UiButton tg = button(big ? "기본" : "큰칩", 118, 176, 24, 18, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", 144, 176, 26, 18, UiButton.allIn(), () -> {
            unit = ALL;
            rebuild();
        });
        allChip.setSelected(unit == ALL);
        allChip.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("고른 뒤 걸기를 누르면 가진 칩을 몽땅 (한 판 최대까지)")));
        UiButton clear = button("거두기", 172, 176, 26, 18, UiButton.DARK, () -> send(RaceMenu.A_CLEAR));
        clear.active = open && t.getLongOr("total", 0L) > 0;
        boolean ready = t.getBooleanOr("ready", false);
        UiButton go = button(!open ? "경주 중" : ready ? "준비 완료" : "출발!", 200, 174, 90, 22, ready || !open ? UiButton.DARK : UiButton.RED,
                () -> send(RaceMenu.A_READY));
        go.active = open && !ready && t.getLongOr("total", 0L) > 0;
    }

    @Override
    protected void onState() {
        recvMs = Util.getMillis();
        int ph = phase();
        if (seenPhase >= 0 && ph != seenPhase) {
            if (ph == Race.Phase.DONE.ordinal()) {
                long pay = st().getLongOr("payout", 0L), stake = st().getLongOr("stake", 0L);
                ClientFx.sound(pay > stake ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BELL.value(), pay > stake ? 1.4F : 1.0F);
            }
            lastCount = 99;
        }
        seenPhase = ph;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (phase() != Race.Phase.RUNNING.ordinal()) return;
        double t = rt();
        if (t < 0) {
            int c = (int) Math.ceil(-t / 10.0);
            if (c != lastCount && c <= 3) {
                lastCount = c;
                ClientFx.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0F);
            }
        } else {
            if (lastCount != 0) {
                lastCount = 0;
                ClientFx.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 2.0F);
            }
            if (Util.getMillis() - lastHoof > 110) {
                lastHoof = Util.getMillis();
                ClientFx.sound(SoundEvents.WOOD_STEP, 0.8F + (float) Math.random() * 0.4F);
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♞ 동물 레이스 · DERBY ♞");
        int th = LANE_H * Race.LANES;
        UiKit.round(g, x + TX - 2, y + TY - 2, TW + 4, th + 4, 2, 0xFF2A1D10);
        long now = Util.getMillis();
        int ph = phase();
        double t = rt();
        // 트랙: 레인마다 흙 줄무늬 (달리는 동안 흐르는 잔디 경계)
        for (int i = 0; i < Race.LANES; i++) {
            int ly = y + TY + i * LANE_H;
            g.fill(x + TX, ly, x + TX + TW, ly + LANE_H, i % 2 == 0 ? 0xFF6B4A2A : 0xFF5C3F23);
            g.fill(x + TX, ly + LANE_H - 1, x + TX + TW, ly + LANE_H, 0xFFE6DDD0);
        }
        int finishX = x + TX + TW - 16;
        for (int k = 0; k < th; k += 3) g.fill(finishX, y + TY + k, finishX + 3, y + TY + k + 3, (k / 3) % 2 == 0 ? 0xFFFFFFFF : 0xFF111111);
        g.fill(x + TX + 20, y + TY, x + TX + 22, y + TY + th, 0xFFE9B949);
        List<CompoundTag> ls = lanes();
        int[] order = st().getIntArray("order").orElse(new int[0]);
        for (int i = 0; i < ls.size(); i++) {
            CompoundTag l = ls.get(i);
            double p = ph == Race.Phase.OPEN.ordinal() ? 0 : progress(l, ph == Race.Phase.DONE.ordinal() ? 9999 : t);
            int ax = x + TX + 6 + (int) (p * (finishX - x - TX - 18));
            int ly = y + TY + i * LANE_H + 3;
            boolean moving = ph == Race.Phase.RUNNING.ordinal() && t > 0 && p < 1.0;
            int frame = moving ? (int) ((now / 90 + i) % 2) : 0;
            int bob = moving && frame == 1 ? -1 : 0;
            Sprites.animal(g, l.getIntOr("kind", 0), l.getIntOr("color", 0xFFFFFFFF), ax, ly + bob, 1, frame);
            if (moving) g.fill(ax - 4, ly + 7, ax - 1, ly + 8, 0x66D8C39A);
        }
        // 출발 문 (출발 전 닫힘)
        if (ph == Race.Phase.OPEN.ordinal() || t < 0) {
            for (int i = 0; i < Race.LANES; i++) g.fill(x + TX + 20, y + TY + i * LANE_H + 1, x + TX + 22, y + TY + i * LANE_H + LANE_H - 1, 0xFFC8243A);
        }
        // 출전표 판
        UiKit.round(g, x + 8, y + CY - 2, 284, 66, 2, 0xFF0B0A0D);
        UiKit.round(g, x + 9, y + CY - 1, 282, 64, 2, FELT2);
        if (order.length > 0) {
            int win = order[0];
            g.fill(x + 10, y + CY + 11 + win * 11, x + 290, y + CY + 22 + win * 11, 0x44E9B949);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int ph = phase();
        double rt = rt();
        List<CompoundTag> ls = lanes();
        // 트랙 위 글씨
        if (ph == Race.Phase.OPEN.ordinal()) {
            int secs = t.getIntOr("secs", -1);
            UiKit.center(g, secs >= 0 ? "출발까지 " + secs + "초" : "칩을 걸면 30초 뒤 출발", TX + TW / 2, TY + 30, 0xFFFFE9A8);
        } else if (ph == Race.Phase.RUNNING.ordinal() && rt < 0) {
            String c = String.valueOf((int) Math.ceil(-rt / 10.0));
            UiKit.big(g, c, TX + TW / 2 - UiKit.bigWidth(c, 4) / 2, TY + 22, 4, 0xFFFFE9A8);
        }
        int[] order = t.getIntArray("order").orElse(new int[0]);
        if (order.length > 0 && order[0] < ls.size()) {
            String w = "1위 " + ls.get(order[0]).getStringOr("name", "?") + "!";
            UiKit.round(g, TX + TW / 2 - font.width(w) / 2 - 6, TY + 28, font.width(w) + 12, 14, 2, 0xEE2A1D03);
            UiKit.center(g, w, TX + TW / 2, TY + 31, 0xFFFFE9A8);
        }
        // 출전표 머리
        int hy = CY + 1;
        UiKit.text(g, "번 · 출전", 14, hy, 0xFFE9B949);
        UiKit.text(g, "최근 순위", 104, hy, 0xFFE9B949);
        UiKit.text(g, "배당", 162, hy, 0xFFE9B949);
        UiKit.text(g, "내 칩", 206, hy, 0xFFE9B949);
        for (int i = 0; i < ls.size(); i++) {
            CompoundTag l = ls.get(i);
            int ry = CY + 13 + i * 11;
            g.fill(14, ry + 1, 20, ry + 7, l.getIntOr("color", 0xFFFFFFFF));
            UiKit.text(g, (i + 1) + " " + l.getStringOr("name", "?"), 23, ry, 0xFFF4EFE6);
            int[] f = l.getIntArray("form").orElse(new int[0]);
            StringBuilder sb = new StringBuilder();
            for (int v : f) sb.append(sb.length() > 0 ? "·" : "").append(v);
            UiKit.text(g, f.length == 0 ? "첫 출전" : sb.toString(), 104, ry, 0xFFC9C0B3);
            UiKit.text(g, String.format("%.2f×", l.getIntOr("odds", 100) / 100.0), 162, ry, 0xFFFFE9A8);
            long mine = l.getLongOr("mine", 0L);
            UiKit.text(g, mine > 0 ? fmt(mine) : "-", 206, ry, mine > 0 ? 0xFF8CF0B0 : 0xFF7A7068);
        }
        UiKit.text(g, "건 칩 " + fmt(t.getLongOr("total", 0L)) + " · 가진 칩 " + fmt(t.getLongOr("clean", 0L) + t.getLongOr("dirty", 0L)), 10, 199, 0xFFC9C0B3);
        message(g, 10, 211, 280);
    }
}
