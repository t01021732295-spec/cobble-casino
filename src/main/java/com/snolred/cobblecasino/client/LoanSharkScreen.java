package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.LoanSharkMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 사채업자 화면: 빌리기, 갚기, 남 대신 갚기 */
public class LoanSharkScreen extends CasinoScreen<LoanSharkMenu> {
    private String amountText = "";
    private String nameText = "";

    public LoanSharkScreen(LoanSharkMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 250, 212);
    }

    @Override
    protected String layoutKey() {
        return String.valueOf(st().getLongOr("owed", 0L) > 0);
    }

    @Override
    protected void build() {
        boolean owe = st().getLongOr("owed", 0L) > 0;
        EditBox ab = box(14, 124, 100, "금액 (예: 5000, 1만)", amountText, 12);
        ab.setResponder(s -> amountText = s);
        UiButton borrow = button("빌리기", 120, 122, 56, 18, UiButton.RED, () -> send(LoanSharkMenu.A_BORROW, parse(amountText), ""));
        borrow.active = !owe;
        UiButton repay = button("갚기", 180, 122, 56, 18, UiButton.GREEN, () -> send(LoanSharkMenu.A_REPAY, parse(amountText), ""));
        repay.active = owe;
        EditBox nb = box(14, 148, 100, "남의 이름", nameText, 16);
        nb.setResponder(s -> nameText = s);
        button("대신 갚아 주기", 120, 146, 116, 18, UiButton.DARK, () -> send(LoanSharkMenu.A_REPAY_FOR, parse(amountText), nameText));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF050505);
        UiKit.roundGradient(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFF2A1A1A, 0xFF0E0A0A);
        UiKit.outline(g, x + 3, y + 3, w - 6, h - 6, 0xFF5C1A1A);
        UiKit.round(g, x + 10, y + 24, w - 20, 92, 3, 0xFF140E0E);
        UiKit.hazard(g, x + 6, y + 6, w - 12, 4);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.center(g, "뒷골목 사채", w / 2, 13, 0xFFFF7A7A);
        long owed = t.getLongOr("owed", 0L);
        int y = 30;
        if (owed > 0) {
            UiKit.text(g, "갚을 돈", 16, y, 0xFFC9C0B3);
            UiKit.big(g, fmt(owed) + "칩", 16, y + 12, 2, 0xFFFF5A6E);
            long late = t.getLongOr("late", 0L);
            long left = t.getLongOr("due", 0L) - t.getLongOr("today", 0L);
            UiKit.text(g, late > 0 ? "기한이 " + late + "일 지났어요 · 수금꾼 " + t.getIntOr("stage", 1) + "단계" : "기한까지 " + Math.max(0, left) + "일", 16, y + 34,
                    late > 0 ? 0xFFFF7A7A : CREAM);
            UiKit.text(g, "늦으면 밤마다 수금꾼이 찾아와요. 죽이면 빚 10% 더", 16, y + 46, 0xFF9A8F84);
            UiKit.text(g, "더러운 칩부터 받아요", 16, y + 58, 0xFF9A8F84);
        } else {
            UiKit.text(g, "심사 없음 · 이자 " + t.getIntOr("rate", 30) + "% · " + t.getIntOr("days", 3) + "일 안에", 16, y, CREAM);
            UiKit.text(g, "최대 " + fmt(t.getLongOr("max", 100000L)) + "칩까지 깨끗한 칩으로 줘요", 16, y + 12, 0xFFC9C0B3);
            UiKit.text(g, "기한을 넘기면 밤에 수금꾼이 찾아와요.", 16, y + 28, 0xFFFF7A7A);
            UiKit.text(g, "오래 버티거나 수금꾼을 잡을수록 더 세져요.", 16, y + 40, 0xFFFF7A7A);
        }
        UiKit.text(g, "내 칩 " + fmt(t.getLongOr("chips", 0L)) + " (더러운 " + fmt(t.getLongOr("dirty", 0L)) + ")", 16, 104, 0xFFFFC34D);
        message(g, 14, 176, w - 28);
    }
}
