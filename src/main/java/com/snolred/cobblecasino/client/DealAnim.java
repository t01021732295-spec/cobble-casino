package com.snolred.cobblecasino.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

/**
 * 카드 나눠 주기 연출: 새 카드는 슈(카드 통)에서 빙글 돌며 미끄러져 와서 앞면으로 뒤집히고,
 * 뒷면이던 카드가 공개되면 그 자리에서 뒤집힌다. 한꺼번에 생긴 카드는 0.2초씩 차례로.
 */
public final class DealAnim {
    private static final long SLIDE = 280, FLIP = 170, GAP = 200;
    private final Map<String, Long> start = new HashMap<>();
    private final Map<String, Long> flipAt = new HashMap<>();
    private final Map<String, Integer> value = new HashMap<>();
    private final Set<String> sounded = new HashSet<>();
    private long nextSlot;
    private boolean primed;

    public void reset() {
        start.clear();
        flipAt.clear();
        value.clear();
        sounded.clear();
        nextSlot = 0;
    }

    /** 처음 화면을 열 때 이미 있던 카드는 연출 없이 그대로 */
    public void prime() {
        primed = true;
    }

    private long slot() {
        long now = Util.getMillis();
        long t = Math.max(now, nextSlot);
        nextSlot = t + GAP;
        return t;
    }

    /** 카드 한 장을 (x, y)에 그린다. 슈 위치 (fx, fy)에서 날아온다. faceUpOnDeal: 도착하며 뒤집힐지 */
    public void draw(GuiGraphicsExtractor g, String key, int card, int x, int y, int fx, int fy, boolean small) {
        long now = Util.getMillis();
        Long s = start.get(key);
        if (s == null) {
            s = primed ? slot() : 0L;
            start.put(key, s);
            value.put(key, card);
        } else {
            Integer old = value.get(key);
            if (old != null && old < 0 && card >= 0) flipAt.put(key, primed ? slot() : 0L);
            value.put(key, card);
        }
        long el = now - s;
        if (el < 0) return;
        if (el < SLIDE + 40 && sounded.add(key)) ClientFx.sound(SoundEvents.BOOK_PAGE_TURN, 1.4F + (key.hashCode() & 3) * 0.08F);
        float t = Math.min(1F, el / (float) SLIDE);
        float e = 1F - (1F - t) * (1F - t) * (1F - t);
        float px = fx + (x - fx) * e, py = fy + (y - fy) * e - (float) Math.sin(Math.PI * t) * 8F;
        float rot = (1F - e) * 0.9F;
        // 뒤집기: 미끄러진 뒤 앞면으로 (뒷면 카드는 그대로)
        float flip = 1F;
        boolean showFace = card >= 0;
        Long fa = flipAt.get(key);
        long flipStart = fa != null ? fa : s + SLIDE;
        if (card >= 0) {
            long fe = now - flipStart;
            if (fe < 0) {
                showFace = false;
            } else if (fe < FLIP) {
                float f = fe / (float) FLIP;
                showFace = f >= 0.5F;
                flip = Math.abs(1F - 2F * f);
                if (fa != null && !sounded.contains(key + "#f")) {
                    sounded.add(key + "#f");
                    ClientFx.sound(SoundEvents.BOOK_PAGE_TURN, 1.8F);
                }
            }
        }
        int w = small ? 15 : CardArt.W;
        g.pose().pushMatrix();
        g.pose().translate(px + w / 2F, py);
        if (rot != 0F) g.pose().rotate(rot);
        g.pose().scale(Math.max(0.05F, flip), 1F);
        int c = showFace ? card : -1;
        if (small) CardArt.small(g, -w / 2, 0, c);
        else CardArt.card(g, -w / 2, 0, c);
        g.pose().popMatrix();
    }
}
