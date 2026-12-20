package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.SicBo;
import com.snolred.cobblecasino.menu.DiceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 대·소 주사위 화면: 왼쪽 주사위 컵, 오른쪽 배팅판 (소·대·홀·짝·트리플 + 숫자 1~6) */
public class DiceScreen extends CasinoScreen<DiceMenu> {
    private static final int BX = 120, BY = 28;
    private static final long ROLL_MS = 2600;
    private static final UiButton.Style FELT_CELL = new UiButton.Style(0xFF14653A, 0xFF14653A, 0xFFE9B949, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style RED_CELL = new UiButton.Style(0xFF9C1C2E, 0xFF9C1C2E, 0xFFE9B949, 0xFFFFFFFF, false, UiButton.Shape.FLAT);

    private static final long ALL = com.snolred.cobblecasino.game.Wager.ALL_IN;
    private boolean big;
    private long unit = 10;
    private int seenSpin = -1;
    private long animStart = -1;
    private boolean landed = true;
    private long lastClack;

    public DiceScreen(DiceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 206);
    }

    private boolean rolling() {
        return animStart >= 0 && Util.getMillis() - animStart < ROLL_MS;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return unit + "|" + big + "|" + t.getCompoundOrEmpty("bets") + "|" + t.getBooleanOr("has_last", false) + "|" + t.getLongOr("max", 500L)
                + "|" + t.getBooleanOr("ready", false);
    }

    private static int[] rect(String key) {
        for (int i = 0; i < SicBo.KEYS.length; i++) {
            if (!SicBo.KEYS[i].equals(key)) continue;
            if (i < 4) return new int[]{BX + i * 43, BY, 41, 30};
            if (i == 4) return new int[]{BX, BY + 33, 170, 18};
            return new int[]{BX + (i - 5) * 29, BY + 54, 27, 24};
        }
        return new int[]{0, 0, 0, 0};
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        for (int i = 0; i < SicBo.KEYS.length; i++) {
            String k = SicBo.KEYS[i];
            int[] r = rect(k);
            UiButton b = button(SicBo.NAMES[i], r[0], r[1], r[2], r[3], i == 4 ? RED_CELL : FELT_CELL, () -> {
                if (!rolling()) send(DiceMenu.A_BET, unit, k);
            });
            long on = t.getCompoundOrEmpty("bets").getLongOr(k, 0L);
            b.setTooltip(Tooltip.create(Component.literal(SicBo.label(k) + (on > 0 ? " · 건 칩 " + fmt(on) : ""))));
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF22262A, 0xFF6B2FA3};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFE9B949, 0xFFFFFFFF};
        long max = t.getLongOr("max", 500L);
        long[] units = big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : SicBo.UNITS;
        if (big) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        if (unit != ALL && java.util.Arrays.stream(units).noneMatch(x -> x == unit)) unit = units[0];
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), BX + 12 + i * 27, BY + 84, 25, 18, UiButton.chip(colors[i], text[i]), () -> {
                unit = u;
                rebuild();
            });
            chip.setSelected(u == unit);
            chip.active = u <= max;
        }
        UiButton tg = button(big ? "기본" : "큰칩", BX + 120, BY + 84, 25, 18, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(Tooltip.create(Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", BX + 147, BY + 84, 26, 18, UiButton.allIn(), () -> {
            unit = ALL;
            rebuild();
        });
        allChip.setSelected(unit == ALL);
        allChip.setTooltip(Tooltip.create(Component.literal("고른 뒤 칸을 누르면 가진 칩을 몽땅 그 칸에 (한 판 최대까지)")));
        UiButton clear = button("칩 거두기", 10, 176, 56, 20, UiButton.DARK, () -> send(DiceMenu.A_CLEAR));
        clear.active = t.getLongOr("total", 0L) > 0;
        UiButton again = button("다시 걸기", 70, 176, 56, 20, UiButton.DARK, () -> send(DiceMenu.A_REBET));
        again.active = t.getBooleanOr("has_last", false);
        boolean ready = t.getBooleanOr("ready", false);
        UiButton roll = button(ready ? "준비됨" : "흔들기", 220, 176, 70, 22, ready ? UiButton.DARK : UiButton.RED, () -> {
            if (!rolling()) send(DiceMenu.A_SPIN);
        });
        roll.active = !ready;
    }

    @Override
    protected void onState() {
        int spin = st().getIntOr("spin", 0);
        if (seenSpin < 0) {
            seenSpin = spin;
            return;
        }
        if (spin != seenSpin) {
            seenSpin = spin;
            animStart = Util.getMillis();
            landed = false;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (rolling()) {
            long el = Util.getMillis() - animStart;
            float p = el / (float) ROLL_MS;
            long gap = (long) (70 + p * p * 380);
            if (Util.getMillis() - lastClack > gap) {
                lastClack = Util.getMillis();
                ClientFx.sound(SoundEvents.NOTE_BLOCK_SNARE.value(), 1.3F + (float) Math.random() * 0.6F);
            }
        }
        if (!landed && !rolling() && animStart >= 0) {
            landed = true;
            CompoundTag t = st();
            long pay = t.getLongOr("payout", 0L), stake = t.getLongOr("stake", 0L);
            if (pay > stake) ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.5F);
            else if (pay > 0) ClientFx.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
            else ClientFx.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♦ 대·소 주사위 · SIC BO ♦");
        // 주사위 쟁반
        UiKit.circle(g, x + 12, y + 30, 96, 0xFF3A2410);
        UiKit.circle(g, x + 15, y + 33, 90, 0xFF6B3F1D);
        UiKit.circle(g, x + 20, y + 38, 80, 0xFF0F5A32);
        // 배팅판 펠트
        UiKit.round(g, x + BX - 5, y + BY - 5, 182, 112, 3, 0xFF0B0A0D);
        UiKit.round(g, x + BX - 4, y + BY - 4, 180, 110, 3, 0xFF0F5A32);
        UiKit.outline(g, x + BX - 3, y + BY - 3, 178, 108, 0xFF8A6A1E);
        UiKit.round(g, x + 8, y + 137, w - 16, 35, 3, FELT2);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        boolean busy = rolling();
        int[] dice = t.getIntArray("dice").orElse(new int[0]);
        int[][] spots = {{30, 52}, {68, 52}, {49, 86}};
        long el = animStart < 0 ? ROLL_MS : Util.getMillis() - animStart;
        float p = Math.min(1F, el / (float) ROLL_MS);
        for (int i = 0; i < 3; i++) {
            int n = dice.length == 3 ? dice[i] : i + 2;
            float x = spots[i][0], y = spots[i][1], rot = 0F, sq = 1F;
            if (p < 1F) {
                // 컵에서 쏟아져 쟁반 벽에 부딪히며 구르다 멈춘다: 점점 느려지고, 굴러가는 동안 면이 바뀌고 돈다
                float e = 1F - (1F - p) * (1F - p);
                float amp = (1F - e) * 26F;
                double ph = e * 9.0 + i * 2.1;
                x += (float) (Math.sin(ph) * amp);
                y += (float) (Math.cos(ph * 1.3) * amp * 0.7);
                float hop = (float) Math.abs(Math.sin(e * Math.PI * (4 + i))) * (1F - e) * 10F;
                y -= hop;
                rot = (float) ((1F - e) * (1F - e) * (6 + i) * Math.sin(e * 7 + i));
                sq = 1F - (float) Math.abs(Math.sin(e * Math.PI * (4 + i))) * (1F - e) * 0.25F;
                long step = (long) (e * e * 14);
                if (p < 0.85F) n = (int) ((step * 5 + i * 3 + (el / (40 + (long) (e * 260))) ) % 6) + 1;
            }
            g.pose().pushMatrix();
            g.pose().translate(x + 12, y + 12);
            g.pose().rotate(rot);
            g.pose().scale(1F / sq, sq);
            if (p < 1F && p > 0F) UiKit.round(g, -11, 10, 22, 4, 2, 0x44000000);
            CardArt.die(g, -12, -12, 24, n, false);
            g.pose().popMatrix();
        }
        if (!busy && dice.length == 3) {
            String d = SicBo.describe(dice);
            UiKit.center(g, d, 60, 120, 0xFFFFE9A8);
        }
        CompoundTag bets = t.getCompoundOrEmpty("bets");
        for (String k : bets.keySet()) {
            long v = bets.getLongOr(k, 0L);
            if (v <= 0) continue;
            int[] r = rect(k);
            CardArt.chip(g, r[0] + r[2] - 9, r[1] + r[3] - 9, 8, v);
        }
        CompoundTag others = t.getCompoundOrEmpty("others");
        for (String k : others.keySet()) {
            if (others.getLongOr(k, 0L) <= 0) continue;
            int[] r = rect(k);
            UiKit.circle(g, r[0] + 1, r[1] + 1, 6, 0xFFFFFFFF);
            UiKit.circle(g, r[0] + 2, r[1] + 2, 4, 0xFF5FE0D9);
        }
        if (!busy && dice.length == 3) {
            int c = (Util.getMillis() / 200) % 2 == 0 ? 0xFFFFE9A8 : 0xFFFFCF4A;
            for (String k : SicBo.KEYS) {
                if (SicBo.mult(k, dice) > 0) {
                    int[] r = rect(k);
                    UiKit.outline(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, c);
                }
            }
        }
        UiKit.text(g, "칩", BX + 2, BY + 89, 0xFFC9C0B3);
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L), total = t.getLongOr("total", 0L);
        UiKit.text(g, "가진 칩 " + fmt(clean + dirty) + " (더러운 " + fmt(dirty) + ") · 건 칩 " + fmt(total), 12, 140, 0xFFFFC34D);
        int secs = t.getIntOr("secs", -1);
        if (busy) UiKit.text(g, "주사위를 흔드는 중…", 12, 151, 0xFFFFE9A8);
        else message(g, 12, 151, w - 24);
        if (secs >= 0 && !busy) UiKit.right(g, "⏱ " + secs + "초 뒤 흔들어요", w - 12, 140, 0xFFFF7FBF);
        String house = t.getStringOr("house", "");
        if (!house.isEmpty()) UiKit.right(g, house + " 님 하우스", w - 10, 20, 0xFFFFE9A8);
        var people = t.getListOrEmpty("people");
        if (people.size() > 1) {
            StringBuilder sb = new StringBuilder("같이:");
            for (int i = 0; i < people.size(); i++) {
                if (!(people.get(i) instanceof CompoundTag pt)) continue;
                sb.append(' ').append(pt.getStringOr("name", "?")).append(pt.getBooleanOr("ready", false) ? "✓" : "");
            }
            String line = sb.toString();
            if (font.width(line) > 84) line = font.plainSubstrByWidth(line, 80) + "…";
            UiKit.text(g, line, 132, 182, 0xFF9EE7F0);
        }
    }
}
