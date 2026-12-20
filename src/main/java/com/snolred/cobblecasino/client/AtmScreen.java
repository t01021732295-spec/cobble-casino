package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.menu.AtmMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 코블 은행 ATM 화면 (ATM 디자인 그대로): 가운데 파란 화면, 양옆 버튼 4개씩, 오른쪽 숫자 키패드(취소 빨강 · 정정 노랑 · 확인 초록),
 * 카드 투입구, 아래 칩 투입구(입금 칸)와 가방.
 */
public class AtmScreen extends CasinoScreen<AtmMenu> {
    private static final int SCR_X = 54, SCR_Y = 28, SCR_W = 156, SCR_H = 102;
    private String page = "menu";
    private String entry = "";
    private String target = "";
    private String lastMsg = "";
    private int lastStage = -1;

    public AtmScreen(AtmMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 320, 268);
    }

    private int stage() {
        return st().getIntOr("stage", AtmMenu.STAGE_IDLE);
    }

    @Override
    protected String layoutKey() {
        return stage() + "|" + page + "|" + st().getListOrEmpty("others").size() + "|" + st().getListOrEmpty("checks").size() + "|" + (st().getLongOr("loan_owed", 0L) > 0);
    }

    @Override
    protected void onState() {
        int s = stage();
        if (s != lastStage) {
            lastStage = s;
            entry = "";
            if (s == AtmMenu.STAGE_MENU) go("menu");
        }
        String m = st().getStringOr("msg", "");
        if (!m.equals(lastMsg)) {
            lastMsg = m;
            if (s == AtmMenu.STAGE_MENU && !page.equals("menu") && !page.equals("transfer") && !page.equals("stop")
                    && !page.equals("balance") && !page.equals("history")) go("done");
        }
    }

    private void go(String p) {
        page = p;
        entry = "";
        rebuild();
    }

    private record Side(String label, Runnable r) {}

    private List<Side> left = new ArrayList<>(), right = new ArrayList<>();

    private void sides() {
        left = new ArrayList<>();
        right = new ArrayList<>();
        int s = stage();
        if (s != AtmMenu.STAGE_MENU) return;
        CompoundTag t = st();
        switch (page) {
            case "menu" -> {
                left.add(new Side("입금", () -> go("deposit")));
                left.add(new Side("출금", () -> go("withdraw")));
                left.add(new Side("송금", () -> go("transfer")));
                left.add(new Side("수표", () -> go("check")));
                right.add(new Side("잔액 조회", () -> go("balance")));
                right.add(new Side("거래 내역", () -> go("history")));
                right.add(new Side("대출", () -> go("loan")));
                right.add(new Side("카드 반환", () -> send(AtmMenu.A_EJECT)));
            }
            case "loan" -> {
                if (t.getLongOr("loan_owed", 0L) <= 0) {
                    for (long a : new long[]{500, 1000, 5000, 10000}) left.add(new Side(fmt(a) + "칩 빌리기", () -> send(AtmMenu.A_LOAN, a, "")));
                    right.add(new Side("입력 금액", () -> send(AtmMenu.A_LOAN, parse(entry), "")));
                    right.add(null);
                } else {
                    left.add(new Side("전액 갚기", () -> send(AtmMenu.A_LOAN_REPAY, t.getLongOr("loan_owed", 0L), "")));
                    left.add(new Side("입력 금액 갚기", () -> send(AtmMenu.A_LOAN_REPAY, parse(entry), "")));
                    right.add(new Side("기한 연장", () -> send(AtmMenu.A_LOAN_EXTEND)));
                    right.add(null);
                }
                right.add(null);
                right.add(new Side("이전", () -> go("menu")));
            }
            case "deposit" -> {
                right.add(null);
                right.add(null);
                right.add(new Side("입금 확인", () -> send(AtmMenu.A_DEPOSIT)));
                right.add(new Side("이전", () -> go("menu")));
            }
            case "withdraw" -> {
                for (long a : new long[]{100, 500, 1000, 5000}) left.add(new Side(fmt(a) + "칩", () -> send(AtmMenu.A_WITHDRAW, a, "")));
                right.add(new Side("10,000칩", () -> send(AtmMenu.A_WITHDRAW, 10000, "")));
                right.add(new Side("입력 금액", () -> send(AtmMenu.A_WITHDRAW, parse(entry), "")));
                right.add(new Side("수표로", () -> go("check")));
                right.add(new Side("이전", () -> go("menu")));
            }
            case "transfer" -> {
                ListTag others = t.getListOrEmpty("others");
                for (int i = 0; i < Math.min(4, others.size()); i++) {
                    String name = others.get(i).asString().orElse("");
                    left.add(new Side(name, () -> {
                        target = name;
                        go("transfer2");
                    }));
                }
                right.add(null);
                right.add(null);
                right.add(null);
                right.add(new Side("이전", () -> go("menu")));
            }
            case "transfer2" -> {
                for (long a : new long[]{1000, 5000, 10000}) left.add(new Side(fmt(a) + "칩", () -> send(AtmMenu.A_TRANSFER, a, target)));
                left.add(new Side("입력 금액", () -> send(AtmMenu.A_TRANSFER, parse(entry), target)));
                right.add(null);
                right.add(null);
                right.add(null);
                right.add(new Side("이전", () -> go("transfer")));
            }
            case "check" -> {
                for (long a : new long[]{10_000, 50_000, 100_000}) left.add(new Side(a / 10_000 + "만 칩", () -> send(AtmMenu.A_CHECK, a, "")));
                left.add(new Side("입력 금액", () -> send(AtmMenu.A_CHECK, parse(entry), "")));
                right.add(null);
                right.add(null);
                right.add(new Side("지급 정지", () -> go("stop")));
                right.add(new Side("이전", () -> go("menu")));
            }
            case "stop" -> {
                ListTag checks = t.getListOrEmpty("checks");
                for (int i = 0; i < Math.min(4, checks.size()); i++) {
                    if (!(checks.get(i) instanceof CompoundTag c)) continue;
                    long serial = c.getLongOr("serial", 0L);
                    left.add(new Side(CheckItem.serialText(serial), () -> {
                        send(AtmMenu.A_STOP_CHECK, serial, "");
                        go("done");
                    }));
                }
                right.add(null);
                right.add(null);
                right.add(null);
                right.add(new Side("이전", () -> go("check")));
            }
            case "balance" -> {
                // 위 두 줄은 잔액을 크게 보여 주려고 비워 둔다
                left.add(null);
                left.add(null);
                left.add(null);
                left.add(new Side("비밀번호 변경", () -> go("pin")));
                right.add(null);
                right.add(null);
                right.add(new Side("명세표", () -> send(AtmMenu.A_RECEIPT)));
                right.add(new Side("이전", () -> go("menu")));
            }
            case "history" -> {
                right.add(null);
                right.add(null);
                right.add(new Side("명세표", () -> send(AtmMenu.A_RECEIPT)));
                right.add(new Side("이전", () -> go("menu")));
            }
            case "pin" -> {
                right.add(null);
                right.add(null);
                right.add(new Side("바꾸기", () -> send(AtmMenu.A_CHANGE_PIN, 0, entry)));
                right.add(new Side("이전", () -> go("menu")));
            }
            default -> { // loan, done
                right.add(null);
                right.add(null);
                right.add(new Side("명세표", () -> send(AtmMenu.A_RECEIPT)));
                right.add(new Side("처음으로", () -> go("menu")));
            }
        }
    }

    @Override
    protected void build() {
        sides();
        UiButton.Style side = new UiButton.Style(0xFFD5DAE0, 0xFF9AA2AB, 0xFF3A4048, 0xFF1D2125, false, UiButton.Shape.KEY);
        for (int i = 0; i < 4; i++) {
            Side l = i < left.size() ? left.get(i) : null;
            Side r = i < right.size() ? right.get(i) : null;
            UiButton bl = button("◀", 10, SCR_Y + 6 + i * 24, 38, 18, side, l == null ? () -> {} : l.r());
            bl.active = l != null;
            UiButton br = button("▶", 216, SCR_Y + 6 + i * 24, 38, 18, side, r == null ? () -> {} : r.r());
            br.active = r != null;
        }
        // 키패드
        int kx = 262, ky = 28;
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", ""};
        for (int i = 0; i < 12; i++) {
            String k = keys[i];
            if (k.isEmpty()) continue;
            button(k, kx + (i % 3) * 18, ky + (i / 3) * 18, 17, 16, UiButton.STEEL, () -> digit(k));
        }
        button("취소", kx, ky + 74, 17, 14, new UiButton.Style(0xFFE05A4C, 0xFFB0281C, 0xFF5E120C, 0xFFFFFFFF, true, UiButton.Shape.KEY), this::cancel);
        button("정정", kx + 18, ky + 74, 17, 14, new UiButton.Style(0xFFFFE27A, 0xFFE0B12E, 0xFF6B4A0A, 0xFF2A1D03, false, UiButton.Shape.KEY), () -> entry = "");
        button("확인", kx + 36, ky + 74, 17, 14, new UiButton.Style(0xFF4CC077, 0xFF237A3B, 0xFF0D4A28, 0xFFFFFFFF, true, UiButton.Shape.KEY), this::enter);
    }

    private void digit(String d) {
        int s = stage();
        int max = s == AtmMenu.STAGE_PIN ? 4 : page.equals("pin") ? 8 : 9;
        if (s == AtmMenu.STAGE_IDLE) return;
        if (entry.length() < max) entry += d;
    }

    private void cancel() {
        entry = "";
        if (stage() != AtmMenu.STAGE_IDLE) send(AtmMenu.A_EJECT);
    }

    private void enter() {
        if (stage() == AtmMenu.STAGE_PIN && entry.length() == 4) {
            send(AtmMenu.A_PIN, 0, entry);
            entry = "";
        } else if (stage() == AtmMenu.STAGE_MENU && page.equals("pin") && entry.length() == 8) {
            send(AtmMenu.A_CHANGE_PIN, 0, entry);
        }
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int k = event.key();
        if (k >= '0' && k <= '9') {
            digit(String.valueOf((char) k));
            return true;
        }
        if (k == 259) { // 백스페이스
            if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1);
            return true;
        }
        if (k == 257 || k == 335) { // 엔터
            enter();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        // 강철 몸체 + 초록 간판
        UiKit.device(g, x, y, w, h, 0xFFB7BEC6, 0xFF8A9199);
        UiKit.round(g, x + 4, y + 4, w - 8, 18, 2, 0xFF0A5A30);
        g.fillGradient(x + 5, y + 5, x + w - 5, y + 21, 0xFF1C9458, 0xFF0F7A42);
        // 화면 (파란 LCD)
        UiKit.screen(g, x + SCR_X, y + SCR_Y, SCR_W, SCR_H, 0xFF1D5FA8, 0xFF0C3A6B);
        // 키패드 판
        UiKit.round(g, x + 258, y + 24, 60, 98, 2, 0xFF2B2F33);
        UiKit.round(g, x + 259, y + 25, 58, 96, 2, 0xFF5F666E);
        // 카드 투입구
        boolean idle = stage() == AtmMenu.STAGE_IDLE;
        UiKit.round(g, x + 262, y + 126, 54, 28, 2, 0xFF2B2F33);
        UiKit.led(g, x + 266, y + 130, idle ? 0xFF46E07A : 0xFF2A6B44);
        // 명세표·칩 배출구 장식
        UiKit.groove(g, x + 54, y + 136, 156, 6);
        // 칩 투입구 (입금 칸)
        boolean dep = page.equals("deposit") && stage() == AtmMenu.STAGE_MENU;
        UiKit.round(g, x + 75, y + 159, 170, 26, 2, 0xFF121417);
        UiKit.round(g, x + 76, y + 160, 168, 24, 2, dep ? 0xFF1E4A2C : 0xFF2B2F33);
        UiKit.inventoryTray(g, x + 75, y + 185, 170, 80);
        UiKit.slots(g, leftPos, topPos, menu, UiKit.SlotStyle.DARK);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        UiKit.bold(g, "코블 은행 ATM", 10, 9, 0xFFFFFFFF);
        UiKit.right(g, "COBBLE BANK", w - 10, 9, 0xFFE9F7EE);
        UiKit.text(g, "카드", 270, 136, 0xFFE6EDF3);
        UiKit.text(g, "칩 투입구", 10, 168, 0xFF1D2125);
        UiKit.text(g, "깨끗한 칩·수표", 10, 178, 0xFF4A5057);
        // 옆 버튼 이름 (화면 안쪽 가장자리에)
        for (int i = 0; i < 4; i++) {
            Side l = i < left.size() ? left.get(i) : null;
            Side r = i < right.size() ? right.get(i) : null;
            int ly = SCR_Y + 11 + i * 24;
            if (l != null) UiKit.text(g, "◀ " + clip(l.label(), 66), SCR_X + 3, ly, 0xFFE8F4FF);
            if (r != null) UiKit.right(g, clip(r.label(), 66) + " ▶", SCR_X + SCR_W - 3, ly, 0xFFE8F4FF);
        }
        drawScreen(g, t);
        // 안내 줄
        String m = t.getStringOr("msg", "");
        if (!m.isEmpty()) {
            int c = t.getIntOr("msg_color", 0) == 1 ? 0xFF9A1A12 : 0xFF0F5A30;
            var lines = font.split(Component.literal(m), 200);
            for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), 54, 145 + i * 9, c, false);
        }
    }

    private String clip(String s, int px) {
        return font.width(s) <= px ? s : font.plainSubstrByWidth(s, px - 6) + "…";
    }

    /** 화면 가운데 내용 */
    private void drawScreen(GuiGraphicsExtractor g, CompoundTag t) {
        int cx = SCR_X + SCR_W / 2, top = SCR_Y + 4;
        int s = stage();
        int c = 0xFF8FD3FF, w2 = 0xFFFFFFFF;
        if (s == AtmMenu.STAGE_IDLE) {
            UiKit.center(g, "코블 은행에 오신 걸", cx, top + 30, w2);
            UiKit.center(g, "환영합니다", cx, top + 42, w2);
            UiKit.center(g, "카드를 넣어 주세요 →", cx, top + 62, c);
            return;
        }
        if (s == AtmMenu.STAGE_PIN) {
            UiKit.center(g, "비밀번호 4자리", cx, top + 26, w2);
            String dots = "●".repeat(entry.length()) + "○".repeat(Math.max(0, 4 - entry.length()));
            UiKit.big(g, dots, cx - UiKit.bigWidth(dots, 2) / 2, top + 42, 2, c);
            int fails = t.getIntOr("fails", 0);
            if (fails > 0) UiKit.center(g, "틀린 횟수 " + fails, cx, top + 70, 0xFFFF9A9A);
            UiKit.center(g, "키패드를 누르고 확인", cx, top + 84, c);
            return;
        }
        String title = switch (page) {
            case "deposit" -> "입금";
            case "withdraw" -> "출금";
            case "transfer" -> "송금: 받는 사람";
            case "transfer2" -> "송금 금액 → " + target;
            case "check" -> "수표 발행";
            case "stop" -> "지급 정지할 수표";
            case "balance" -> "잔액 조회";
            case "history" -> "거래 내역";
            case "loan" -> "대출";
            case "pin" -> "비밀번호 변경";
            case "done" -> "거래 완료";
            default -> "원하시는 거래를 고르세요";
        };
        boolean menuPage = page.equals("menu");
        if (!menuPage) mid(g, title, cx, SCR_Y + 2, 0xFFFFE27A);
        else {
            // 카드 정보는 옆 버튼 글자와 겹치지 않게 화면 맨 아래 빈 줄에
            int tier = Tiers.clamp(t.getIntOr("card_tier", 1));
            String no = t.getStringOr("card_no", "");
            String tail = no.length() >= 4 ? no.substring(no.length() - 4) : no;
            mid(g, t.getStringOr("name", "") + " · " + Tiers.SHORT[tier - 1] + " ****" + tail, cx, GAP4, 0xFF7FB2E0);
            return;
        }
        // 옆 버튼 글자는 화면 위에서 11·35·59·83 줄에 있다. 내용은 그 사이 빈 줄(GAP1~4)에 둔다.
        int ix = SCR_X + 8, iy = top + 14;
        switch (page) {
            case "deposit" -> {
                mid(g, "아래 칩 투입구에", cx, GAP1, w2);
                mid(g, "칩·수표를 넣고 입금 확인", cx, GAP1 + 11, w2);
                mid(g, "더러운 칩은 돌려드려요", cx, GAP2, 0xFFFF9A9A);
            }
            case "withdraw", "check", "transfer2" -> {
                mid(g, "잔액 " + fmt(t.getLongOr("balance", 0L)) + "칩", cx, GAP1, c);
                if (page.equals("withdraw")) mid(g, "오늘 남은 한도 " + fmt(t.getLongOr("atm_left", 0L)) + "칩", cx, GAP2, c);
                if (page.equals("check")) mid(g, fmt(t.getLongOr("check_min", 10000L)) + "칩부터", cx, GAP2, c);
                mid(g, "입력: " + (entry.isEmpty() ? "-" : fmt(parse(entry))), cx, GAP3, w2);
            }
            case "transfer" -> {
                if (t.getListOrEmpty("others").isEmpty()) mid(g, "보낼 수 있는 계좌가 없어요", cx, GAP2, w2);
                int fee10 = t.getIntOr("fee_pct10", 10);
                mid(g, "수수료 " + (fee10 / 10.0) + "%", cx, GAP4, c);
            }
            case "stop" -> {
                if (t.getListOrEmpty("checks").isEmpty()) mid(g, "멈출 수표가 없어요", cx, GAP2, w2);
            }
            case "balance" -> {
                long bal = t.getLongOr("balance", 0L);
                String b = fmt(bal);
                mid(g, t.getStringOr("no", ""), cx, SCR_Y + 15, c);
                int bw = UiKit.bigWidth(b, 2) + 2 + font.width("칩");
                UiKit.big(g, b, cx - bw / 2, SCR_Y + 26, 2, w2);
                text(g, "칩", cx - bw / 2 + UiKit.bigWidth(b, 2) + 2, SCR_Y + 34, w2);
                mid(g, "손에 든 칩 " + fmt(t.getLongOr("clean", 0L)), cx, GAP2, c);
                long dirty = t.getLongOr("dirty", 0L);
                String tierName = "등급 " + Tiers.NAME[Tiers.clamp(t.getIntOr("tier", 1)) - 1];
                if (dirty > 0) {
                    String d = "더러운 칩 " + fmt(dirty) + " · ";
                    int tw = font.width(d) + font.width(tierName);
                    if (tw <= SCR_W - 8) {
                        text(g, d, cx - tw / 2, GAP3, 0xFFFF9A9A);
                        text(g, tierName, cx - tw / 2 + font.width(d), GAP3, c);
                    } else {
                        mid(g, "더러운 칩 " + fmt(dirty), cx, GAP3, 0xFFFF9A9A);
                    }
                } else {
                    mid(g, tierName, cx, GAP3, c);
                }
            }
            case "history" -> {
                ListTag hist = t.getListOrEmpty("history");
                for (int i = 0; i < Math.min(7, hist.size()); i++) text(g, clip(hist.get(i).asString().orElse(""), 92), ix, iy + i * 11, w2);
            }
            case "pin" -> {
                String a = entry.length() > 4 ? entry.substring(0, 4) : entry;
                String b = entry.length() > 4 ? entry.substring(4) : "";
                text(g, "지금 번호 " + "●".repeat(a.length()) + "○".repeat(4 - a.length()), ix + 20, iy + 24, w2);
                text(g, "새 번호   " + "●".repeat(b.length()) + "○".repeat(4 - b.length()), ix + 20, iy + 38, w2);
                text(g, "8자리를 누르고 바꾸기", ix + 20, iy + 58, c);
            }
            case "loan" -> {
                CompoundTag lt = st();
                mid(g, "신용 " + lt.getStringOr("loan_credit", "-") + " · 이자 " + lt.getIntOr("loan_rate", 10) + "%", cx, GAP1, w2);
                long owed = lt.getLongOr("loan_owed", 0L);
                if (owed > 0) {
                    mid(g, "갚을 돈 " + fmt(owed) + "칩", cx, GAP2, w2);
                    long left = lt.getLongOr("loan_left", 0L);
                    mid(g, left >= 0 ? "기한까지 " + left + "일" : "기한이 " + (-left) + "일 지났어요", cx, GAP3, left >= 0 ? w2 : 0xFFFF9A9A);
                } else {
                    mid(g, "빌릴 수 있는 돈 " + fmt(lt.getLongOr("loan_limit", 0L)) + "칩", cx, GAP2, w2);
                    mid(g, "입금액은 계좌로 들어가요", cx, GAP3, c);
                }
                if (!entry.isEmpty()) mid(g, "입력 " + fmt(parse(entry)), cx, GAP4, w2);
            }
            default -> {
                // 거래 완료: 옆 버튼 글자(명세표 59줄 · 처음으로 83줄)를 피해 위쪽 세 줄 + 71줄
                var lines = font.split(Component.literal(t.getStringOr("msg", "")), SCR_W - 16);
                int[] ys = {SCR_Y + 20, SCR_Y + 31, SCR_Y + 42, GAP3};
                for (int i = 0; i < Math.min(ys.length, lines.size()); i++) g.text(font, lines.get(i), SCR_X + 8, ys[i], w2, false);
            }
        }
    }

    /** 옆 버튼 글자 줄 사이 빈 줄 (화면 맨 위 기준 23 · 47 · 71 · 93) */
    private static final int GAP1 = SCR_Y + 23, GAP2 = SCR_Y + 47, GAP3 = SCR_Y + 71, GAP4 = SCR_Y + 93;

    /** 가운데 맞춤, 화면 폭을 넘으면 말줄임 */
    private void mid(GuiGraphicsExtractor g, String s, int cx, int y, int c) {
        UiKit.center(g, clip(s, SCR_W - 6), cx, y, c);
    }

    private static void text(GuiGraphicsExtractor g, String s, int x, int y, int c) {
        UiKit.text(g, s, x, y, c);
    }
}
