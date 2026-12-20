package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.BlackjackMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** 블랙잭 화면: 위에 딜러 카드, 아래 내 손패(스플릿하면 2개), 버튼 히트·스탠드·더블·스플릿 */
public class BlackjackScreen extends CasinoScreen<BlackjackMenu> {
    private boolean big;
    private int seenRound = -1;
    private int seenPhase = -1;
    private final DealAnim dealFx = new DealAnim();

    public BlackjackScreen(BlackjackMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 214);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return big + "|" + t.getIntOr("phase", 0) + "|" + t.getLongOr("pending", 0L) + "|" + t.getBooleanOr("can_double", false) + "|"
                + t.getBooleanOr("can_split", false) + "|" + t.getIntOr("active", 0) + "|" + t.getLongOr("max", 0L) + "|"
                + t.getBooleanOr("dealer_here", true) + "|" + t.getLongOr("last_bet", 0L);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int phase = t.getIntOr("phase", 0);
        if (!t.getBooleanOr("dealer_here", true)) {
            button("딜러 부르기", 100, 184, 100, 22, UiButton.GOLD, () -> send(BlackjackMenu.A_CALL));
            return;
        }
        if (phase == 1) {
            button("히트", 10, 184, 66, 22, UiButton.GREEN, () -> send(BlackjackMenu.A_HIT));
            button("스탠드", 80, 184, 66, 22, UiButton.RED, () -> send(BlackjackMenu.A_STAND));
            UiButton dbl = button("더블", 150, 184, 66, 22, UiButton.GOLD, () -> send(BlackjackMenu.A_DOUBLE));
            dbl.active = t.getBooleanOr("can_double", false);
            UiButton sp = button("스플릿", 220, 184, 70, 22, UiButton.BLUE, () -> send(BlackjackMenu.A_SPLIT));
            sp.active = t.getBooleanOr("can_split", false);
            return;
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF22262A, 0xFF6B2FA3};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFE9B949, 0xFFFFFFFF};
        long max = t.getLongOr("max", 500L), pending = t.getLongOr("pending", 0L);
        long[] units = big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : BlackjackMenu.UNITS;
        if (big) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), 10 + i * 26, 184, 24, 22, UiButton.chip(colors[i], text[i]), () -> send(BlackjackMenu.A_ADD, u, ""));
            chip.active = pending + u <= max;
        }
        UiButton tg = button(big ? "기본" : "큰칩", 114, 184, 24, 22, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", 140, 184, 26, 22, UiButton.allIn(), () -> send(BlackjackMenu.A_ADD, com.snolred.cobblecasino.game.Wager.ALL_IN, ""));
        allChip.active = pending < max;
        allChip.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("가진 칩을 몽땅 판돈에 (한 판 최대까지)")));
        UiButton clear = button("거두기", 168, 184, 26, 22, UiButton.DARK, () -> send(BlackjackMenu.A_CLEAR));
        clear.active = pending > 0;
        long last = t.getLongOr("last_bet", 0L);
        UiButton deal = button(pending > 0 ? "딜 · " + fmt(pending) : last > 0 ? "같은 판돈 딜" : "딜", 196, 184, 94, 22, UiButton.RED,
                () -> send(BlackjackMenu.A_DEAL));
        deal.active = pending > 0 || last > 0;
        button("딜러 보내기", 220, 22, 70, 12, UiButton.FLAT_DARK, () -> send(BlackjackMenu.A_DISMISS));
    }

    @Override
    protected void onState() {
        CompoundTag t = st();
        int round = t.getIntOr("round", 0), phase = t.getIntOr("phase", 0);
        if (round != seenRound && seenRound >= 0) dealFx.reset();
        if (seenRound >= 0 && (round != seenRound || phase != seenPhase)) {
            if (phase == 2) {
                long pay = t.getLongOr("payout", 0L);
                long bet = 0;
                for (var e : t.getListOrEmpty("hands")) if (e instanceof CompoundTag h) bet += h.getLongOr("bet", 0L);
                if (pay > bet) ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.5F);
                else if (pay > 0) ClientFx.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
                else ClientFx.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
            } else ClientFx.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F);
        }
        seenRound = round;
        seenPhase = phase;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♦ 블랙잭 · BLACKJACK PAYS 3 TO 2 ♦");
        UiKit.round(g, x + 8, y + 36, w - 16, 142, 40, 0xFF0B0A0D);
        UiKit.round(g, x + 9, y + 37, w - 18, 140, 40, 0xFF0F5A32);
        UiKit.outline(g, x + 12, y + 40, w - 24, 134, 0x558A6A1E);
        // 카드 통 (슈)
        UiKit.round(g, x + w - 50, y + 42, 30, 36, 3, 0xFF0B0A0D);
        UiKit.round(g, x + w - 49, y + 43, 28, 34, 3, 0xFF3A2410);
        CardArt.card(g, x + w - 46, y + 44, -1);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int phase = t.getIntOr("phase", 0);
        UiKit.center(g, "딜러는 17 이상에서 멈춰요 · 보험 없음", w / 2, 44, 0xFF8FCFA6);
        int[] dealer = t.getIntArray("dealer").orElse(new int[0]);
        int dx = w / 2 - 48;
        int shoeX = w - 46, shoeY = 44;
        for (int i = 0; i < dealer.length; i++) dealFx.draw(g, "d" + i, dealer[i], dx + i * 24, 56, shoeX, shoeY, false);
        if (dealer.length > 0) UiKit.text(g, "딜러 " + t.getIntOr("dealer_total", 0) + (phase == 1 ? "+?" : ""), dx + dealer.length * 24 + 6, 66, CREAM);
        var hands = t.getListOrEmpty("hands");
        int active = t.getIntOr("active", 0);
        int n = hands.size();
        for (int hi = 0; hi < n; hi++) {
            if (!(hands.get(hi) instanceof CompoundTag hd)) continue;
            int[] cards = hd.getIntArray("cards").orElse(new int[0]);
            int cx = n == 1 ? w / 2 - 40 : 30 + hi * 140;
            for (int i = 0; i < cards.length; i++) dealFx.draw(g, "h" + hi + "_" + i, cards[i], cx + i * 16, 112 - i * 2, shoeX, shoeY, false);
            int total = hd.getIntOr("total", 0);
            String tl = (hd.getBooleanOr("soft", false) && total <= 21 ? "소프트 " : "") + total + (total > 21 ? " 버스트" : "");
            int col = total > 21 ? 0xFFFF7A7A : total == 21 ? 0xFFFFE9A8 : CREAM;
            // 합계 · 판돈 · (차례 또는 결과)를 한 줄에. 아래 안내 줄과 겹치지 않게
            String head = tl + " · " + fmt(hd.getLongOr("bet", 0L)) + "칩";
            UiKit.text(g, head, cx, 144, col);
            int ex = cx + font.width(head) + 4;
            if (phase == 1 && hi == active && n > 1) UiKit.text(g, "▲ 차례", ex, 144, 0xFFFF7FBF);
            if (phase == 2) {
                double m = hd.getDoubleOr("mult", 0D);
                String r = m >= 2.5 ? "블랙잭!" : m >= 2 ? "승" : m >= 1 ? "무승부" : "패";
                UiKit.text(g, r, ex, 144, m >= 2 ? 0xFF8CF0B0 : m >= 1 ? 0xFFC9C0B3 : 0xFFFF7A7A);
            }
        }
        dealFx.prime();
        if (phase == 0 && n == 0) UiKit.center(g, "칩을 올리고 딜을 누르세요", w / 2, 120, 0xFFC9C0B3);
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L);
        UiKit.text(g, "칩 " + fmt(clean + dirty) + " · 판돈 " + fmt(t.getLongOr("pending", 0L)) + " · 최대 " + fmt(t.getLongOr("max", 0L)), 12, 24, 0xFFFFC34D);
        String house = t.getStringOr("house", "");
        if (!house.isEmpty()) UiKit.right(g, house + " 님 하우스", w - 12, 168, 0xFFFFE9A8);
        else UiKit.right(g, "슈 " + t.getIntOr("shoe", 0) + "장", w - 16, 168, 0xFF8FCFA6);
        message(g, 16, 157, w - 110);
    }
}
