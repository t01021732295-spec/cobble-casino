package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.bank.Rates;
import com.snolred.cobblecasino.menu.ExchangeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 환전소 화면: 위 환율 고시판(LED), 가운데 자원 칸 → 칩, 아래 가방. 많이 팔린 자원은 빨간 ▼. */
public class ExchangeScreen extends CasinoScreen<ExchangeMenu> {
    public ExchangeScreen(ExchangeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 214, 200);
    }

    @Override
    protected void build() {
        button("환전하기", 128, 56, 74, 20, UiButton.GOLD, () -> send(ExchangeMenu.A_EXCHANGE));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "₵ 환전소 · EXCHANGE");
        UiKit.screen(g, x + 10, y + 24, w - 20, 24, 0xFF0B0B0B, 0xFF151515);
        for (int i = 0; i < Rates.KEYS.length; i++) g.item(new ItemStack(Rates.item(i)), x + 12 + i * 50, y + 28);
        UiKit.round(g, x + 20, y + 52, 100, 28, 2, 0xFF0B0A0D);
        UiKit.round(g, x + 21, y + 53, 98, 26, 2, FELT2);
        tray(g, x + 26, y + 118);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        for (int i = 0; i < Rates.KEYS.length; i++) {
            int pct = t.getIntOr("pct" + i, 100);
            int p100 = t.getIntOr("price100_" + i, t.getIntOr("base" + i, 0) * 100);
            String price = p100 % 100 == 0 ? String.valueOf(p100 / 100) : String.format("%.2f", p100 / 100.0);
            UiKit.text(g, price, 30 + i * 50, 28, 0xFFFFC34D);
            if (pct < 100) UiKit.text(g, "▼" + (100 - pct) + "%", 30 + i * 50, 38, 0xFFFF5A5A);
            else UiKit.text(g, "칩", 30 + i * 50, 38, 0xFF7FE8F0);
        }
        long quote = t.getLongOr("quote", 0L);
        UiKit.text(g, quote > 0 ? "→ " + fmt(quote) + "칩" : "자원을 넣으세요", 22, 84, quote > 0 ? GOLD : 0xFFB8A9C0);
        String bd = t.getStringOr("breakdown", "");
        if (!bd.isEmpty()) {
            var lines = font.split(Component.literal(bd), w - 30);
            for (int i = 0; i < Math.min(1, lines.size()); i++) g.text(font, lines.get(i), 22, 94, 0xFFD9CBB0, false);
        }
        long room = t.getLongOr("room", 0L), limit = t.getLongOr("limit", 2000L);
        UiKit.right(g, "오늘 남은 한도 " + fmt(room) + " / " + fmt(limit), w - 10, 84, room > 0 ? 0xFF8CF0B0 : 0xFFFF7A7A);
        message(g, 10, 104, w - 20);
    }
}
