package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Prizes;
import com.snolred.cobblecasino.menu.PrizeMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 경품 상점 화면 (디자인 시안: PRIZE SHOP · 꾸미기/편의/한정 탭 · 경품 카드 · 아래 고른 경품과 교환 버튼).
 * 가격 · 재고 · 할인은 서버가 보낸 값만 쓴다.
 */
public class PrizeScreen extends CasinoScreen<PrizeMenu> {
    private static final UiButton.Style CARD = new UiButton.Style(0xFF221D27, 0xFF221D27, 0xFF3A3140, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style CARD_SEL = new UiButton.Style(0xFF2E2433, 0xFF2E2433, 0xFFE9B949, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style TAB = new UiButton.Style(0xFF2A2330, 0xFF2A2330, 0xFF5A4D62, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style TAB_SEL = new UiButton.Style(0xFFE9B949, 0xFFE9B949, 0xFFFFF1A8, 0xFF2A1D03, false, UiButton.Shape.FLAT);
    private static final int GX = 10, GY = 60, CW = 62, CH = 40;

    public PrizeScreen(PrizeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 280, 226);
    }

    private List<Prizes.Prize> shown() {
        int tab = st().getIntOr("tab", 0);
        List<Prizes.Prize> out = new ArrayList<>();
        for (Prizes.Prize p : Prizes.ALL) if (p.tab() == tab) out.add(p);
        return out;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getIntOr("tab", 0) + "|" + t.getStringOr("sel", "") + "|" + t.getLongOr("clean", 0L) + "|" + t.getLongOr("bank", -1L);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int tab = t.getIntOr("tab", 0);
        for (int i = 0; i < Prizes.TABS.length; i++) {
            int k = i;
            button(Prizes.TABS[i], 10 + i * 54, 38, 50, 16, i == tab ? TAB_SEL : TAB, () -> send(PrizeMenu.A_TAB, k, ""));
        }
        String sel = t.getStringOr("sel", "");
        List<Prizes.Prize> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Prizes.Prize p = list.get(i);
            UiButton b = button("", GX + (i % 4) * (CW + 4), GY + (i / 4) * (CH + 4), CW, CH, p.id().equals(sel) ? CARD_SEL : CARD,
                    () -> send(PrizeMenu.A_SELECT, 0, p.id()));
            b.setTooltip(Tooltip.create(Component.literal(p.name())));
        }
        Prizes.Prize s = Prizes.byId(sel);
        if (s != null) {
            long price = t.getLongOr("price_" + s.id(), s.price());
            int left = t.getIntOr("left_" + s.id(), -1);
            UiButton chips = button("칩으로 교환", 150, 195, 58, 18, UiButton.GOLD, () -> send(PrizeMenu.A_BUY_CHIPS));
            chips.active = left != 0 && t.getLongOr("clean", 0L) >= price;
            UiButton bank = button("계좌에서", 212, 195, 58, 18, UiButton.GREEN, () -> send(PrizeMenu.A_BUY_BANK));
            bank.active = left != 0 && t.getLongOr("bank", -1L) >= price;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "★ 경품 상점 · PRIZE SHOP ★");
        UiKit.round(g, x + 6, y + 146, w - 12, 74, 3, 0xFF0B0A0D);
        UiKit.round(g, x + 7, y + 147, w - 14, 72, 3, FELT);
        UiKit.outline(g, x + 8, y + 148, w - 16, 70, 0x66E9B949);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        long clean = t.getLongOr("clean", 0L), bank = t.getLongOr("bank", -1L);
        int disc = t.getIntOr("discount", 0);
        UiKit.text(g, "깨끗한 칩 " + fmt(clean), 10, 24, 0xFFFFC34D);
        UiKit.text(g, bank >= 0 ? "계좌 " + fmt(bank) : "계좌 없음", 106, 24, 0xFF8CF0B0);
        UiKit.right(g, disc > 0 ? "실버 카드 할인 " + disc + "%" : "할인 없음", w - 10, 24, disc > 0 ? 0xFFDCE6F2 : 0xFF9A8F84);
        if (t.getLongOr("dirty", 0L) > 0) UiKit.right(g, "더러운 칩은 못 써요", w - 10, 42, 0xFFB08A7A);
        String sel = t.getStringOr("sel", "");
        List<Prizes.Prize> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Prizes.Prize p = list.get(i);
            int cx = GX + (i % 4) * (CW + 4), cy = GY + (i / 4) * (CH + 4);
            ClientFx.item(g, new ItemStack(p.item().get(), p.count()), cx + (CW - 24) / 2, cy + 3, 1.5F);
            long price = t.getLongOr("price_" + p.id(), p.price());
            UiKit.center(g, fmt(price), cx + CW / 2, cy + 29, p.id().equals(sel) ? 0xFFFFE9A8 : 0xFFF4EFE6);
            int left = t.getIntOr("left_" + p.id(), -1);
            if (left == 0) {
                g.fill(cx + 1, cy + 1, cx + CW - 1, cy + CH - 1, 0x99000000);
                UiKit.center(g, "품절", cx + CW / 2, cy + 14, 0xFFFF8A9B);
            } else if (left > 0) {
                UiKit.right(g, left + "개", cx + CW - 3, cy + 3, 0xFFFFE9A8);
            }
        }
        Prizes.Prize s = Prizes.byId(sel);
        if (s == null) return;
        long price = t.getLongOr("price_" + s.id(), s.price());
        int left = t.getIntOr("left_" + s.id(), -1);
        UiKit.bold(g, s.name(), 12, 152, 0xFFFFE9A8);
        String priceText = fmt(price) + " 칩" + (price < s.price() ? " (원래 " + fmt(s.price()) + ")" : "");
        UiKit.right(g, priceText, w - 12, 152, 0xFFFFC34D);
        UiKit.text(g, left < 0 ? "언제나 있음" : left > 0 ? "이번 주 " + left + "개 남음 · 일요일 0시에 다시 채움" : "이번 주 품절 · 일요일 0시에 다시 채움", 12, 163,
                left == 0 ? 0xFFFF8A9B : left < 0 ? 0xFFA89F92 : 0xFFFFE9A8);
        var lines = font.split(Component.literal(s.desc()), w - 24);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), 12, 174 + i * 9, 0xFFC9C0B3, false);
        message(g, 12, 196, 134);
    }
}
