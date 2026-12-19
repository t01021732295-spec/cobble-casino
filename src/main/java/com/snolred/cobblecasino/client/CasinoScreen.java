package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.CasinoMenu;
import com.snolred.cobblecasino.net.CasinoNet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * 코블 카지노 화면 공통: 서버 상태 읽기, 동작 보내기, 상태가 바뀌면 버튼 다시 만들기, 입력칸 키 처리, 안내 줄.
 * 색은 라스베가스 톤 (짙은 자주 바탕 · 금색 테두리 · 빨간 카펫).
 */
public abstract class CasinoScreen<T extends CasinoMenu> extends AbstractContainerScreen<T> {
    public static final int GOLD = 0xFFE9B949, GOLD_DARK = 0xFF8A6A1E, NEON = 0xFFFF4FA3, FELT = 0xFF1C1821, FELT2 = 0xFF2A2230, CREAM = 0xFFF5ECD7;

    protected final int w, h;
    private int seenVersion = -1;
    protected final List<EditBox> boxes = new ArrayList<>();

    protected CasinoScreen(T menu, Inventory inv, Component title, int w, int h) {
        super(menu, inv, title, w, h);
        this.w = w;
        this.h = h;
    }

    protected CompoundTag st() {
        return ClientUi.get(menu.containerId);
    }

    protected void send(int action, long amount, String text) {
        ClientPacketDistributor.sendToServer(new CasinoNet.Action(menu.containerId, action, amount, text == null ? "" : text));
    }

    protected void send(int action) {
        send(action, 0, "");
    }

    @Override
    protected void init() {
        super.init();
        rebuild();
    }

    protected final void rebuild() {
        clearWidgets();
        boxes.clear();
        build();
    }

    /** 버튼·입력칸을 만든다 (상태가 바뀔 때마다 다시 불림) */
    protected abstract void build();

    /** 이 값이 바뀌면 버튼을 다시 만든다 */
    protected String layoutKey() {
        return "";
    }

    private String lastKey = null;

    @Override
    protected void containerTick() {
        super.containerTick();
        if (seenVersion != ClientUi.version()) {
            seenVersion = ClientUi.version();
            String k = layoutKey();
            if (!k.equals(lastKey)) {
                lastKey = k;
                rebuild();
            }
            onState();
        }
    }

    /** 새 상태를 받았을 때 */
    protected void onState() {}

    protected UiButton button(String label, int x, int y, int bw, int bh, UiButton.Style style, Runnable r) {
        return addRenderableWidget(UiButton.of(leftPos + x, topPos + y, bw, bh, label, style, r));
    }

    protected EditBox box(int x, int y, int bw, String hint, String value, int max) {
        EditBox b = addRenderableWidget(new EditBox(this.font, leftPos + x, topPos + y, bw, 14, Component.literal(hint)));
        b.setMaxLength(max);
        b.setValue(value == null ? "" : value);
        b.setHint(Component.literal(hint));
        boxes.add(b);
        return b;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        for (EditBox b : boxes) {
            if (b.isFocused() && !event.isEscape()) {
                b.keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    /** "1,234" "1만" 같은 입력을 숫자로 */
    public static long parse(String s) {
        if (s == null) return 0;
        String t = s.trim().replace(",", "").replace(" ", "");
        long mul = 1;
        if (t.endsWith("만")) {
            mul = 10_000;
            t = t.substring(0, t.length() - 1);
        } else if (t.endsWith("천")) {
            mul = 1_000;
            t = t.substring(0, t.length() - 1);
        }
        try {
            return Long.parseLong(t) * mul;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String fmt(long n) {
        return String.format("%,d", n);
    }

    // ───────── 공통 그림 ─────────
    /** 라스베가스 판: 짙은 자주 바탕 + 금색 테두리 + 위쪽 네온 줄 */
    protected void vegasPanel(GuiGraphicsExtractor g, int x, int y, int pw, int ph) {
        UiKit.dropShadow(g, x, y, pw, ph);
        UiKit.round(g, x, y, pw, ph, 3, 0xFF0B0A0D);
        UiKit.roundGradient(g, x + 1, y + 1, pw - 2, ph - 2, 3, 0xFF3A1F33, 0xFF1C1821);
        UiKit.outline(g, x + 2, y + 2, pw - 4, ph - 4, GOLD_DARK);
        UiKit.outline(g, x + 3, y + 3, pw - 6, ph - 6, 0x66E9B949);
    }

    /** 금색 머리판 */
    protected void header(GuiGraphicsExtractor g, int x, int y, int hw, String text) {
        UiKit.round(g, x, y, hw, 14, 2, GOLD_DARK);
        g.fillGradient(x + 1, y + 1, x + hw - 1, y + 13, 0xFFF8DD85, 0xFFC99A2E);
        UiKit.center(g, text, x + hw / 2, y + 3, 0xFF2A1D03);
    }

    /** 플레이어 가방 받침 */
    protected void tray(GuiGraphicsExtractor g, int x, int y) {
        UiKit.round(g, x - 4, y - 4, 170, 84, 2, 0xFF0B0A0D);
        UiKit.round(g, x - 3, y - 3, 168, 82, 2, FELT2);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
    }

    /** 아래 안내 줄 */
    protected void message(GuiGraphicsExtractor g, int x, int y, int mw) {
        CompoundTag t = st();
        String m = t.getStringOr("msg", "");
        if (m.isEmpty()) return;
        int mc = t.getIntOr("msg_color", 0);
        int c = mc == 1 ? 0xFFFF7A7A : mc == 2 ? 0xFFC9C0B3 : 0xFF8CF0B0;
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(m), mw);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), x, y + i * 10, c, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        this.extractTooltip(g, mouseX, mouseY);
    }
}
