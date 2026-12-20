package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.MysteryOre;
import com.snolred.cobblecasino.menu.OreShopMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 광석 상자 화면: 반짝이는 미확인 광석 · 나올 수 있는 광물 표 · 사기 버튼. 사면 광석이 상자에서 튀어 올라 가방으로 들어간다. */
public class OreShopScreen extends CasinoScreen<OreShopMenu> {
    private int seenBuy = -1;
    private long buyMs = -1;

    public OreShopScreen(OreShopMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 260, 204);
    }

    @Override
    protected String layoutKey() {
        long c = st().getLongOr("clean", 0L);
        return c >= MysteryOre.PRICE * 5 ? "5" : c >= MysteryOre.PRICE ? "1" : "0";
    }

    @Override
    protected void build() {
        long c = st().getLongOr("clean", 0L);
        UiButton one = button("1개 · " + MysteryOre.PRICE + "칩", 12, 146, 110, 20, UiButton.DARK, () -> send(OreShopMenu.A_BUY, 1, ""));
        one.active = c >= MysteryOre.PRICE;
        UiButton five = button("5개 · " + fmt(MysteryOre.PRICE * 5) + "칩", 138, 146, 110, 20, UiButton.GOLD, () -> send(OreShopMenu.A_BUY, 5, ""));
        five.active = c >= MysteryOre.PRICE * 5;
    }

    @Override
    protected void onState() {
        int b = st().getIntOr("buy", 0);
        if (seenBuy >= 0 && b != seenBuy) {
            buyMs = Util.getMillis();
            ClientFx.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
        }
        seenBuy = b;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF555555);
        UiKit.round(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFFC6C6C6);
        g.fill(x + 2, y + 2, x + w - 3, y + 4, 0xFFFFFFFF);
        long now = Util.getMillis();
        long t = now / 50;
        // 나무 상자 + 광석
        int bx = x + 22, by = y + 40;
        g.fill(bx - 4, by + 40, bx + 76, by + 76, 0xFF6B4A2A);
        for (int i = 0; i < 4; i++) g.fill(bx - 4, by + 44 + i * 8, bx + 76, by + 45 + i * 8, 0xFF4E3418);
        int wob = (int) (Math.sin(now / 160.0) * 2);
        Sprites.ore(g, bx + 8, by + 4 + wob, 7, t);
        if (buyMs >= 0 && now - buyMs < 900) {
            float p = (now - buyMs) / 900F;
            int n = Math.max(1, st().getIntOr("n", 1));
            for (int k = 0; k < n; k++) {
                int ox = bx + 30 + (int) ((k - n / 2.0) * 14 * p), oy = by + 40 - (int) (Math.sin(p * Math.PI) * 50) - k * 2;
                Sprites.ore(g, ox, oy, 2, t + k * 3);
            }
        }
        UiKit.round(g, x + 112, y + 24, 136, 112, 2, 0xFF8B8B8B);
        UiKit.round(g, x + 113, y + 25, 134, 110, 2, 0xFFDADADA);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.text(g, "미확인 광석 · 한 개 " + MysteryOre.PRICE + "칩", 12, 10, 0xFF3F3F3F);
        UiKit.text(g, "나올 수 있는 것", 118, 30, 0xFF3F3F3F);
        for (int k = 0; k < MysteryOre.NAME.length; k++) {
            String s = MysteryOre.NAME[k] + " " + MysteryOre.COUNT[k][0] + "~" + MysteryOre.COUNT[k][1] + "개";
            UiKit.text(g, s, 118, 44 + k * 12, 0xFF3F3F3F);
            UiKit.right(g, MysteryOre.CHANCE[k] + "%", 242, 44 + k * 12, 0xFF6B4A0A);
        }
        UiKit.text(g, "칩 가치 기준 환수율 약 90%", 118, 108, 0xFF5B5B5B);
        UiKit.text(g, "깨끗한 칩만 받아요", 118, 120, 0xFF5B5B5B);
        UiKit.text(g, "사서 바닥에 놓고", 12, 122, 0xFF3F3F3F);
        UiKit.text(g, "곡괭이로 캐세요", 12, 132, 0xFF3F3F3F);
        UiKit.text(g, "깨끗한 칩 " + fmt(t.getLongOr("clean", 0L)), 12, 170, 0xFF3F3F3F);
        String m = t.getStringOr("msg", "");
        if (!m.isEmpty()) {
            var lines = font.split(Component.literal(m), 236);
            for (int i = 0; i < Math.min(2, lines.size()); i++)
                g.text(font, lines.get(i), 12, 181 + i * 10, t.getIntOr("msg_color", 0) == 1 ? 0xFFB02020 : 0xFF1E6B3A, false);
        }
    }
}
