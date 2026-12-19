package com.snolred.cobblecasino.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** 슬롯머신 옆 레버: 빨간 손잡이 공 + 은색 막대. 당기면(pulled > 0) 아래로 내려간다 */
public class LeverButton extends AbstractButton {
    private final Runnable action;
    /** 0 = 올라감, 1 = 다 내려감 */
    public float pulled;

    public LeverButton(int x, int y, int w, int h, Runnable action) {
        super(x, y, w, h, Component.literal("레버 당기기"));
        this.action = action;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int cx = x + w / 2;
        // 받침
        UiKit.round(g, cx - 5, y + h - 14, 10, 14, 2, 0xFF2B2F33);
        UiKit.round(g, cx - 4, y + h - 13, 8, 12, 2, 0xFF8A9199);
        // 막대: 위(올라감) → 아래(당김)
        int top = y + 8 + Math.round((h - 30) * pulled);
        int bottom = y + h - 10;
        if (top < bottom) {
            g.fill(cx - 1, top, cx + 2, bottom, 0xFFC9CED6);
            g.fill(cx + 1, top, cx + 2, bottom, 0xFF8A9199);
        } else {
            g.fill(cx - 1, bottom, cx + 2, top + 2, 0xFFC9CED6);
        }
        // 손잡이 공
        boolean hover = this.active && isHoveredOrFocused();
        int ball = hover ? 0xFFFF4A5E : 0xFFE0213B;
        UiKit.circle(g, cx - 6, top - 8, 12, 0xFF6E0A16);
        UiKit.circle(g, cx - 5, top - 7, 10, ball);
        g.fill(cx - 3, top - 5, cx - 1, top - 3, 0xCCFFFFFF);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
