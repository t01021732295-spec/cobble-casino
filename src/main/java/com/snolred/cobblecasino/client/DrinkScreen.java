package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.game.Drinks;
import com.snolred.cobblecasino.menu.DrinkMenu;
import com.snolred.cobblecasino.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 음료 가게 화면: 음료 카드 (그림 · 가격) + 고른 음료 설명 + 사기 버튼. 가격은 서버가 보낸 값 (해피 아워 반값 반영). */
public class DrinkScreen extends CasinoScreen<DrinkMenu> {
    private static final UiButton.Style CARD = new UiButton.Style(0xFF221D27, 0xFF221D27, 0xFF3A3140, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style CARD_SEL = new UiButton.Style(0xFF2E2433, 0xFF2E2433, 0xFFE9B949, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final int GX = 10, GY = 38, CW = 62, CH = 40;

    public DrinkScreen(DrinkMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 280, 206);
    }

    private List<Drinks.Drink> shown() {
        List<Drinks.Drink> out = new ArrayList<>();
        for (Drinks.Drink d : Drinks.ALL) if (d.shop() == menu.shop) out.add(d);
        return out;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getStringOr("sel", "") + "|" + t.getLongOr("chips", 0L) + "|" + t.getBooleanOr("free", false) + "|" + t.getBooleanOr("happy", false) + "|" + t.getIntOr("vvip_free", 0);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        String sel = t.getStringOr("sel", "");
        List<Drinks.Drink> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Drinks.Drink d = list.get(i);
            UiButton b = button("", GX + (i % 4) * (CW + 4), GY + (i / 4) * (CH + 4), CW, CH, d.id().equals(sel) ? CARD_SEL : CARD,
                    () -> send(DrinkMenu.A_SELECT, 0, d.id()));
            b.setTooltip(Tooltip.create(Component.literal(d.name() + " · " + d.desc())));
        }
        Drinks.Drink s = Drinks.byId(sel);
        if (s == null) return;
        long price = t.getLongOr("price_" + s.id(), s.price());
        int tier = t.getIntOr("tier", 1);
        long chips = t.getLongOr("chips", 0L);
        UiButton one = button("1개 사기", 150, 180, 58, 18, UiButton.GOLD, () -> send(DrinkMenu.A_BUY));
        one.active = tier >= s.minTier() && chips >= price;
        UiButton five = button("5개", 212, 180, 58, 18, UiButton.DARK, () -> send(DrinkMenu.A_BUY5));
        five.active = tier >= s.minTier() && chips >= price * 5;
        if (t.getBooleanOr("free", false)) {
            int vf = t.getIntOr("vvip_free", 0);
            UiButton free = button(vf > 0 ? "VVIP 무료 (" + vf + "잔 남음)" : "오늘 1잔 공짜", 150, 158, 120, 16, vf > 0 ? UiButton.allIn() : UiButton.GREEN,
                    () -> send(DrinkMenu.A_FREE));
            free.active = tier >= s.minTier() && (vf > 0 || s.price() <= 300);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        String head = switch (menu.shop) {
            case Drinks.COFFEE -> "☕ 커피 머신 · COFFEE ☕";
            case Drinks.BAR -> "♣ 칵테일 바 · COCKTAIL BAR ♣";
            default -> "♨ 음료 자판기 · DRINKS ♨";
        };
        header(g, x + 6, y + 5, w - 12, head);
        UiKit.round(g, x + 6, y + 128, w - 12, 72, 3, 0xFF0B0A0D);
        UiKit.round(g, x + 7, y + 129, w - 14, 70, 3, FELT);
        UiKit.outline(g, x + 8, y + 130, w - 16, 68, 0x66E9B949);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        String sel = t.getStringOr("sel", "");
        int tier = t.getIntOr("tier", 1);
        UiKit.text(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), 10, 24, 0xFFFFC34D);
        if (t.getBooleanOr("happy", false)) UiKit.right(g, "♪ 해피 아워! 전부 반값", w - 10, 24, 0xFFFF7FBF);
        List<Drinks.Drink> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Drinks.Drink d = list.get(i);
            int cx = GX + (i % 4) * (CW + 4), cy = GY + (i / 4) * (CH + 4);
            ClientFx.item(g, new ItemStack(ModItems.DRINKS.get(d.id()).get()), cx + (CW - 24) / 2, cy + 3, 1.5F);
            long price = t.getLongOr("price_" + d.id(), d.price());
            UiKit.center(g, fmt(price), cx + CW / 2, cy + 29, d.id().equals(sel) ? 0xFFFFE9A8 : 0xFFF4EFE6);
            if (tier < d.minTier()) {
                g.fill(cx + 1, cy + 1, cx + CW - 1, cy + CH - 1, 0x99000000);
                UiKit.center(g, Tiers.NAME[d.minTier() - 1] + "부터", cx + CW / 2, cy + 14, 0xFFFF8A9B);
            }
        }
        Drinks.Drink s = Drinks.byId(sel);
        if (s == null) return;
        UiKit.bold(g, s.name(), 12, 134, 0xFFFFE9A8);
        long price = t.getLongOr("price_" + s.id(), s.price());
        UiKit.right(g, fmt(price) + " 칩", w - 12, 134, 0xFFFFC34D);
        UiKit.text(g, "마시면: " + s.desc(), 12, 146, 0xFFC9C0B3);
        if (s.minTier() > 1) UiKit.text(g, Tiers.NAME[s.minTier() - 1] + " 등급 전용", 12, 157, 0xFFDCE6F2);
        message(g, 12, 170, 134);
    }
}
