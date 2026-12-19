package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.VaultDoorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 금고 털기 화면: 금고 금액, 다이얼 3개(▲▼), 도전하기 */
public class VaultDoorScreen extends CasinoScreen<VaultDoorMenu> {
    private final int[] dial = {0, 0, 0};
    private int seenTry = -1;
    private long flash = -1;

    public VaultDoorScreen(VaultDoorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 250, 196);
    }

    @Override
    protected String layoutKey() {
        return dial[0] + "" + dial[1] + dial[2] + "|" + st().getBooleanOr("free", false);
    }

    @Override
    protected void build() {
        for (int i = 0; i < 3; i++) {
            final int k = i;
            int x = 52 + i * 52;
            button("▲", x, 70, 40, 12, UiButton.DARK, () -> {
                dial[k] = (dial[k] + 1) % 10;
                ClientFx.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.8F);
                rebuild();
            });
            button("▼", x, 130, 40, 12, UiButton.DARK, () -> {
                dial[k] = (dial[k] + 9) % 10;
                ClientFx.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.6F);
                rebuild();
            });
        }
        CompoundTag t = st();
        boolean free = t.getBooleanOr("free", false);
        button(free ? "도전하기 · 오늘 무료" : "도전하기 · " + fmt(t.getLongOr("cost", 100L)) + "칩", 30, 152, 190, 20, UiButton.RED,
                () -> send(VaultDoorMenu.A_TRY, 0, "" + dial[0] + dial[1] + dial[2]));
    }

    @Override
    protected void onState() {
        int tr = st().getIntOr("try", 0);
        if (seenTry < 0) seenTry = tr;
        else if (tr != seenTry) {
            seenTry = tr;
            flash = Util.getMillis();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF0B0D10);
        UiKit.roundGradient(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFF3A3F45, 0xFF15171A);
        UiKit.outline(g, x + 3, y + 3, w - 6, h - 6, GOLD_DARK);
        UiKit.screws(g, x, y, w, h);
        UiKit.screen(g, x + 30, y + 22, 190, 34, 0xFF0B0B0B, 0xFF1A1208);
        for (int i = 0; i < 3; i++) {
            int dx = x + 52 + i * 52;
            UiKit.circle(g, dx - 2, y + 84, 44, 0xFFE9B949);
            UiKit.circle(g, dx, y + 86, 40, 0xFF2B2F33);
            UiKit.circle(g, dx + 4, y + 90, 32, 0xFF6F767E);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.center(g, "잃은 칩 금고", w / 2, 8, 0xFFE9B949);
        String v = fmt(t.getLongOr("vault", 0L));
        UiKit.big(g, v, w / 2 - UiKit.bigWidth(v, 2) / 2, 30, 2, 0xFFFFE9A8);
        UiKit.center(g, "최대 " + fmt(t.getLongOr("cap", 500000L)) + "칩 · 1,000분의 1", w / 2, 46, 0xFF9A8F84);
        for (int i = 0; i < 3; i++) {
            String d = String.valueOf(dial[i]);
            UiKit.big(g, d, 52 + i * 52 + 20 - UiKit.bigWidth(d, 3) / 2, 96, 3, 0xFFFFFFFF);
        }
        int clicks = t.getIntOr("clicks", -1);
        boolean blink = flash > 0 && Util.getMillis() - flash < 1200 && (Util.getMillis() / 150) % 2 == 0;
        if (clicks >= 0) UiKit.right(g, "딸깍 " + clicks + "번", w - 14, 176, blink ? 0xFFFFE9A8 : 0xFFC9C0B3);
        message(g, 14, 176, w - 80);
    }
}
