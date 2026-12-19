package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.LaundryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 세탁소 화면 (밤에만): 뒷골목 카운터 느낌 — 어두운 벽돌 + 빨간 테두리 */
public class LaundryScreen extends CasinoScreen<LaundryMenu> {
    public LaundryScreen(LaundryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 208);
    }

    @Override
    protected String layoutKey() {
        return String.valueOf(st().getBooleanOr("pending", false));
    }

    @Override
    protected void build() {
        button("맡기기", 8, 70, 78, 16, UiButton.RED, () -> send(LaundryMenu.A_DEPOSIT));
        UiButton b = button("찾기", 90, 70, 78, 16, UiButton.GREEN, () -> send(LaundryMenu.A_COLLECT));
        b.active = st().getBooleanOr("pending", false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF0B0A0D);
        UiKit.roundGradient(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFF3B3F46, 0xFF22252A);
        for (int r = 0; r < h - 8; r += 8) {
            int off = (r / 8) % 2 == 0 ? 0 : 8;
            for (int c = off; c < w - 4; c += 16) g.fill(x + 2 + c, y + 4 + r, x + 3 + c, y + 12 + r, 0x22000000);
            g.fill(x + 2, y + 4 + r, x + w - 2, y + 5 + r, 0x22000000);
        }
        UiKit.outline(g, x + 2, y + 2, w - 4, h - 4, 0xFFC8243A);
        UiKit.round(g, x + 4, y + 86, 168, 24, 2, 0xFF15171A);
        UiKit.round(g, x + 4, y + 120, 168, 82, 2, 0xFF15171A);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.bold(g, "세탁소", 8, 8, 0xFFFF6B7D);
        UiKit.right(g, "수수료 " + t.getIntOr("fee_pct", 20) + "% · 게임 1일", w - 8, 8, 0xFFC9CED6);
        long tray = t.getLongOr("tray", 0L);
        UiKit.text(g, tray > 0 ? "맡길 칩 " + fmt(tray) + " → 받을 칩 " + fmt(t.getLongOr("tray_payout", 0L)) : "더러운 칩을 아래 칸에 넣으세요", 8, 20, 0xFFE9E3D6);
        if (t.getBooleanOr("pending", false)) {
            long left = t.getLongOr("p_left", 0L);
            UiKit.text(g, "맡긴 " + fmt(t.getLongOr("p_dirty", 0L)) + " → " + fmt(t.getLongOr("p_payout", 0L)) + "칩", 8, 30, GOLD);
            UiKit.text(g, left > 0 ? "찾을 수 있을 때까지 " + ((left + 999) / 1000) + "시간" : "지금 찾을 수 있어요", 8, 40, left > 0 ? 0xFFB7BEC6 : 0xFF8CF0B0);
        } else {
            UiKit.text(g, "맡긴 칩 없음 · 들고 있는 더러운 칩 " + fmt(t.getLongOr("dirty_on", 0L)), 8, 30, 0xFFB7BEC6);
        }
        message(g, 8, 50, w - 16);
    }
}
