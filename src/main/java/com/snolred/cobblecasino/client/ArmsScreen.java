package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.ArmsMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 암시장 화면: 무기 5줄, 사기 버튼 */
public class ArmsScreen extends CasinoScreen<ArmsMenu> {
    public ArmsScreen(ArmsMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 260, 200);
    }

    @Override
    protected String layoutKey() {
        return String.valueOf(st().getLongOr("chips", 0L));
    }

    @Override
    protected void build() {
        long chips = st().getLongOr("chips", 0L);
        for (int i = 0; i < ArmsMenu.WARES.size(); i++) {
            ArmsMenu.Ware wr = ArmsMenu.WARES.get(i);
            UiButton b = button(fmt(wr.price()), 194, 26 + i * 28, 54, 20, UiButton.RED, () -> send(ArmsMenu.A_BUY, 0, wr.id()));
            b.active = chips >= wr.price();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF050505);
        UiKit.roundGradient(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFF22262A, 0xFF101214);
        UiKit.outline(g, x + 3, y + 3, w - 6, h - 6, 0xFF3A3F45);
        for (int i = 0; i < ArmsMenu.WARES.size(); i++) {
            UiKit.round(g, x + 10, y + 22 + i * 28, w - 20, 26, 2, 0xFF181B1E);
            ClientFx.item(g, new ItemStack(ArmsMenu.WARES.get(i).item().get()), x + 14, y + 27 + i * 28, 1F);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.center(g, "암시장 · 뒷골목 무기상", w / 2, 9, 0xFFB9BEC4);
        for (int i = 0; i < ArmsMenu.WARES.size(); i++) {
            ArmsMenu.Ware wr = ArmsMenu.WARES.get(i);
            UiKit.text(g, wr.name(), 36, 25 + i * 28, CREAM);
            UiKit.text(g, wr.note(), 36, 36 + i * 28, 0xFF9A8F84);
        }
        UiKit.text(g, "내 칩 " + fmt(t.getLongOr("chips", 0L)) + " (더러운 " + fmt(t.getLongOr("dirty", 0L)) + ")", 12, 166, 0xFFFFC34D);
        message(g, 12, 178, w - 24);
    }
}
