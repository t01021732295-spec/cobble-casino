package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.VaultMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 칩 금고 화면: 강철 금고 문 느낌 + 27칸 + [정리] */
public class VaultScreen extends CasinoScreen<VaultMenu> {
    public VaultScreen(VaultMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 196);
    }

    @Override
    protected void build() {
        button("정리", 132, 6, 36, 14, UiButton.GOLD, () -> send(VaultMenu.A_TIDY));
        button("새 비번", 90, 6, 40, 14, UiButton.RED, () -> send(VaultMenu.A_CODE, 0, ""));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.device(g, x, y, w, h, 0xFF5A6068, 0xFF2E3238);
        UiKit.screws(g, x, y, w, h);
        UiKit.round(g, x + 5, y + 25, 166, 58, 2, 0xFF15181B);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
        UiKit.round(g, x + 4, y + 108, 168, 82, 2, 0xFF22262B);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.bold(g, "칩 금고", 8, 8, 0xFFF2F4F6);
        String owner = t.getStringOr("owner", "");
        if (!owner.isEmpty()) UiKit.text(g, "· " + owner, 52, 8, 0xFFB7BEC6);
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L), checks = t.getLongOr("checks", 0L);
        String line = "칩 " + fmt(clean) + (t.getIntOr("check_count", 0) > 0 ? " + 수표 " + t.getIntOr("check_count", 0) + "장(" + fmt(checks) + ")" : "")
                + (dirty > 0 ? " · 더러운 칩 " + fmt(dirty) : "");
        UiKit.text(g, line, 8, 87, GOLD);
        String code = t.getStringOr("code", "");
        UiKit.text(g, code.isEmpty() ? "칩·수표만 · 호퍼로 못 빼냄" : "비밀번호 " + code + " · 남이 500칩 내고 맞추면 털려요", 8, 97, 0xFF9AA2AD);
    }
}
