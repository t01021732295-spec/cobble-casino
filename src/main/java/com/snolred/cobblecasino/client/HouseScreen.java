package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.HouseMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 플레이어 하우스 금고 관리 화면 */
public class HouseScreen extends CasinoScreen<HouseMenu> {
    private String amountText = "";
    private EditBox amountBox;

    public HouseScreen(HouseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 250, 186);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getBooleanOr("has", false) + "|" + t.getBooleanOr("mine", false);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean has = t.getBooleanOr("has", false), mine = t.getBooleanOr("mine", false);
        if (has && !mine) return;
        amountBox = box(14, 118, 100, "금액 (예: 5000, 1만)", amountText, 12);
        amountBox.setResponder(s -> amountText = s);
        if (!has) {
            button("하우스 열기", 120, 116, 116, 18, UiButton.GOLD, () -> send(HouseMenu.A_CLAIM, parse(amountText), ""));
        } else {
            button("넣기", 120, 116, 56, 18, UiButton.GREEN, () -> send(HouseMenu.A_DEPOSIT, parse(amountText), ""));
            button("빼기", 180, 116, 56, 18, UiButton.BLUE, () -> send(HouseMenu.A_WITHDRAW, parse(amountText), ""));
            button("하우스 닫기 (전부 회수)", 14, 140, 222, 16, UiButton.RED, () -> send(HouseMenu.A_CLOSE));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        vegasPanel(g, leftPos, topPos, w, h);
        header(g, leftPos + 6, topPos + 5, w - 12, "♦ 플레이어 하우스 · " + st().getStringOr("game", "") + " ♦");
        UiKit.round(g, leftPos + 10, topPos + 24, w - 20, 86, 3, FELT2);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int y = 30;
        if (!t.getBooleanOr("has", false)) {
            UiKit.text(g, "지금은 서버 하우스 테이블이에요.", 16, y, CREAM);
            UiKit.text(g, "계좌에서 금고에 " + fmt(t.getLongOr("min", 1000L)) + "칩 이상 넣으면", 16, y + 12, 0xFFC9C0B3);
            UiKit.text(g, "내가 하우스가 돼서 손님이 잃은 칩을 가져가요.", 16, y + 24, 0xFFC9C0B3);
            UiKit.text(g, "한 판 베팅은 금고의 " + t.getIntOr("share", 10) + "%까지만 받아요.", 16, y + 36, 0xFFC9C0B3);
            UiKit.text(g, "이익은 뺄 때 더러운 칩으로 나와요.", 16, y + 48, 0xFFC9C0B3);
            long bal = t.getLongOr("balance", -1L);
            UiKit.text(g, bal < 0 ? "은행 계좌가 없어요" : "내 계좌 " + fmt(bal) + "칩", 16, y + 64, GOLD);
        } else {
            UiKit.text(g, t.getStringOr("owner", "") + " 님의 하우스" + (t.getBooleanOr("open", true) ? "" : " · 문 닫음"), 16, y, CREAM);
            UiKit.big(g, fmt(t.getLongOr("bank", 0L)) + "칩", 16, y + 14, 2, GOLD);
            UiKit.text(g, "넣은 원금 " + fmt(t.getLongOr("principal", 0L)) + " · 누적 손익 " + fmt(t.getLongOr("profit", 0L)), 16, y + 36, 0xFFC9C0B3);
            UiKit.text(g, "손님 한 판 최대 " + fmt(t.getLongOr("max", 0L)) + "칩", 16, y + 48, 0xFFC9C0B3);
            if (t.getBooleanOr("mine", false)) {
                long bal = t.getLongOr("balance", -1L);
                UiKit.text(g, "내 계좌 " + fmt(Math.max(0, bal)) + "칩 · 내 테이블에선 직접 못 걸어요", 16, y + 64, 0xFF9EE7F0);
            }
        }
        message(g, 14, 160, w - 28);
    }
}
