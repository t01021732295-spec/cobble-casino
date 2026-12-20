package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.CrackMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 금고 털기 화면: 왼쪽 다이얼 표시창 + 숫자 키패드, 오른쪽 시도 기록(스트라이크 · 볼) */
public class CrackScreen extends CasinoScreen<CrackMenu> {
    private String typed = "";

    public CrackScreen(CrackMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 262, 206);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return typed + "|" + t.getBooleanOr("playing", false) + "|" + t.getIntOr("cooldown", 0) / 5;
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean playing = t.getBooleanOr("playing", false);
        if (!playing) {
            UiButton go = button("500칩 내고 시작", 14, 150, 118, 22, UiButton.RED, () -> {
                typed = "";
                send(CrackMenu.A_START);
            });
            go.active = t.getIntOr("cooldown", 0) == 0 && t.getLongOr("chips", 0L) >= 500;
            return;
        }
        for (int i = 0; i < 10; i++) {
            int n = (i + 1) % 10;
            int col = i < 9 ? i % 3 : 1, row = i < 9 ? i / 3 : 3;
            UiButton b = button(String.valueOf(n), 18 + col * 38, 66 + row * 22, 34, 19, UiButton.STEEL, () -> {
                if (typed.length() < 4 && typed.indexOf((char) ('0' + n)) < 0) {
                    typed += n;
                    ClientFx.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F);
                    rebuild();
                }
            });
            b.active = typed.length() < 4 && typed.indexOf((char) ('0' + n)) < 0;
        }
        button("지우기", 18, 132, 34, 19, UiButton.DARK, () -> {
            if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
            rebuild();
        });
        UiButton ok = button("확인", 94, 132, 34, 19, UiButton.GREEN, () -> {
            send(CrackMenu.A_GUESS, 0, typed);
            typed = "";
            rebuild();
        });
        ok.active = typed.length() == 4;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.device(g, x, y, w, h, 0xFF5A6068, 0xFF2E3238);
        UiKit.screws(g, x, y, w, h);
        // 다이얼 표시창
        UiKit.round(g, x + 12, y + 26, 120, 34, 3, 0xFF0B0E10);
        UiKit.outline(g, x + 12, y + 26, 120, 34, 0xFF3C4650);
        // 기록 판
        UiKit.round(g, x + 140, y + 26, 110, 150, 3, 0xFF15181B);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        boolean house = t.getBooleanOr("house", false);
        UiKit.bold(g, "금고 털기", 10, 8, 0xFFF2F4F6);
        UiKit.text(g, "· " + (house ? "카지노 사장 금고" : t.getStringOr("owner", "?") + " 님 금고"), 62, 8, 0xFFB7BEC6);
        boolean playing = t.getBooleanOr("playing", false);
        // 표시창: 입력 중인 숫자 4칸
        for (int i = 0; i < 4; i++) {
            String c = i < typed.length() ? String.valueOf(typed.charAt(i)) : (playing && i == typed.length() && (Util.getMillis() / 400) % 2 == 0 ? "_" : "·");
            UiKit.big(g, c, 22 + i * 27, 33, 2, playing ? 0xFF7CFF9E : 0xFF4A5A50);
        }
        UiKit.center(g, "기록 (S 자리·숫자 / B 숫자만)", 195, 30, 0xFF9AA2AD);
        int i = 0;
        for (Tag e : t.getListOrEmpty("history")) {
            String s = e.asString().orElse("");
            int c = s.contains("4S") ? 0xFF7CFF9E : 0xFFE6EDF3;
            UiKit.text(g, (i + 1) + ". " + s, 148, 44 + i * 12, c);
            i++;
        }
        int res = t.getIntOr("result", 0);
        if (playing) UiKit.text(g, "남은 기회 " + t.getIntOr("left", 0) + "번", 148, 160, 0xFFFFC34D);
        else if (res == 1) UiKit.text(g, "열렸어요!", 148, 160, 0xFF7CFF9E);
        else if (res == 2) UiKit.text(g, "경보! 실패", 148, 160, 0xFFFF6B6B);
        if (!playing) {
            UiKit.text(g, "서로 다른 숫자 4개 · 6번 안에", 14, 68, 0xFFC9D1D9);
            UiKit.text(g, "맞히면 " + fmt(t.getLongOr("prize", 0L)) + "칩", 14, 82, 0xFFFFC34D);
            UiKit.text(g, house ? "실패하면 500칩은 하우스 몫" : "실패하면 500칩은 금고 주인 몫", 14, 96, 0xFF9AA2AD);
            int cd = t.getIntOr("cooldown", 0);
            if (cd > 0) UiKit.text(g, "경보 해제까지 " + cd + "초", 14, 110, 0xFFFF8A8A);
            UiKit.text(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), 14, 124, 0xFFB08A7A);
        }
        message(g, 10, 186, w - 20);
    }
}
