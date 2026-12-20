package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.menu.BankMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 은행 창구 화면 (코블 은행 초록 + 금색). 탭 5개: 계좌 · 카드 · 입출금 · 대출 · 분실·잠금.
 * 카드 탭의 키패드로 비밀번호를 두 번 눌러 맞추면 카드가 손에 들어온다.
 */
public class BankScreen extends CasinoScreen<BankMenu> {
    private static final int BANK = 0xFF0F7A42, BANK_DARK = 0xFF0A5A30, PAPER = 0xFFF4F1EA;
    private static final String[] TABS = {"계좌", "카드", "입출금", "대출", "분실·잠금"};
    private int tab;
    // 키패드
    private String pin = "", first = "";
    private String amountText = "", targetText = "";
    private EditBox amountBox, targetBox;

    public BankScreen(BankMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 280, 286);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return tab + "|" + t.getBooleanOr("has", false) + "|" + t.getBooleanOr("card", false) + "|" + t.getBooleanOr("card_lost", false)
                + "|" + t.getBooleanOr("card_locked", false) + "|" + t.getListOrEmpty("checks").size() + "|" + first.isEmpty()
                + "|" + t.getLongOr("loan_owed", 0L) + "|" + t.getBooleanOr("loan_extended", false) + "|" + t.getBooleanOr("can_upgrade", false);
    }

    @Override
    protected void onState() {
        // 카드가 새로 나오면 키패드를 비운다
        String m = st().getStringOr("msg", "");
        if (m.contains("발급 완료") || m.contains("비밀번호를 바꿨어요")) {
            pin = "";
            first = "";
            rebuild();
        }
    }

    private void setTab(int t) {
        tab = t;
        pin = "";
        first = "";
        rebuild();
    }

    @Override
    protected void build() {
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            UiButton b = button(TABS[i], 8 + i * 53, 22, 51, 16, tab == i ? UiButton.GOLD : UiButton.DARK, () -> setTab(k));
            b.setSelected(tab == i);
        }
        CompoundTag t = st();
        boolean has = t.getBooleanOr("has", false);
        if (!has) {
            button("계좌 열기", 90, 80, 100, 22, UiButton.GREEN, () -> send(BankMenu.A_OPEN));
            return;
        }
        switch (tab) {
            case 0 -> button("ATM 사기 (" + fmt(t.getLongOr("atm_price", 5000L)) + "칩)", 160, 118, 112, 16, UiButton.WHITE, () -> send(BankMenu.A_BUY_ATM));
            case 1 -> buildKeypad(t);
            case 2 -> buildMoney(t);
            case 3 -> buildLoan(t);
            default -> buildLost(t);
        }
        if (tab == 0 && t.getBooleanOr("can_upgrade", false)) {
            button("카드 등급 올리기", 160, 100, 112, 16, UiButton.GOLD, () -> send(BankMenu.A_UPGRADE));
        }
    }

    private void buildLoan(CompoundTag t) {
        boolean owe = t.getLongOr("loan_owed", 0L) > 0;
        amountBox = box(8, 98, 96, "금액 (예: 5000, 1만)", amountText, 12);
        amountBox.setResponder(s -> amountText = s);
        if (!owe) {
            UiButton b = button("빌리기", 108, 97, 56, 16, UiButton.GREEN, () -> send(BankMenu.A_LOAN, parse(amountText), ""));
            b.active = t.getLongOr("loan_limit", 0L) > 0;
        } else {
            button("계좌에서 갚기", 108, 97, 80, 16, UiButton.BLUE, () -> send(BankMenu.A_LOAN_REPAY, parse(amountText), ""));
            UiButton ex = button("기한 연장", 192, 97, 80, 16, UiButton.WHITE, () -> send(BankMenu.A_LOAN_EXTEND));
            ex.active = !t.getBooleanOr("loan_extended", false);
        }
    }

    private void buildKeypad(CompoundTag t) {
        boolean card = t.getBooleanOr("card", false) && !t.getBooleanOr("card_lost", false);
        int kx = 168, ky = 44;
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "정정", "0", "확인"};
        for (int i = 0; i < 12; i++) {
            String k = keys[i];
            UiButton.Style st = k.equals("정정") ? new UiButton.Style(0xFFFFE27A, 0xFFE0B12E, 0xFF6B4A0A, 0xFF2A1D03, false, UiButton.Shape.KEY)
                    : k.equals("확인") ? new UiButton.Style(0xFF4CC077, 0xFF237A3B, 0xFF0D4A28, 0xFFFFFFFF, true, UiButton.Shape.KEY) : UiButton.STEEL;
            button(k, kx + (i % 3) * 34, ky + (i / 3) * 20, 32, 18, st, () -> key(k, card));
        }
    }

    private void key(String k, boolean card) {
        if (k.equals("정정")) {
            pin = "";
            return;
        }
        if (k.equals("확인")) {
            if (pin.length() != 4) return;
            if (first.isEmpty()) {
                first = pin;
                pin = "";
                rebuild();
            } else if (first.equals(pin)) {
                send(card ? BankMenu.A_CHANGE_PIN : BankMenu.A_ISSUE_CARD, 0, pin);
                pin = "";
                first = "";
                rebuild();
            } else {
                pin = "";
                first = "";
                rebuild();
            }
            return;
        }
        if (pin.length() < 4) pin += k;
    }

    private void buildMoney(CompoundTag t) {
        button("칸에 넣은 칩·수표 입금", 8, 44, 150, 18, UiButton.GREEN, () -> send(BankMenu.A_DEPOSIT));
        amountBox = box(8, 72, 96, "금액 (예: 5000, 1만)", amountText, 12);
        amountBox.setResponder(s -> amountText = s);
        button("출금", 108, 71, 50, 16, UiButton.BLUE, () -> send(BankMenu.A_WITHDRAW, parse(amountText), ""));
        button("수표로", 162, 71, 50, 16, UiButton.WHITE, () -> send(BankMenu.A_CHECK, parse(amountText), ""));
        long[] adds = {100, 1_000, 10_000};
        String[] labels = {"+100", "+1천", "+1만"};
        for (int i = 0; i < 3; i++) {
            final long a = adds[i];
            button(labels[i], 216 + (i % 2) * 28, 64 + (i / 2) * 16, 26, 14, UiButton.chip(i == 0 ? 0xFFC8243A : i == 1 ? 0xFF22262A : 0xFF6B2FA3, 0xFFFFFFFF),
                    () -> {
                        amountText = String.valueOf(parse(amountText) + a);
                        if (amountBox != null) amountBox.setValue(amountText);
                    });
        }
        button("0", 244, 80, 26, 14, UiButton.WHITE, () -> {
            amountText = "";
            if (amountBox != null) amountBox.setValue("");
        });
        targetBox = box(8, 104, 150, "받는 사람 이름 또는 110-…", targetText, 20);
        targetBox.setResponder(s -> targetText = s);
        button("송금", 162, 103, 50, 16, UiButton.ORANGE, () -> send(BankMenu.A_TRANSFER, parse(amountText), targetText));
    }

    private void buildLost(CompoundTag t) {
        boolean card = t.getBooleanOr("card", false) && !t.getBooleanOr("card_lost", false);
        UiButton lost = button("카드 분실 신고", 8, 76, 100, 16, UiButton.RED, () -> send(BankMenu.A_REPORT_LOST));
        lost.active = card;
        UiButton unlock = button("잠금 풀기", 112, 76, 70, 16, UiButton.GREEN, () -> send(BankMenu.A_UNLOCK));
        unlock.active = card && t.getBooleanOr("card_locked", false);
        ListTag checks = t.getListOrEmpty("checks");
        for (int i = 0; i < Math.min(3, checks.size()); i++) {
            if (!(checks.get(i) instanceof CompoundTag c)) continue;
            final long serial = c.getLongOr("serial", 0L);
            button("지급 정지", 206, 98 + i * 12, 66, 11, UiButton.WHITE, () -> send(BankMenu.A_STOP_CHECK, serial, ""));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        UiKit.device(g, x, y, w, h, PAPER, 0xFFDCD6CA);
        UiKit.round(g, x + 4, y + 4, w - 8, 15, 2, BANK_DARK);
        g.fillGradient(x + 5, y + 5, x + w - 5, y + 18, 0xFF1C9458, BANK);
        UiKit.hline(g, x + 5, y + 18, w - 10, 0xFFE9B949);
        UiKit.card(g, x + 6, y + 40, w - 12, 96, 0xFFFFFFFF, 0xFFCFC7B8);
        if (tab == 1 && st().getBooleanOr("has", false)) drawCard(g, x + 14, y + 44);
        // 안내 줄 칸 (두 줄, 버튼과 겹치지 않게 패널 아래 따로)
        UiKit.round(g, x + 6, y + 139, w - 12, 23, 2, 0xFFE6E0D3);
        UiKit.round(g, x + 7, y + 140, w - 14, 21, 2, 0xFFFBF9F4);
        UiKit.round(g, x + 54, y + 164, 172, 32, 2, 0xFF8E96A3);
        UiKit.round(g, x + 55, y + 165, 170, 30, 2, 0xFFE4E8EE);
        UiKit.inventoryTray(g, x + 54, y + 198, 172, 82);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.LIGHT);
    }

    private void drawCard(GuiGraphicsExtractor g, int cx, int cy) {
        CompoundTag t = st();
        int tier = Tiers.clamp(t.getIntOr("card_tier", t.getIntOr("tier", 1)));
        boolean card = t.getBooleanOr("card", false);
        boolean lost = t.getBooleanOr("card_lost", false);
        int bg = Tiers.COLOR[tier - 1];
        UiKit.round(g, cx, cy + 2, 140, 60, 3, 0x40000000);
        UiKit.round(g, cx, cy, 140, 60, 3, UiKit.darker(bg, 0.35F));
        UiKit.roundGradient(g, cx + 1, cy + 1, 138, 58, 3, UiKit.lighter(bg, 0.1F), UiKit.darker(bg, 0.1F));
        UiKit.round(g, cx + 8, cy + 16, 16, 12, 2, 0xFFE9B949);
        g.fill(cx + 9, cy + 21, cx + 23, cy + 22, 0xFFB08A2A);
        if (!card || lost) {
            g.fill(cx + 1, cy + 1, cx + 139, cy + 59, 0x88000000);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.bold(g, "코블 은행", 10, 8, 0xFFFFFFFF);
        UiKit.right(g, "COBBLE BANK", w - 10, 8, 0xFFE9F7EE);
        boolean has = t.getBooleanOr("has", false);
        if (!has) {
            UiKit.center(g, "계좌가 없어요", w / 2, 52, UiKit.INK);
            UiKit.center(g, "계좌를 열면 카드를 받고 ATM을 쓸 수 있어요", w / 2, 64, UiKit.INK_SOFT);
        } else {
            switch (tab) {
                case 0 -> labelsAccount(g, t);
                case 1 -> labelsCard(g, t);
                case 2 -> labelsMoney(g, t);
                case 3 -> labelsLoan(g, t);
                default -> labelsLost(g, t);
            }
        }
        String m = t.getStringOr("msg", "");
        if (!m.isEmpty()) {
            int c = t.getIntOr("msg_color", 0) == 1 ? 0xFFC92A31 : 0xFF1E8A4C;
            var lines = font.split(Component.literal(m), w - 24);
            for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), 12, 142 + i * 10, c, false);
        }
    }

    private void labelsAccount(GuiGraphicsExtractor g, CompoundTag t) {
        int tier = Tiers.clamp(t.getIntOr("tier", 1));
        UiKit.text(g, t.getStringOr("name", "") + " 님 · " + Tiers.NAME[tier - 1], 12, 44, UiKit.INK_SOFT);
        UiKit.bold(g, t.getStringOr("no", ""), 12, 54, UiKit.INK);
        UiKit.big(g, fmt(t.getLongOr("balance", 0L)) + "칩", 12, 66, 2, 0xFF0F7A42);
        String perk = t.getStringOr("perk", "");
        if (!perk.isEmpty()) UiKit.text(g, font.width(perk) > 142 ? font.plainSubstrByWidth(perk, 138) + "…" : perk, 12, 98, 0xFF8A6A1E);
        UiKit.text(g, "손에 든 칩 " + fmt(t.getLongOr("clean", 0L)) + (t.getLongOr("dirty", 0L) > 0 ? " · 더러운 칩 " + fmt(t.getLongOr("dirty", 0L)) : ""), 12, 86, UiKit.INK_SOFT);
        ListTag hist = t.getListOrEmpty("history");
        UiKit.text(g, "최근 거래", 160, 44, UiKit.INK_SOFT);
        for (int i = 0; i < Math.min(t.getBooleanOr("can_upgrade", false) ? 4 : 6, hist.size()); i++) {
            Tag e = hist.get(i);
            String s = e.asString().orElse("");
            if (font.width(s) > 110) s = font.plainSubstrByWidth(s, 106) + "…";
            UiKit.text(g, s, 160, 54 + i * 10, UiKit.INK);
        }
    }

    private void labelsCard(GuiGraphicsExtractor g, CompoundTag t) {
        boolean card = t.getBooleanOr("card", false);
        boolean lost = t.getBooleanOr("card_lost", false);
        int tier = Tiers.clamp(t.getIntOr("card_tier", t.getIntOr("tier", 1)));
        int fg = Tiers.TEXT[tier - 1];
        UiKit.text(g, "코블 은행 · " + Tiers.SHORT[tier - 1], 20, 48, fg);
        UiKit.text(g, card && !lost ? BankCardItem.pretty(t.getStringOr("card_no", "")) : "0000 0000 0000 0000", 20, 78, fg);
        UiKit.text(g, t.getStringOr("name", "").toUpperCase(), 20, 90, fg);
        if (card && t.getBooleanOr("card_locked", false)) UiKit.text(g, "잠김", 128, 48, 0xFFFF5A5A);
        String title;
        if (!card || lost) title = (lost ? "재발급 (" + fmt(t.getLongOr("reissue_fee", 100L)) + "칩)" : "카드 발급") + ": 비밀번호 4자리";
        else title = "비밀번호 바꾸기";
        UiKit.text(g, title, 14, 106, UiKit.INK_SOFT);
        String dots = "●".repeat(pin.length()) + "○".repeat(4 - pin.length());
        UiKit.text(g, (first.isEmpty() ? "(1/2) " : "(2/2 다시 한 번) ") + dots, 14, 115, UiKit.INK);
    }

    private void labelsMoney(GuiGraphicsExtractor g, CompoundTag t) {
        UiKit.text(g, "잔액 " + fmt(t.getLongOr("balance", 0L)) + "칩 · 창구 출금은 한도 없음", 164, 48, UiKit.INK);
        UiKit.text(g, "수표는 " + fmt(t.getLongOr("check_min", 10000L)) + "칩부터", 8 + 4, 62, UiKit.INK_SOFT);
        int fee10 = t.getIntOr("fee_pct10", 10);
        UiKit.text(g, "송금 수수료 " + (fee10 / 10.0) + "% (보내는 쪽)", 12, 92, UiKit.INK_SOFT);
    }

    private void labelsLoan(GuiGraphicsExtractor g, CompoundTag t) {
        UiKit.text(g, "신용 " + t.getStringOr("credit_name", "") + " · 이자 " + t.getIntOr("loan_rate", 10) + "% · " + t.getIntOr("loan_days", 7) + "일", 12, 46, UiKit.INK);
        long owed = t.getLongOr("loan_owed", 0L);
        if (owed > 0) {
            UiKit.text(g, "갚을 돈", 12, 58, UiKit.INK_SOFT);
            UiKit.big(g, fmt(owed) + "칩", 12, 68, 2, 0xFFC92A31);
            long left = t.getLongOr("loan_due", 0L) - t.getLongOr("today", 0L);
            UiKit.text(g, left >= 0 ? "기한까지 " + left + "일" + (t.getBooleanOr("loan_extended", false) ? " (연장함)" : " · 한 번 연장 가능")
                    : "기한이 " + (-left) + "일 지났어요 · 입금하면 먼저 갚아져요", 12, 86, left >= 0 ? UiKit.INK_SOFT : 0xFFC92A31);
        } else {
            long lim = t.getLongOr("loan_limit", 0L);
            UiKit.text(g, lim > 0 ? "지금 빌릴 수 있는 돈 " + fmt(lim) + "칩" : "신용이 낮아 아직 빌릴 수 없어요", 12, 60, lim > 0 ? 0xFF0F7A42 : 0xFFC92A31);
            UiKit.text(g, "많이 걸고, 제때 갚으면 신용이 올라요", 12, 72, UiKit.INK_SOFT);
            UiKit.text(g, "늦으면 신용이 2칸 떨어지고 VIP 혜택이 멈춰요", 12, 84, UiKit.INK_SOFT);
        }
    }

    private void labelsLost(GuiGraphicsExtractor g, CompoundTag t) {
        boolean card = t.getBooleanOr("card", false);
        String status = !card ? "카드 없음" : t.getBooleanOr("card_lost", false) ? "분실 신고됨 · 카드 탭에서 재발급"
                : t.getBooleanOr("card_locked", false) ? "잠김 · 잠금 풀기를 누르세요" : "정상";
        UiKit.text(g, "카드 " + (card ? BankCardItem.pretty(t.getStringOr("card_no", "")) : ""), 12, 46, UiKit.INK);
        UiKit.text(g, "상태: " + status, 12, 58, UiKit.INK_SOFT);
        ListTag checks = t.getListOrEmpty("checks");
        UiKit.text(g, "아직 안 쓰인 내 수표 (지급 정지 " + fmt(t.getLongOr("stop_fee", 50L)) + "칩)", 12, 98 - 2, UiKit.INK_SOFT);
        for (int i = 0; i < Math.min(3, checks.size()); i++) {
            if (!(checks.get(i) instanceof CompoundTag c)) continue;
            UiKit.text(g, CheckItem.serialText(c.getLongOr("serial", 0L)) + " · " + fmt(c.getLongOr("amount", 0L)) + "칩", 100, 98 + i * 12 + 2, UiKit.INK);
        }
    }
}
