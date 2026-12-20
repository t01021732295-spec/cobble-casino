package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Gacha;
import com.snolred.cobblecasino.menu.GachaMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 뽑기 머신 화면: 유리 구 안에서 캡슐이 굴러다니고, 뽑으면 손잡이가 돌며 캡슐이 통로로 떨어져 등급 색으로 터진다.
 * 10회는 결과가 한 칸씩 차례로 열린다. 아래 막대는 전설 보장까지 남은 횟수.
 */
public class GachaScreen extends CasinoScreen<GachaMenu> {
    private static final long CRANK = 1100, STEP = 280;
    private static final int[] CAPS = {0xFFFF4FA3, 0xFF5FE0D9, 0xFFE9B949, 0xFF2ECC71, 0xFF8E7CC3, 0xFFC8243A};
    private int seenPull = -1;
    private long pullMs = -1;
    private int revealedSounds;

    public GachaScreen(GachaMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 226);
    }

    private List<CompoundTag> results() {
        List<CompoundTag> out = new ArrayList<>();
        for (Tag tg : st().getListOrEmpty("results")) if (tg instanceof CompoundTag c) out.add(c);
        return out;
    }

    private boolean busy() {
        return pullMs >= 0 && Util.getMillis() - pullMs < CRANK + STEP * results().size();
    }

    @Override
    protected String layoutKey() {
        return st().getLongOr("clean", 0L) >= Gacha.PRICE * 10 ? "10" : st().getLongOr("clean", 0L) >= Gacha.PRICE ? "1" : "0";
    }

    @Override
    protected void build() {
        long clean = st().getLongOr("clean", 0L);
        UiButton one = button("1회 · " + Gacha.PRICE + "칩", 10, 178, 70, 20, UiButton.DARK, () -> {
            if (!busy()) send(GachaMenu.A_PULL, 1, "");
        });
        one.active = clean >= Gacha.PRICE;
        UiButton ten = button("10회 · " + fmt(Gacha.PRICE * 10) + "칩", 84, 178, 82, 20, UiButton.GOLD, () -> {
            if (!busy()) send(GachaMenu.A_PULL, 10, "");
        });
        ten.active = clean >= Gacha.PRICE * 10;
    }

    @Override
    protected void onState() {
        int p = st().getIntOr("pull", 0);
        if (seenPull >= 0 && p != seenPull) {
            pullMs = Util.getMillis();
            revealedSounds = 0;
            ClientFx.sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.7F);
        }
        seenPull = p;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (pullMs < 0) return;
        long el = Util.getMillis() - pullMs;
        if (el < CRANK && (el / 180) % 2 == 0 && el % 180 < 50) ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.8F);
        List<CompoundTag> rs = results();
        int shown = (int) Math.max(0, Math.min(rs.size(), (el - CRANK) / STEP + 1));
        while (revealedSounds < shown) {
            int grade = rs.get(revealedSounds).getIntOr("grade", 3);
            ClientFx.sound(grade == 0 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : grade == 1 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_PICKUP,
                    grade <= 1 ? 1.0F : 1.3F);
            revealedSounds++;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♥ 경품 뽑기 · CAPSULE ♥");
        long now = Util.getMillis();
        long el = pullMs < 0 ? 99999 : now - pullMs;
        boolean cranking = el < CRANK;
        // 머신 몸통
        int mx = x + 20, my = y + 26;
        UiKit.round(g, mx + 10, my + 90, 100, 40, 3, 0xFFC8243A); // 아래 '전설 보장' 글자·막대와 겹치지 않게 낮춤
        UiKit.outline(g, mx + 12, my + 92, 96, 36, 0xFFFFE9A8);
        // 유리 구
        UiKit.circle(g, mx + 8, my - 2, 104, 0xFFE9D9A6);
        UiKit.circle(g, mx + 10, my, 100, 0xFF2A1030);
        double shake = cranking ? 3 : 0.6;
        for (int i = 0; i < 18; i++) {
            double a = i * 0.9 + now / (cranking ? 120.0 : 900.0) * (i % 2 == 0 ? 1 : -1);
            double r = 14 + (i * 13 % 30);
            int cx = mx + 60 + (int) (Math.cos(a) * r) - 7, cy = my + 54 + (int) (Math.sin(a) * r * 0.6 + Math.sin(now / 90.0 + i) * shake) - 7 + (int) (r * 0.3);
            Sprites.capsule(g, cx, cy, 14, CAPS[i % CAPS.length], false);
        }
        UiKit.circle(g, mx + 24, my + 12, 20, 0x33FFFFFF);
        // 손잡이: 뽑을 때 돈다
        double ang = cranking ? el / CRANK * Math.PI * 4 : 0;
        int hx = mx + 54, hy = my + 112;
        UiKit.circle(g, hx - 10, hy - 10, 20, 0xFFE9B949);
        int ex = hx + (int) (Math.cos(ang) * 9), ey = hy + (int) (Math.sin(ang) * 9);
        g.fill(Math.min(hx, ex) - 1, Math.min(hy, ey) - 1, Math.max(hx, ex) + 2, Math.max(hy, ey) + 2, 0xFF6B4A0A);
        UiKit.circle(g, ex - 3, ey - 3, 7, 0xFFFFFFFF);
        // 배출구 + 떨어지는 캡슐
        g.fill(mx + 86, my + 108, mx + 104, my + 126, 0xFF0B0A0D);
        List<CompoundTag> rs = results();
        if (pullMs >= 0 && !rs.isEmpty()) {
            int grade = rs.get(0).getIntOr("grade", 3);
            if (el < CRANK) {
                double p = Math.max(0, (el - CRANK * 0.5) / (CRANK * 0.5));
                Sprites.capsule(g, mx + 88, my + 90 + (int) (p * 20), 14, Gacha.GRADE_COLOR[grade], false);
            } else if (el < CRANK + 500) {
                float p = (el - CRANK) / 500F;
                int r = (int) (6 + p * 30);
                for (int k = 0; k < 12; k++) {
                    double a2 = k * Math.PI / 6;
                    int fx = mx + 95 + (int) (Math.cos(a2) * r), fy = my + 117 + (int) (Math.sin(a2) * r);
                    g.fill(fx, fy, fx + 2, fy + 2, UiKit.alpha(Gacha.GRADE_COLOR[grade], (int) (255 * (1 - p))));
                }
                Sprites.capsule(g, mx + 88, my + 110, 14, Gacha.GRADE_COLOR[grade], true);
            }
        }
        // 결과 판
        UiKit.round(g, x + 150, y + 24, 142, 132, 2, 0xFF0B0A0D);
        UiKit.round(g, x + 151, y + 25, 140, 130, 2, FELT2);
        int shown = pullMs < 0 ? rs.size() : (int) Math.max(0, Math.min(rs.size(), (el - CRANK) / STEP + 1));
        for (int i = 0; i < rs.size(); i++) {
            int cx = x + 156 + (i % 5) * 27, cy = y + 30 + (i / 5) * 30;
            if (rs.size() == 1) {
                cx = x + 205;
                cy = y + 50;
            }
            int grade = rs.get(i).getIntOr("grade", 3);
            if (i < shown) {
                UiKit.round(g, cx, cy, 24, 24, 2, Gacha.GRADE_COLOR[grade]);
                UiKit.round(g, cx + 1, cy + 1, 22, 22, 2, 0xFF1C1821);
                if (grade == 0 && (now / 150) % 2 == 0) UiKit.outline(g, cx - 1, cy - 1, 26, 26, 0xFFFFE9A8);
            } else {
                Sprites.capsule(g, cx + 5, cy + 5, 14, CAPS[i % CAPS.length], false);
            }
        }
        // 보장 막대
        int pity = st().getIntOr("pity", 0);
        g.fill(x + 10, y + 169, x + 140, y + 175, 0xFF0B0A0D);
        g.fill(x + 11, y + 170, x + 11 + (int) (128 * Math.min(1.0, pity / (double) Gacha.PITY)), y + 174, 0xFFFF4FA3);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        List<CompoundTag> rs = results();
        long el = pullMs < 0 ? 99999 : Util.getMillis() - pullMs;
        int shown = pullMs < 0 ? rs.size() : (int) Math.max(0, Math.min(rs.size(), (el - CRANK) / STEP + 1));
        for (int i = 0; i < shown; i++) {
            CompoundTag r = rs.get(i);
            int cx = 156 - 150 + 150 + (i % 5) * 27, cy = 30 + (i / 5) * 30;
            if (rs.size() == 1) {
                cx = 205;
                cy = 50;
            }
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(r.getStringOr("item", "minecraft:air")));
            ItemStack s = new ItemStack(item, Math.max(1, r.getIntOr("count", 1)));
            g.item(s, cx + 4, cy + 4);
            if (s.getCount() > 1) UiKit.right(g, String.valueOf(s.getCount()), cx + 23, cy + 15, 0xFFFFFFFF);
        }
        if (rs.size() == 1 && shown == 1) {
            CompoundTag r = rs.get(0);
            int grade = r.getIntOr("grade", 3);
            UiKit.center(g, "[" + Gacha.GRADE[grade] + "]", 221, 82, Gacha.GRADE_COLOR[grade]);
            UiKit.center(g, r.getStringOr("name", "?"), 221, 94, 0xFFF4EFE6);
        } else if (rs.size() > 1 && shown == rs.size()) {
            int best = 3;
            for (CompoundTag r : rs) best = Math.min(best, r.getIntOr("grade", 3));
            UiKit.center(g, "최고 등급: " + Gacha.GRADE[best], 221, 98, Gacha.GRADE_COLOR[best]);
        } else if (rs.isEmpty()) {
            String[] lines = {"전설 0.5% · 희귀 3%", "고급 12% · 일반 84.5%", "", "전설: 샹들리에 ·", "미니 슬롯머신 ·", "경험치 병 32개"};
            for (int i = 0; i < lines.length; i++) UiKit.text(g, lines[i], 156, 32 + i * 11, 0xFFC9C0B3);
        }
        if (rs.size() > 1 && shown > 0) {
            CompoundTag last = rs.get(Math.min(shown, rs.size()) - 1);
            int grade = last.getIntOr("grade", 3);
            UiKit.center(g, last.getStringOr("name", "?"), 221, 140, Gacha.GRADE_COLOR[grade]);
        }
        int pity = t.getIntOr("pity", 0);
        UiKit.text(g, "전설 보장까지 " + pity + " / " + Gacha.PITY, 10, 159, 0xFFE6DDD0);
        UiKit.text(g, "깨끗한 칩 " + fmt(t.getLongOr("clean", 0L)), 172, 184, 0xFFC9C0B3);
        UiKit.text(g, "더러운 칩은 받지 않아요", 172, 196, 0xFF9A8F84);
        message(g, 10, 211, 280);
    }
}
