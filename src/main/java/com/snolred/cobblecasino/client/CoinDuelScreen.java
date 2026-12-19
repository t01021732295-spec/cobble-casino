package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.CoinDuelMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 동전 결투 화면: 근처 사람 고르기, 앞·뒤, 금액, 신청 / 받은 신청 수락·거절, 동전 던지기 연출 */
public class CoinDuelScreen extends CasinoScreen<CoinDuelMenu> {
    private static final long FLIP_MS = 1800;
    private String target = "";
    private boolean heads = true;
    private String amountText = "100";
    private int seenFlip = -1;
    private long animStart = -1;

    public CoinDuelScreen(CoinDuelMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 260, 200);
    }

    private boolean flipping() {
        return animStart >= 0 && Util.getMillis() - animStart < FLIP_MS;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return target + "|" + heads + "|" + t.getListOrEmpty("near") + "|" + t.getStringOr("in_from", "") + "|" + t.getStringOr("out_to", "");
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        var near = t.getListOrEmpty("near");
        int shown = 0;
        for (Tag e : near) {
            String n = e.asString().orElse("");
            if (n.isEmpty() || shown >= 4) continue;
            UiButton b = button(n, 14 + (shown % 2) * 76, 36 + (shown / 2) * 20, 72, 16, UiButton.DARK, () -> {
                target = n;
                rebuild();
            });
            b.setSelected(n.equals(target));
            shown++;
        }
        UiButton h = button("앞면", 172, 36, 36, 16, UiButton.GOLD, () -> {
            heads = true;
            rebuild();
        });
        h.setSelected(heads);
        UiButton tl = button("뒷면", 212, 36, 36, 16, UiButton.STEEL, () -> {
            heads = false;
            rebuild();
        });
        tl.setSelected(!heads);
        EditBox ab = box(172, 58, 76, "금액", amountText, 9);
        ab.setResponder(s -> amountText = s);
        UiButton go = button("신청하기", 172, 78, 76, 18, UiButton.RED,
                () -> send(CoinDuelMenu.A_PROPOSE, parse(amountText), (heads ? "H:" : "T:") + target));
        go.active = !target.isEmpty() && t.getStringOr("out_to", "").isEmpty();
        if (!t.getStringOr("in_from", "").isEmpty()) {
            button("수락", 150, 126, 46, 18, UiButton.GREEN, () -> send(CoinDuelMenu.A_ACCEPT));
            button("거절", 200, 126, 46, 18, UiButton.DARK, () -> send(CoinDuelMenu.A_DENY));
        }
    }

    @Override
    protected void onState() {
        int f = st().getIntOr("flip", -1);
        if (seenFlip == -1 && f >= 0 && animStart < 0) {
            seenFlip = f;
            return;
        }
        if (f >= 0 && f != seenFlip) {
            seenFlip = f;
            animStart = Util.getMillis();
            ClientFx.sound(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1.8F);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♦ 동전 결투 · 1대1 ♦");
        UiKit.round(g, x + 10, y + 104, w - 20, 46, 3, FELT2);
        UiKit.round(g, x + 10, y + 154, w - 20, 40, 3, 0xFF0F5A32);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.text(g, "근처 사람 (16칸)", 14, 24, 0xFFC9C0B3);
        if (t.getListOrEmpty("near").isEmpty()) UiKit.text(g, "근처에 아무도 없어요", 14, 40, 0xFF6F6577);
        UiKit.text(g, "내 칩 " + fmt(t.getLongOr("chips", 0L)), 172, 24, 0xFFFFC34D);
        String in = t.getStringOr("in_from", "");
        String out = t.getStringOr("out_to", "");
        if (!in.isEmpty()) {
            UiKit.text(g, in + " 님이 " + fmt(t.getLongOr("in_amount", 0L)) + "칩 결투 신청", 14, 110, CREAM);
            UiKit.text(g, "내 쪽: " + (t.getBooleanOr("in_heads", true) ? "앞면" : "뒷면") + " · " + t.getIntOr("in_secs", 0) + "초 남음", 14, 122, 0xFFC9C0B3);
            UiKit.text(g, "이긴 사람이 판돈의 98%", 14, 134, 0xFF9A8F84);
        } else if (!out.isEmpty()) {
            UiKit.text(g, out + " 님에게 " + fmt(t.getLongOr("out_amount", 0L)) + "칩 신청함", 14, 110, CREAM);
            UiKit.text(g, "상대가 수락하길 기다리는 중…", 14, 122, 0xFFC9C0B3);
        } else {
            message(g, 14, 112, w - 28);
        }
        // 동전
        int cx = 40, cy = 174;
        if (t.getIntOr("flip", -1) >= 0) {
            boolean busy = flipping();
            boolean face = busy ? (Util.getMillis() / 80) % 2 == 0 : t.getBooleanOr("flip_heads", true);
            int squash = busy ? (int) Math.abs(Math.sin(Util.getMillis() / 60.0) * 10) : 0;
            UiKit.round(g, cx - 14, cy - 14 + squash, 28, 28 - squash * 2, 12, face ? 0xFFE9B949 : 0xFFB9BEC4);
            if (!busy) {
                UiKit.center(g, face ? "앞" : "뒤", cx, cy - 4, 0xFF2A1D03);
                UiKit.text(g, t.getStringOr("flip_a", "") + " vs " + t.getStringOr("flip_b", ""), 64, 162, CREAM);
                UiKit.text(g, t.getStringOr("flip_winner", "") + " 님이 " + fmt(t.getLongOr("flip_pot", 0L)) + "칩!", 64, 174, 0xFFFFE9A8);
            } else UiKit.text(g, "동전이 도는 중…", 64, 168, 0xFFFFE9A8);
        } else {
            UiKit.text(g, "아직 던진 동전이 없어요", 64, 168, 0xFF8FCFA6);
        }
    }
}
