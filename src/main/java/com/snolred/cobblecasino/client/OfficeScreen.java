package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Business;
import com.snolred.cobblecasino.menu.OfficeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 카지노 사무실 화면: 왼쪽 장부(손님 · 수입 · 평판), 오른쪽 업그레이드, 아래 금고 정산 · 영업 버튼 */
public class OfficeScreen extends CasinoScreen<OfficeMenu> {
    private EditBox nameBox;

    public OfficeScreen(OfficeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 200);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getBooleanOr("open", false) + "|" + t.getLongOr("till", 0L) + "|" + t.getIntOr("ads", 0) + "|" + t.getIntOr("staff", 0) + "|"
                + t.getIntOr("vip", 0) + "|" + t.getLongOr("chips", 0L) + "|" + t.getStringOr("name", "");
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean open = t.getBooleanOr("open", false);
        long chips = t.getLongOr("chips", 0L);
        int ads = t.getIntOr("ads", 0), staff = t.getIntOr("staff", 0), vip = t.getIntOr("vip", 0);
        UiButton a = button(ads >= 3 ? "광고 최대" : "광고 " + (ads + 1) + "단계 · " + fmt(Business.ADS_COST[Math.min(ads, 2)]), 158, 44, 132, 18, UiButton.DARK,
                () -> send(OfficeMenu.A_ADS));
        a.active = ads < 3 && chips >= Business.ADS_COST[Math.min(ads, 2)];
        a.setTooltip(Tooltip.create(Component.literal("손님 수 +30%, 수입 +20% (단계마다) · 하루 유지비 150칩")));
        UiButton s = button(staff >= 3 ? "직원 최대" : "직원 " + (staff + 1) + "단계 · " + fmt(Business.STAFF_COST[Math.min(staff, 2)]), 158, 66, 132, 18,
                UiButton.DARK, () -> send(OfficeMenu.A_STAFF));
        s.active = staff < 3 && chips >= Business.STAFF_COST[Math.min(staff, 2)];
        s.setTooltip(Tooltip.create(Component.literal("평판 +8, 수입 +10% (단계마다) · 하루 유지비 200칩")));
        UiButton v = button(vip >= 2 ? "VIP 최대" : "VIP 서비스 " + (vip + 1) + "단계 · " + fmt(Business.VIP_COST[Math.min(vip, 1)]), 158, 88, 132, 18,
                UiButton.DARK, () -> send(OfficeMenu.A_VIP));
        v.active = vip < 2 && t.getBooleanOr("vip_ok", false) && chips >= Business.VIP_COST[Math.min(vip, 1)];
        v.setTooltip(Tooltip.create(Component.literal("VIP 등급부터 · 평판 +10, 수입 +25% (단계마다) · 하루 유지비 300칩")));
        UiButton c = button("금고 정산 " + fmt(t.getLongOr("till", 0L)), 10, 152, 130, 20, t.getLongOr("till", 0L) > 0 ? UiButton.GOLD : UiButton.DARK, () -> send(OfficeMenu.A_COLLECT));
        c.active = t.getLongOr("till", 0L) > 0;
        if (open) button("영업 중지", 144, 152, 70, 20, UiButton.RED, () -> send(OfficeMenu.A_CLOSE));
        else {
            boolean lic = t.getBooleanOr("licensed", false);
            UiButton o = button(lic ? "영업 다시 시작" : "영업 시작 " + fmt(Business.OPEN_FEE), 144, 152, 146, 20, UiButton.GREEN, () -> send(OfficeMenu.A_OPEN));
            o.active = lic || chips >= Business.OPEN_FEE;
        }
        if (open) button("다시 세기", 218, 152, 72, 20, UiButton.DARK, () -> send(OfficeMenu.A_SCAN));
        nameBox = box(158, 114, 92, "카지노 이름", t.getStringOr("name", ""), 20);
        button("이름", 254, 113, 36, 16, UiButton.DARK, () -> send(OfficeMenu.A_RENAME, 0, nameBox.getValue()));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♛ 카지노 사무실 · MY CASINO ♛");
        UiKit.round(g, x + 8, y + 24, 144, 124, 3, FELT);
        UiKit.outline(g, x + 9, y + 25, 142, 122, 0x66E9B949);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        boolean open = t.getBooleanOr("open", false);
        UiKit.bold(g, t.getStringOr("name", ""), 14, 30, 0xFFFFE9A8);
        UiKit.text(g, open ? "● 영업 중" : "○ 문 닫음", 14, 42, open ? 0xFF8CF0B0 : 0xFFB08A7A);
        int y = 56;
        String[][] rows = {
                {"게임 기계", t.getIntOr("machines", 0) + "대"},
                {"장식 점수", String.valueOf(t.getIntOr("decor", 0))},
                {"평판", t.getIntOr("rep", 0) + " → " + t.getIntOr("rep_target", 0)},
                {"분당 손님", t.getLongOr("guests_min", 0L) + "명"},
                {"분당 수입(평균)", fmt(t.getLongOr("per_min", 0L)) + "칩"},
                {"오늘 수입", fmt(t.getLongOr("today", 0L)) + "칩"},
                {"누적 손님", fmt(t.getLongOr("guests", 0L)) + "명"},
                {"하루 유지비", fmt(t.getLongOr("upkeep", 0L)) + "칩"}};
        for (String[] r : rows) {
            UiKit.text(g, r[0], 14, y, 0xFFC9C0B3);
            UiKit.right(g, r[1], 146, y, 0xFFF4EFE6);
            y += 11;
        }
        UiKit.text(g, "업그레이드", 158, 30, 0xFFFFE9A8);
        UiKit.text(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), 158, 136, 0xFFFFC34D);
        message(g, 10, 178, w - 20);
    }
}
