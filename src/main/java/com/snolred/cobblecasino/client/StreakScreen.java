package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.StreakMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 하이로우(카드 한 장 크게) · 더블 오어 낫싱(동전 크게): 위에 판돈, 아래 버튼 줄.
 * 0.11.1: 하이로우는 오른쪽에 딜러 피에레트 초상과 한마디 (표정 6가지, 로제와 같은 틀).
 */
public class StreakScreen extends CasinoScreen<StreakMenu> {
    /** 왼쪽 게임 판 너비 (하이로우는 오른쪽에 초상 칸이 더 붙는다) */
    private static final int BODY = 262;
    private static final int PX = 268, PY = 24, PS = 80;
    private final Rose pierrette = Rose.pierrette();
    private final long openedAt = net.minecraft.util.Util.getMillis();
    private final int lineSeed = (int) (Math.random() * 100);
    private int seenSteps = -1;
    private long stepAt;

    public StreakScreen(StreakMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, menu.kind() == StreakMenu.HILO ? 356 : BODY, 200);
    }

    /** 피에레트 표정: 판이 돌면 진행, 손님이 맞히면 잠깐 실망, 크게 불어나면 깜짝, 손님이 지면 비웃음 */
    private Rose.Mood mood() {
        CompoundTag t = st();
        long now = net.minecraft.util.Util.getMillis();
        int steps = t.getIntOr("steps", 0);
        if (steps != seenSteps) {
            if (seenSteps >= 0 && steps > seenSteps) stepAt = now;
            seenSteps = steps;
        }
        long bet = Math.max(1L, t.getLongOr("bet", 0L)), pot = t.getLongOr("pot", 0L);
        if (t.getBooleanOr("playing", false)) {
            if (pot >= bet * 5) return Rose.Mood.SHOCK;
            return steps > 0 && now - stepAt < 1500 ? Rose.Mood.SULK : Rose.Mood.DEAL;
        }
        int result = t.getIntOr("result", 0);
        if (result == 2) return Rose.Mood.SMUG;
        if (result == 1) return pot >= bet * 5 ? Rose.Mood.SHOCK : pot > bet ? Rose.Mood.SULK : Rose.Mood.HAPPY;
        return now - openedAt < 4000 ? Rose.Mood.HAPPY : Rose.Mood.IDLE;
    }

    private boolean hilo() {
        return st().getIntOr("kind", 0) == StreakMenu.HILO;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getBooleanOr("playing", false) + "|" + t.getIntOr("unit", 0) + "|" + t.getIntOr("card", 0) + "|" + (t.getLongOr("chips", 0L) / 1000);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int kind = t.getIntOr("kind", 0);
        boolean playing = t.getBooleanOr("playing", false);
        if (!playing) {
            long[] units = StreakMenu.UNITS[kind];
            int sel = t.getIntOr("unit", 0);
            for (int i = 0; i < units.length; i++) {
                int k = i;
                button(UiButton.chipLabel(units[i]), 14 + i * 44, 140, 40, 20, i == sel ? UiButton.GOLD : UiButton.DARK,
                        () -> send(StreakMenu.A_UNIT, k, ""));
            }
            UiButton go = button(kind == StreakMenu.HILO ? "카드 받기" : "판 걸기", 196, 140, 54, 20, UiButton.RED, () -> send(StreakMenu.A_START));
            go.active = t.getLongOr("chips", 0L) >= units[sel];
            return;
        }
        if (kind == StreakMenu.HILO) {
            UiButton hi = button("높게 ▲", 14, 140, 72, 20, UiButton.GREEN, () -> send(StreakMenu.A_HIGH));
            hi.active = t.getDoubleOr("hi", 0) > 0;
            UiButton lo = button("낮게 ▼", 92, 140, 72, 20, UiButton.BLUE, () -> send(StreakMenu.A_LOW));
            lo.active = t.getDoubleOr("lo", 0) > 0;
        } else {
            button("동전 던지기", 14, 140, 150, 20, UiButton.GREEN, () -> send(StreakMenu.A_FLIP));
        }
        UiButton cash = button("챙기기", 170, 140, 80, 20, UiButton.GOLD, () -> send(StreakMenu.A_CASH));
        cash.active = t.getIntOr("steps", 0) > 0;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        if (hilo()) UiKit.device(g, x, y, w, h, 0xFF2B1F3A, 0xFF15101E);   // 피에레트의 보라 · 검정 서커스 천
        else UiKit.device(g, x, y, w, h, 0xFF1A1A1F, 0xFF060608);        // 비밀 방: 검정 + 금
        UiKit.round(g, x + 10, y + 24, BODY - 20, 108, 4, hilo() ? 0xFF1B4D35 : 0xFF101014);
        UiKit.outline(g, x + 10, y + 24, BODY - 20, 108, 0xFFD9A22E);
        if (hilo()) {
            UiKit.round(g, x + PX - 4, y + PY + PS + 6, PS + 8, 52, 3, 0xFF1B1428);
            pierrette.draw(g, x + PX, y + PY, PS, mood());
        }
        CompoundTag t = st();
        boolean playing = t.getBooleanOr("playing", false);
        if (hilo()) {
            // 큰 카드 한 장
            int cx = x + 30, cy = y + 34;
            UiKit.round(g, cx, cy, 52, 74, 4, 0xFFFBFAF6);
            UiKit.outline(g, cx, cy, 52, 74, 0xFF9AA2AD);
            int c = t.getIntOr("card", 0);
            if (playing || t.getIntOr("result", 0) != 0) {
                String f = faceOf(c);
                UiKit.big(g, f, cx + 26 - (f.length() * 9), cy + 22, 3, 0xFFC8243A);
            } else {
                for (int i = 0; i < 6; i++) UiKit.round(g, cx + 4 + i * 7, cy + 6 + i * 10, 8, 8, 2, 0xFF5A3D8C);
            }
        } else {
            // 큰 동전
            int cx = x + 30, cy = y + 38;
            long tick = net.minecraft.util.Util.getMillis() / 120;
            int wv = playing ? 64 : 40 + (int) Math.abs((tick % 24) - 12) * 2;
            UiKit.round(g, cx + 32 - wv / 2, cy, wv, 64, 30, 0xFFE9B949);
            UiKit.round(g, cx + 32 - wv / 2 + 6, cy + 6, Math.max(4, wv - 12), 52, 24, 0xFFC99A2E);
        }
    }

    private static String faceOf(int c) {
        return switch (c) {
            case 1 -> "A";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> String.valueOf(c);
        };
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        boolean hilo = hilo();
        UiKit.bold(g, hilo ? "하이로우" : "더블 오어 낫싱", 10, 8, 0xFFF2F4F6);
        UiKit.text(g, hilo ? "· 딜러 피에레트" : "· 비밀 방", hilo ? 62 : 92, 8, 0xFFB7BEC6);
        boolean playing = t.getBooleanOr("playing", false);
        int px = 104;
        UiKit.text(g, playing ? "판돈" : "건 칩", px, 34, 0xFF9AA2AD);
        UiKit.big(g, fmt(playing ? t.getLongOr("pot", 0L) : t.getLongOr("bet", 0L)), px, 46, 2, 0xFFFFC34D);
        if (playing) {
            UiKit.text(g, "처음 건 칩 " + fmt(t.getLongOr("bet", 0L)) + " · " + t.getIntOr("steps", 0) + "연속", px, 70, 0xFFC9D1D9);
            if (hilo) {
                double hi = t.getDoubleOr("hi", 0), lo = t.getDoubleOr("lo", 0);
                UiKit.text(g, "높게 맞히면 ×" + (hi > 0 ? String.format("%.2f", hi) : "-") + " · 낮게 ×" + (lo > 0 ? String.format("%.2f", lo) : "-"), px, 84, 0xFF7CFF9E);
                UiKit.text(g, "같은 숫자는 판돈 그대로", px, 96, 0xFF9AA2AD);
            } else {
                UiKit.text(g, "앞면이면 두 배, 뒷면이면 전부 잃어요", px, 84, 0xFF7CFF9E);
                UiKit.text(g, "최대 " + StreakMenu.DOUBLE_MAX_STEPS + "번까지", px, 96, 0xFF9AA2AD);
            }
        } else {
            UiKit.text(g, hilo ? "맞힐수록 판돈이 불어나요" : "한 번에 두 배, 아니면 전부", px, 70, 0xFFC9D1D9);
            UiKit.text(g, "원할 때 챙기면 끝 (닫아도 챙김)", px, 84, 0xFF9AA2AD);
            UiKit.text(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), px, 98, 0xFFB08A7A);
        }
        // 최근 기록
        int[] h = t.getIntArray("history").orElse(new int[0]);
        StringBuilder sb = new StringBuilder();
        for (int v : h) sb.append(hilo ? faceOf(v) : (v == 1 ? "앞" : "뒤")).append(' ');
        UiKit.text(g, sb.toString().trim(), 14, 118, 0xFFE6EDF3);
        message(g, 10, 168, w - 20);
        if (hilo) {
            var lines = font.split(Component.literal(pierrette.line(mood(), lineSeed)), PS + 2);
            for (int i = 0; i < Math.min(4, lines.size()); i++) g.text(font, lines.get(i), PX - 1, PY + PS + 10 + i * 10, 0xFFF4EFE6, false);
        }
    }
}
