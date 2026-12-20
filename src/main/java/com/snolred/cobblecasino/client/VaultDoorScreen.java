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
    /** 다이얼이 지금 보여 주는 값 (부드럽게 돌아감) */
    private final float[] shown = {0, 0, 0};
    private long lastFrame = -1;
    private final float[] spinLeft = {0, 0, 0};

    public VaultDoorScreen(VaultDoorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 250, 214);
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
            // 도전하면 다이얼이 빠르게 몇 바퀴 돌다가 고른 숫자에서 철컥 멈춘다
            for (int i = 0; i < 3; i++) spinLeft[i] = 20 + i * 10;
            ClientFx.sound(SoundEvents.IRON_DOOR_OPEN, 0.6F);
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
        drawDials(g, x, y);
    }

    /** 숫자가 위아래로 굴러가는 다이얼 3개 (화면 좌표 ox, oy 기준) */
    private void drawDials(GuiGraphicsExtractor g, int ox, int oy) {
        long now = Util.getMillis();
        float dt = lastFrame < 0 ? 0 : Math.min(100, now - lastFrame) / 1000F;
        lastFrame = now;
        long since = flash < 0 ? 99999 : now - flash;
        int shakeX = since < 500 ? (int) (Math.sin(since / 25.0) * 3 * (1 - since / 500.0)) : 0;
        for (int i = 0; i < 3; i++) {
            float cur = ((shown[i] % 10) + 10) % 10;
            float d = dial[i] - cur;
            if (d > 5) d -= 10;
            if (d <= -5) d += 10;
            float total = d + spinLeft[i];
            float speed = Math.max(Math.abs(total) * 5F, 3F);
            float step = speed * dt;
            if (Math.abs(total) <= step) {
                if (Math.abs(total) > 0.02F) ClientFx.sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.3F + i * 0.1F);
                shown[i] += total;
                spinLeft[i] = 0;
            } else {
                float mv = Math.signum(total) * step;
                shown[i] += mv;
                if (spinLeft[i] > 0) spinLeft[i] = Math.max(0, spinLeft[i] - Math.abs(mv));
            }
            float v = ((shown[i] % 10) + 10) % 10;
            int base = (int) Math.floor(v);
            float frac = v - base;
            int dx = ox + 52 + i * 52 + 20 + shakeX, dy = oy + 108;
            g.enableScissor(dx - 13, dy - 14, dx + 13, dy + 14);
            for (int k = -1; k <= 2; k++) {
                String n = String.valueOf(Math.floorMod(base + k, 10));
                int yy = (int) (dy - 12 + (k - frac) * 24);
                UiKit.big(g, n, dx - UiKit.bigWidth(n, 3) / 2, yy, 3, Math.abs(k - frac) < 0.25F ? 0xFFFFFFFF : 0xFFB9BEC4);
            }
            g.disableScissor();
            double ang = shown[i] / 10.0 * Math.PI * 2;
            for (int m = 0; m < 10; m++) {
                double a = ang + m * Math.PI / 5;
                int mx = dx + (int) Math.round(Math.sin(a) * 18) - 1, my = dy + (int) Math.round(-Math.cos(a) * 18) - 1;
                g.fill(mx, my, mx + 2, my + 2, m == 0 ? 0xFFE9B949 : 0xFF2B2F33);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.center(g, "잃은 칩 금고", w / 2, 8, 0xFFE9B949);
        String v = fmt(t.getLongOr("vault", 0L));
        UiKit.big(g, v, w / 2 - UiKit.bigWidth(v, 2) / 2, 30, 2, 0xFFFFE9A8);
        UiKit.center(g, "최대 " + fmt(t.getLongOr("cap", 500000L)) + "칩 · 1,000분의 1", w / 2, 46, 0xFF9A8F84);
        int clicks = t.getIntOr("clicks", -1);
        boolean blink = flash > 0 && Util.getMillis() - flash < 1200 && (Util.getMillis() / 150) % 2 == 0;
        if (clicks >= 0) UiKit.right(g, "딸깍 " + clicks + "번", w - 14, 176, blink ? 0xFFFFE9A8 : 0xFFC9C0B3);
        message(g, 14, 176, w - 80);
    }
}
