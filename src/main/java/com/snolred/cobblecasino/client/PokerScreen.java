package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.PokerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** 텍사스 홀덤 화면: 타원 테이블, 자리 4개, 가운데 공용 카드 5장과 팟, 아래 폴드·콜·레이즈·올인 */
public class PokerScreen extends CasinoScreen<PokerMenu> {
    private static final int[][] SEAT_POS = {{120, 150}, {14, 86}, {120, 24}, {228, 86}};
    private static final String[] PHASE = {"사람을 기다리는 중", "프리플랍", "플랍", "턴", "리버", "쇼다운"};
    private String raiseText = "";
    private EditBox raiseBox;
    private int seenHand = -1, seenPhase = -1;
    private final DealAnim dealFx = new DealAnim();

    public PokerScreen(PokerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 330, 240);
    }

    private CompoundTag seat(int i) {
        var l = st().getListOrEmpty("seats");
        return i < l.size() && l.get(i) instanceof CompoundTag c ? c : new CompoundTag();
    }

    private boolean myTurn() {
        int me = st().getIntOr("me", -1);
        return me >= 0 && seat(me).getBooleanOr("turn", false);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getIntOr("me", -1) + "|" + myTurn() + "|" + t.getLongOr("to_call", 0L) + "|" + t.getLongOr("min_raise", 0L) + "|" + t.getIntOr("phase", 0);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int me = t.getIntOr("me", -1);
        int y = 212;
        if (me < 0) {
            button("앉기", 10, y, 70, 22, UiButton.GREEN, () -> send(PokerMenu.A_SIT));
            if (t.getIntOr("phase", 0) == 0) button("블랙잭 딜러 부르기", 220, y, 100, 22, UiButton.FLAT_DARK, () -> send(PokerMenu.A_DEALER));
            return;
        }
        button("일어나기", 10, y, 52, 22, UiButton.DARK, () -> send(PokerMenu.A_STAND));
        if (!myTurn()) return;
        long call = t.getLongOr("to_call", 0L);
        button("폴드", 66, y, 46, 22, UiButton.RED, () -> send(PokerMenu.A_FOLD));
        button(call > 0 ? "콜 " + fmt(call) : "체크", 116, y, 58, 22, UiButton.GREEN, () -> send(PokerMenu.A_CALL));
        if (raiseText.isEmpty()) raiseText = String.valueOf(t.getLongOr("min_raise", 0L));
        raiseBox = box(178, y + 4, 52, "얼마까지", raiseText, 9);
        raiseBox.setResponder(s -> raiseText = s);
        button("레이즈", 232, y, 44, 22, UiButton.GOLD, () -> send(PokerMenu.A_RAISE, parse(raiseText), ""));
        button("올인", 280, y, 40, 22, UiButton.ORANGE, () -> send(PokerMenu.A_ALLIN));
    }

    @Override
    protected void onState() {
        CompoundTag t = st();
        int hand = t.getIntOr("hand_id", 0), phase = t.getIntOr("phase", 0);
        if (hand != seenHand && seenHand >= 0) dealFx.reset();
        if (seenHand >= 0 && (hand != seenHand || phase != seenPhase)) {
            if (phase == 5) ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.3F);
            else if (phase > 0) ClientFx.sound(SoundEvents.BOOK_PAGE_TURN, 1.2F);
            raiseText = "";
        }
        if (myTurn() && seenPhase >= 0 && !layoutKey().equals(lastTurnKey)) ClientFx.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6F);
        lastTurnKey = layoutKey();
        seenHand = hand;
        seenPhase = phase;
    }

    private String lastTurnKey = "";

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "♦ 텍사스 홀덤 · NO LIMIT ♦");
        UiKit.round(g, x + 46, y + 52, 238, 96, 46, 0xFF3A2410);
        UiKit.round(g, x + 50, y + 56, 230, 88, 42, 0xFF6B3F1D);
        UiKit.round(g, x + 56, y + 62, 218, 76, 36, 0xFF0F5A32);
        for (int i = 0; i < 4; i++) {
            int sx = x + SEAT_POS[i][0], sy = y + SEAT_POS[i][1];
            boolean turn = seat(i).getBooleanOr("turn", false);
            UiKit.round(g, sx, sy, 90, 42, 3, turn ? 0xFFFF7FBF : 0xFF0B0A0D);
            UiKit.round(g, sx + 1, sy + 1, 88, 40, 3, FELT2);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int phase = t.getIntOr("phase", 0), me = t.getIntOr("me", -1);
        int[] board = t.getIntArray("board").orElse(new int[0]);
        int bx = 165 - 5 * 24 / 2;
        for (int i = 0; i < 5; i++) {
            if (i < board.length) dealFx.draw(g, "b" + i, board[i], bx + i * 24, 70, 165 - CardArt.W / 2, 54, false);
            else UiKit.outline(g, bx + i * 24, 70, CardArt.W, CardArt.H, 0x55FFFFFF);
        }
        UiKit.center(g, "팟 " + fmt(t.getLongOr("pot", 0L)) + " · " + PHASE[Math.max(0, Math.min(5, phase))], 165, 106, 0xFFFFE9A8);
        int secs = t.getIntOr("secs", -1);
        if (secs >= 0 && phase >= 1 && phase <= 4) UiKit.center(g, "⏱ " + secs + "초", 165, 118, 0xFFFF7FBF);
        for (int i = 0; i < 4; i++) {
            CompoundTag s = seat(i);
            int sx = SEAT_POS[i][0], sy = SEAT_POS[i][1];
            if (!s.contains("name")) {
                UiKit.center(g, "빈 자리", sx + 45, sy + 17, 0xFF6F6577);
                continue;
            }
            boolean folded = s.getBooleanOr("folded", false);
            int nc = i == me ? 0xFF9EE7F0 : folded ? 0xFF6F6577 : CREAM;
            UiKit.text(g, (s.getBooleanOr("button", false) ? "[D] " : "") + s.getStringOr("name", "?"), sx + 4, sy + 3, nc);
            UiKit.text(g, fmt(s.getLongOr("chips", 0L)) + "칩", sx + 4, sy + 13, 0xFFFFC34D);
            long st = s.getLongOr("street", 0L);
            String tag = folded ? "폴드" : s.getBooleanOr("allin", false) ? "올인" : st > 0 ? "베팅 " + fmt(st) : "";
            long won = s.getLongOr("won", 0L);
            if (phase == 5 && won > 0) tag = "+" + fmt(won);
            UiKit.text(g, tag, sx + 4, sy + 24, won > 0 && phase == 5 ? 0xFF8CF0B0 : 0xFFC9C0B3);
            int[] hole = s.getIntArray("hole").orElse(new int[0]);
            for (int k = 0; k < hole.length; k++) dealFx.draw(g, "s" + i + "_" + k, folded ? -1 : hole[k], sx + 54 + k * 16, sy + 4, 158, 54, true);
            String hn = s.getStringOr("hand", "");
            if (!hn.isEmpty()) UiKit.text(g, hn, sx + 4, sy + 33, 0xFFFFE9A8);
        }
        dealFx.prime();
        String my = t.getStringOr("my_hand", "");
        if (me >= 0 && !my.isEmpty() && phase >= 2) UiKit.text(g, "내 패", 12, 160, 0xFFC9C0B3);
            UiKit.text(g, my, 12, 171, 0xFFFFE9A8);
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L);
        UiKit.text(g, "칩 " + fmt(clean + dirty), 12, 22, 0xFFFFC34D);
        UiKit.text(g, "BB " + fmt(t.getLongOr("bb", 0L)), 12, 32, 0xFFC9C0B3);
        String res = t.getStringOr("result", "");
        boolean blink = (Util.getMillis() / 400) % 2 == 0;
        if (!res.isEmpty() && (phase == 5 || phase == 0)) UiKit.text(g, font.width(res) > w - 24 ? font.plainSubstrByWidth(res, w - 30) + "…" : res, 12, 198, blink ? 0xFF8CF0B0 : 0xFFFFE9A8);
        else message(g, 12, 192, w - 24);
    }
}
