package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.bank.Chips;
import java.time.LocalDateTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * 화면 왼쪽 위 작은 정보판.
 * 1줄: 실제 날짜·요일·시각 (내 컴퓨터 시계 — 주간 복권 추첨·경품 한정 재고가 이 시계의 일요일 0시 기준)
 * 2줄: 게임 날짜·시각 (오버월드 시계 — 대출 기한·이자·주간 캐시백이 이 날짜 기준)
 * 3줄: 손에 든 칩 (가방 안 칩 합, 더러운 칩 따로) · 4줄: 계좌 잔액 (계좌가 있을 때)
 *
 * 렉 방지: 글자는 1초(20틱)에 한 번만 새로 만들고, 매 프레임엔 만들어 둔 글자만 그린다.
 * 계좌 잔액은 서버가 바뀔 때만 보내 준다 (CasinoNet.Hud).
 * F1(화면 숨김)·F3(디버그 화면) 때는 안 그린다.
 */
@EventBusSubscriber(modid = CobbleCasino.MODID, value = Dist.CLIENT)
public final class CasinoHud {
    private CasinoHud() {}

    private static final String[] DOW = {"월", "화", "수", "목", "금", "토", "일"};
    private static final int CHIP_GOLD = 0xFFF2C14E;

    // 서버가 보내 준 계좌 정보
    private static boolean hasAccount;
    private static long balance;
    private static boolean dirtyInfo = true;

    // 1초마다 다시 만드는 글자
    private static long lastBuild = Long.MIN_VALUE;
    private static String line1 = "", line2 = "", line3 = "", line3b = "", line4 = "";
    private static int panelW = 0;
    private static boolean night;

    /** 서버 → 클라이언트 (CasinoNet.Hud) */
    public static void receive(boolean has, long bal) {
        hasAccount = has;
        balance = bal;
        dirtyInfo = true;
    }

    @SubscribeEvent
    static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(CobbleCasino.id("info_hud"), (g, dt) -> draw(g));
    }

    private static void rebuild(Minecraft mc) {
        LocalDateTime now = LocalDateTime.now();
        int h = now.getHour();
        line1 = now.getMonthValue() + "월 " + now.getDayOfMonth() + "일 (" + DOW[now.getDayOfWeek().getValue() - 1] + ") "
                + (h < 12 ? "오전 " : "오후 ") + (h % 12 == 0 ? 12 : h % 12) + ":" + two(now.getMinute());

        long ticks = mc.level.getOverworldClockTime();
        long day = Math.floorDiv(ticks, 24000L) + 1;
        long inDay = Math.floorMod(ticks, 24000L);
        int gh = (int) ((inDay / 1000 + 6) % 24);
        int gm = (int) (inDay % 1000 * 60 / 1000);
        night = inDay >= 12542 && inDay < 23460;
        line2 = "게임 " + CasinoScreen.fmt(day) + "일째 · " + two(gh) + ":" + two(gm) + (night ? " 밤" : " 낮");

        long clean = Chips.cleanOn(mc.player), dirty = Chips.dirtyOn(mc.player);
        line3 = "칩 " + CasinoScreen.fmt(clean);
        line3b = dirty > 0 ? "  더러운 칩 " + CasinoScreen.fmt(dirty) : "";
        line4 = hasAccount ? "계좌 " + CasinoScreen.fmt(balance) + "칩" : "";

        var f = mc.font;
        int wMax = Math.max(f.width(line1), f.width(line2));
        wMax = Math.max(wMax, 9 + f.width(line3) + f.width(line3b));
        if (!line4.isEmpty()) wMax = Math.max(wMax, 9 + f.width(line4));
        panelW = wMax + 10;
        dirtyInfo = false;
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (mc.gui.hud.isHidden()) return; // F1
        if (mc.debugEntries.isOverlayVisible()) return;

        long tick = mc.player.tickCount;
        if (dirtyInfo || tick - lastBuild >= 20 || tick < lastBuild) {
            lastBuild = tick;
            rebuild(mc);
        }

        var f = mc.font;
        int x = 4, y = 4, lh = 11;
        int lines = line4.isEmpty() ? 3 : 4;
        int ph = 6 + lines * lh - 2;
        // 판: 반투명 검정 + 금색 왼쪽 띠
        UiKit.round(g, x, y, panelW, ph, 2, 0x88101216);
        g.fill(x, y + 2, x + 1, y + ph - 2, 0xCCE9B949);

        int tx = x + 5, ty = y + 4;
        g.text(f, Component.literal(line1), tx, ty, 0xFFFFFFFF, true);
        ty += lh;
        g.text(f, Component.literal(line2), tx, ty, night ? 0xFFB7C4FF : 0xFFFFE9A8, true);
        ty += lh;
        chip(g, tx, ty, CHIP_GOLD);
        g.text(f, Component.literal(line3), tx + 9, ty, 0xFFF8DD85, true);
        if (!line3b.isEmpty()) g.text(f, Component.literal(line3b), tx + 9 + f.width(line3), ty, 0xFFFF8A8A, true);
        if (!line4.isEmpty()) {
            ty += lh;
            chip(g, tx, ty, 0xFF22A35A);
            g.text(f, Component.literal(line4), tx + 9, ty, 0xFFA8F0C4, true);
        }
    }

    /** 작은 칩 모양 (7x7) */
    private static void chip(GuiGraphicsExtractor g, int x, int y, int c) {
        UiKit.circle(g, x, y, 7, 0xFF101216);
        UiKit.circle(g, x + 1, y + 1, 5, c);
        g.fill(x + 3, y + 1, x + 4, y + 2, 0xFFFFFFFF);
        g.fill(x + 3, y + 5, x + 4, y + 6, 0xFFFFFFFF);
        g.fill(x + 1, y + 3, x + 2, y + 4, 0xFFFFFFFF);
        g.fill(x + 5, y + 3, x + 6, y + 4, 0xFFFFFFFF);
    }
}
