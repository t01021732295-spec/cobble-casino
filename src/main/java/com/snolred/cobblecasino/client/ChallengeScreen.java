package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.menu.ChallengeMenu;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 0.13.0 챌린지 기록지 화면: 클립보드에 끼운 종이.
 * 지금 도전 — 단계 · 목표 · 진행 막대(차오르는 애니메이션) · 남은 시간 모래시계 막대 · 다음 목표들, 통과/실패하면 빨간 도장이 쾅.
 * 단계 기록 — 이번(마지막) 도전의 단계별 목표 · 번 칩 · 걸린 시간 · 결과.
 * 지난 도전 — 최고 기록 · 지난 도전 목록 · 서버 랭킹.
 */
public class ChallengeScreen extends CasinoScreen<ChallengeMenu> {
    private static final UiButton.Style TAB = new UiButton.Style(0xFFE8DDC0, 0xFFE8DDC0, 0xFFB8A882, 0xFF5A4A30, false, UiButton.Shape.FLAT);
    private static final UiButton.Style TAB_SEL = new UiButton.Style(0xFFB8322E, 0xFFB8322E, 0xFF7A1A18, 0xFFFFF4E0, false, UiButton.Shape.FLAT);
    private static final String[] TABS = {"지금 도전", "단계 기록", "지난 도전"};
    private static final int INK = 0xFF2B2A3A, RED_INK = 0xFFB8322E, BLUE_INK = 0xFF2B4A9A, GREEN_INK = 0xFF2E7A3E, SOFT = 0xFF7A6E5A;
    private static final int BX = 36, BW = 228;

    private float shownFrac = 0F;
    private long lastFrame = 0;
    private long receivedAt = 0, leftAtReceive = 0;
    private int lastStage = -1;
    private boolean lastActive;
    private long stampAt = -100_000;
    private String stampText = "";

    public ChallengeScreen(ChallengeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 214);
    }

    private static long now() {
        return Util.getMillis();
    }

    @Override
    protected void onState() {
        CompoundTag t = st();
        receivedAt = now();
        leftAtReceive = t.getLongOr("left", 0L);
        boolean active = t.getBooleanOr("active", false);
        int stage = t.getIntOr("stage", 0);
        if (lastStage >= 0) {
            if (active && lastActive && stage > lastStage) stamp("통과");
            else if (!active && lastActive) {
                long[] hist = t.getLongArray("hist").orElse(new long[0]);
                stamp(hist.length >= 5 && hist[3] == 1 ? "포기" : "실패");
            } else if (active && !lastActive) stamp("시작");
        }
        lastStage = stage;
        lastActive = active;
    }

    private void stamp(String s) {
        stampText = s;
        stampAt = now();
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        long[] log = t.getLongArray("log").orElse(new long[0]);
        return t.getIntOr("tab", 0) + "|" + t.getBooleanOr("active", false) + "|" + t.getIntOr("page", 0) + "|" + t.getBooleanOr("armed", false) + "|" + log.length;
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int tab = t.getIntOr("tab", 0);
        for (int i = 0; i < TABS.length; i++) {
            int k = i;
            button(TABS[i], BX + i * 62, 30, 58, 14, i == tab ? TAB_SEL : TAB, () -> send(ChallengeMenu.A_TAB, k, ""));
        }
        boolean active = t.getBooleanOr("active", false);
        if (tab == 0) {
            if (active) {
                boolean armed = t.getBooleanOr("armed", false);
                button(armed ? "한 번 더!" : "포기", 222, 184, 54, 16, armed ? UiButton.RED : UiButton.DARK, () -> send(ChallengeMenu.A_GIVEUP));
            } else {
                button("도전 시작!", 100, 166, 100, 20, UiButton.RED, () -> send(ChallengeMenu.A_START));
            }
        } else if (tab == 1) {
            int rows = t.getLongArray("log").orElse(new long[0]).length / 5 + (active ? 1 : 0);
            int pages = Math.max(1, (rows + ChallengeMenu.PER_PAGE - 1) / ChallengeMenu.PER_PAGE);
            int page = Math.min(t.getIntOr("page", 0), pages - 1);
            UiButton prev = button("◀", 222, 184, 20, 16, UiButton.DARK, () -> send(ChallengeMenu.A_PAGE, page - 1, ""));
            prev.active = page > 0;
            UiButton next = button("▶", 256, 184, 20, 16, UiButton.DARK, () -> send(ChallengeMenu.A_PAGE, page + 1, ""));
            next.active = page < pages - 1;
        }
    }

    // ───────── 종이 ─────────
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        long now = now();
        long dt = lastFrame == 0 ? 16 : Math.min(100, now - lastFrame);
        lastFrame = now;
        // 클립보드 판
        UiKit.dropShadow(g, x, y, w, h);
        UiKit.round(g, x, y, w, h, 3, 0xFF5A3A1E);
        UiKit.roundGradient(g, x + 1, y + 1, w - 2, h - 2, 3, 0xFF8A5A2E, 0xFF6A4320);
        // 종이 (살짝 그림자)
        g.fill(x + 11, y + 15, x + w - 7, y + h - 5, 0x55000000);
        g.fill(x + 9, y + 13, x + w - 9, y + h - 7, 0xFFF6EFDC);
        for (int ly = y + 46; ly < y + h - 10; ly += 12) g.fill(x + 10, ly, x + w - 10, ly + 1, 0x403A6EC8);
        g.fill(x + 30, y + 13, x + 31, y + h - 7, 0x88D04040);
        // 구멍 3개
        for (int i = 0; i < 3; i++) UiKit.circle(g, x + 16, y + 56 + i * 50, 6, 0xFF6A4320);
        // 집게
        UiKit.round(g, x + w / 2 - 34, y - 3, 68, 16, 3, 0xFF8A93A0);
        UiKit.round(g, x + w / 2 - 30, y - 1, 60, 10, 2, 0xFFC9CED6);
        UiKit.round(g, x + w / 2 - 10, y - 6, 20, 8, 3, 0xFF8A93A0);
        g.fill(x + w / 2 - 6, y - 4, x + w / 2 + 6, y - 2, 0xFF6A4320);

        CompoundTag t = st();
        if (t.getIntOr("tab", 0) == 0 && t.getBooleanOr("active", false)) {
            long goal = Math.max(1, t.getLongOr("goal", 1L)), got = t.getLongOr("got", 0L);
            float frac = Math.max(0F, Math.min(1F, got / (float) goal));
            float a = 1F - (float) Math.exp(-dt / 220.0);
            shownFrac += (frac - shownFrac) * a;
            // 진행 막대
            int px = x + BX, py = y + 90, pw = BW, ph = 13;
            UiKit.round(g, px - 1, py - 1, pw + 2, ph + 2, 2, INK);
            g.fill(px, py, px + pw, py + ph, 0xFFEDE3C8);
            int fw = (int) (pw * shownFrac);
            if (fw > 0) {
                g.fillGradient(px, py, px + fw, py + ph, 0xFF5CD07A, 0xFF2E9A4E);
                int sh = (int) ((now / 8) % (pw + 40)) - 20;   // 반짝이는 띠
                if (sh > 0 && sh < fw) g.fill(px + sh, py + 1, px + Math.min(fw, sh + 6), py + ph - 1, 0x66FFFFFF);
            }
            for (int q = 1; q < 4; q++) g.fill(px + pw * q / 4, py, px + pw * q / 4 + 1, py + ph, 0x55000000);
            // 남은 시간 막대 (모래시계)
            long left = leftShown(t);
            long span = Math.max(1, t.getLongOr("span", 1L));
            float tf = Math.max(0F, Math.min(1F, left / (float) span));
            int ty = y + 114;
            hourglass(g, px, ty - 2, now);
            int bx = px + 12, bw = pw - 12;
            UiKit.round(g, bx - 1, ty - 1, bw + 2, 9, 2, INK);
            g.fill(bx, ty, bx + bw, ty + 7, 0xFFEDE3C8);
            boolean hurry = tf < 0.2F, blink = tf < 0.1F && (now / 300) % 2 == 0;
            int tc = hurry ? (blink ? 0xFFFF8A80 : 0xFFE5484D) : 0xFFE0B050;
            g.fill(bx, ty, bx + (int) (bw * tf), ty + 7, tc);
        }
    }

    private long leftShown(CompoundTag t) {
        if (!t.getBooleanOr("active", false)) return t.getLongOr("left", 0L);
        long ticks = (now() - receivedAt) / 50;
        return Math.max(0, leftAtReceive - ticks);
    }

    /** 작은 모래시계 (모래가 떨어진다) */
    private static void hourglass(GuiGraphicsExtractor g, int x, int y, long now) {
        g.fill(x, y, x + 8, y + 1, INK);
        g.fill(x, y + 10, x + 8, y + 11, INK);
        for (int i = 0; i < 4; i++) {
            g.fill(x + 1 + i, y + 1 + i, x + 7 - i, y + 2 + i, 0xFFD8C8A0);
            g.fill(x + 4 - i - 1, y + 9 - i, x + 4 + i + 1, y + 10 - i, 0xFFE0B050);
        }
        if ((now / 200) % 2 == 0) g.fill(x + 3, y + 5, x + 5, y + 7, 0xFFE0B050);
    }

    // ───────── 글자 ─────────
    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int tab = t.getIntOr("tab", 0);
        boolean active = t.getBooleanOr("active", false);
        UiKit.bold(g, "챌린지 기록지", BX, 17, INK);
        UiKit.right(g, "도전 " + t.getLongOr("runs", 0L) + "번 · 최고 " + t.getIntOr("best", 0) + "단계", w - 14, 17, SOFT);
        if (tab == 0) {
            if (active) nowTab(g, t);
            else idleTab(g, t);
        } else if (tab == 1) {
            logTab(g, t, active);
        } else {
            histTab(g, t);
        }
        message(g, BX, 186, 180);
        drawStamp(g);
    }

    private void nowTab(GuiGraphicsExtractor g, CompoundTag t) {
        int stage = t.getIntOr("stage", 1);
        long goal = t.getLongOr("goal", 0L), got = t.getLongOr("got", 0L);
        String st = stage + "단계";
        long pulse = (now() / 600) % 2;
        UiKit.big(g, st, BX, 50, 3, pulse == 0 ? RED_INK : 0xFFC84440);
        int ox = BX + UiKit.bigWidth(st, 3) + 10;
        UiKit.text(g, "목표 이익 +" + fmt(goal) + "칩", ox, 50, INK);
        UiKit.text(g, "지금 " + (got >= 0 ? "+" : "") + fmt(got) + "칩", ox, 62, got >= 0 ? GREEN_INK : RED_INK);
        UiKit.text(g, "재산 " + fmt(t.getLongOr("wealth", 0L)) + "칩 (목표 " + fmt(t.getLongOr("base", 0L) + goal) + ")", ox, 74, SOFT);
        int pct = (int) Math.max(0, Math.min(100, goal <= 0 ? 0 : got * 100 / goal));
        UiKit.center(g, pct + "%", BX + BW / 2, 93, pct >= 50 ? 0xFF0E3A1C : INK);
        long left = leftShown(t);
        long sec = left / 20;
        String clock = (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
        long gd = left / 24000, gh = (left % 24000) / 1000;
        UiKit.text(g, "남은 시간 " + clock + " (게임 " + (gd > 0 ? gd + "일 " : "") + gh + "시간)", BX, 126, left < t.getLongOr("span", 1L) / 5 ? RED_INK : INK);
        UiKit.right(g, "도전 이익 " + (t.getLongOr("run_profit", 0L) >= 0 ? "+" : "") + fmt(t.getLongOr("run_profit", 0L)), BX + BW, 126, SOFT);
        long[] next = t.getLongArray("next").orElse(new long[0]);
        int from = t.getIntOr("next_from", 1);
        StringBuilder sb = new StringBuilder("다음: ");
        for (int i = 1; i < Math.min(4, next.length); i++) sb.append(from + i).append("단계 +").append(short_(next[i])).append(i < 3 ? " · " : "");
        UiKit.text(g, sb.toString(), BX, 142, BLUE_INK);
        UiKit.text(g, "재산 = 가방 칩 + 계좌 - 대출 · 사채 빚", BX, 156, SOFT);
        UiKit.text(g, "통과하면 보상 목표의 10% · 다음 목표 1.6배", BX, 168, SOFT);
    }

    private void idleTab(GuiGraphicsExtractor g, CompoundTag t) {
        UiKit.big(g, "엔드리스 챌린지", BX, 50, 2, RED_INK);
        String[] lines = {
                "· 단계마다 게임 2일(실제 40분) 안에 목표 이익을 벌면 통과",
                "· 못 채우면 실패, 그 자리에서 도전 끝",
                "· 통과 보상 = 목표의 10% (깨끗한 칩), 다음 목표는 1.6배",
                "· 재산 = 가방 칩 + 은행 계좌 - 대출 · 사채 빚",
                "· 1단계 +1,000 → 2단계 +1,600 → 3단계 +2,600 …"};
        for (int i = 0; i < lines.length; i++) UiKit.text(g, lines[i], BX, 72 + i * 12, INK);
        UiKit.text(g, "최고 " + t.getIntOr("best", 0) + "단계 · 최고 이익 " + fmt(t.getLongOr("best_profit", 0L)) + "칩", BX, 140, BLUE_INK);
        long[] hist = t.getLongArray("hist").orElse(new long[0]);
        if (hist.length >= 5) {
            UiKit.text(g, "지난 도전: " + hist[1] + "단계 통과 · " + (hist[3] == 1 ? "포기" : "기한 초과"), BX, 152, SOFT);
        }
    }

    private void logTab(GuiGraphicsExtractor g, CompoundTag t, boolean active) {
        long[] log = t.getLongArray("log").orElse(new long[0]);
        long ms = t.getLongOr("run_ms", 0L);
        UiKit.text(g, (active ? "이번 도전" : "마지막 도전") + (ms > 0 ? " · " + date(ms) + " 시작" : ""), BX, 49, BLUE_INK);
        int[] cx = {BX, BX + 34, BX + 92, BX + 150, BX + 200};
        String[] head = {"단계", "목표", "번 칩", "걸린 시간", "결과"};
        for (int i = 0; i < head.length; i++) UiKit.text(g, head[i], cx[i], 62, SOFT);
        int n = log.length / 5;
        int rows = n + (active ? 1 : 0);
        if (rows == 0) {
            UiKit.center(g, "아직 기록이 없어요. 도전을 시작해 보세요", w / 2, 100, SOFT);
            return;
        }
        int pages = Math.max(1, (rows + ChallengeMenu.PER_PAGE - 1) / ChallengeMenu.PER_PAGE);
        int page = Math.min(t.getIntOr("page", 0), pages - 1);
        for (int r = 0; r < ChallengeMenu.PER_PAGE; r++) {
            int idx = page * ChallengeMenu.PER_PAGE + r;
            if (idx >= rows) break;
            int yy = 74 + r * 12;
            if (idx < n) {
                int o = idx * 5;
                boolean ok = log[o + 4] == 1;
                UiKit.text(g, log[o] + "", cx[0] + 6, yy, INK);
                UiKit.text(g, "+" + fmt(log[o + 1]), cx[1], yy, INK);
                UiKit.text(g, (log[o + 2] >= 0 ? "+" : "") + fmt(log[o + 2]), cx[2], yy, ok ? GREEN_INK : RED_INK);
                UiKit.text(g, dur(log[o + 3]), cx[3], yy, INK);
                UiKit.text(g, ok ? "✔ 통과" : "✘ 실패", cx[4], yy, ok ? GREEN_INK : RED_INK);
            } else {
                UiKit.text(g, t.getIntOr("stage", 0) + "", cx[0] + 6, yy, INK);
                UiKit.text(g, "+" + fmt(t.getLongOr("goal", 0L)), cx[1], yy, INK);
                long got = t.getLongOr("got", 0L);
                UiKit.text(g, (got >= 0 ? "+" : "") + fmt(got), cx[2], yy, BLUE_INK);
                UiKit.text(g, dur(t.getLongOr("span", 0L) - leftShown(t)), cx[3], yy, INK);
                UiKit.text(g, "… 진행 중", cx[4], yy, BLUE_INK);
            }
        }
        UiKit.center(g, (page + 1) + " / " + pages, 249, 172, SOFT);
    }

    private void histTab(GuiGraphicsExtractor g, CompoundTag t) {
        UiKit.text(g, "최고 " + t.getIntOr("best", 0) + "단계 통과", BX, 49, RED_INK);
        UiKit.text(g, "최고 도전 이익 " + fmt(t.getLongOr("best_profit", 0L)) + "칩 · 도전 " + t.getLongOr("runs", 0L) + "번", BX, 61, INK);
        UiKit.text(g, "지난 도전", BX, 76, BLUE_INK);
        long[] hist = t.getLongArray("hist").orElse(new long[0]);
        int n = hist.length / 5;
        if (n == 0) UiKit.text(g, "아직 끝난 도전이 없어요", BX, 89, SOFT);
        for (int i = 0; i < Math.min(8, n); i++) {
            int o = i * 5, yy = 89 + i * 11;
            UiKit.text(g, date(hist[o]), BX, yy, SOFT);
            UiKit.text(g, hist[o + 1] + "단계", BX + 62, yy, INK);
            UiKit.text(g, (hist[o + 2] >= 0 ? "+" : "") + short_(hist[o + 2]), BX + 96, yy, hist[o + 2] >= 0 ? GREEN_INK : RED_INK);
            UiKit.text(g, hist[o + 3] == 1 ? "포기" : "기한 초과", BX + 140, yy, hist[o + 3] == 1 ? SOFT : RED_INK);
        }
        // 오른쪽: 서버 랭킹
        int rx = 212;
        g.fill(rx - 6, 74, rx - 5, 178, 0x403A2A10);
        UiKit.text(g, "챌린지 랭킹", rx, 76, RED_INK);
        ListTag rows = t.getListOrEmpty("board");
        if (rows.isEmpty()) UiKit.text(g, "기록 없음", rx, 89, SOFT);
        for (int i = 0; i < rows.size(); i++) {
            if (!(rows.get(i) instanceof CompoundTag c)) continue;
            int yy = 89 + i * 12;
            String n2 = c.getStringOr("n", "?");
            if (font.width(n2) > 40) n2 = font.plainSubstrByWidth(n2, 37) + "…";
            boolean me = c.getBooleanOr("me", false);
            if (me) g.fill(rx - 2, yy - 1, w - 14, yy + 9, 0x33B8322E);
            UiKit.text(g, (i + 1) + " " + n2, rx, yy, INK);
            UiKit.right(g, c.getLongOr("v", 0L) + "단계", w - 16, yy, RED_INK);
        }
        int my = t.getIntOr("my_rank", -1);
        UiKit.text(g, my > 0 ? "내 순위 " + my + "위" : "내 순위 -", rx, 156, BLUE_INK);
    }

    /** 통과 · 실패 · 포기 · 시작 도장: 크게 찍혔다가 제자리에 쾅, 2.5초 뒤 사라짐 */
    private void drawStamp(GuiGraphicsExtractor g) {
        long s = now() - stampAt;
        if (s > 3000 || stampText.isEmpty()) return;
        float sc = s < 180 ? 2.6F - 1.6F * (s / 180F) : 1F;
        int alpha = s < 2500 ? 230 : (int) (230 * (1 - (s - 2500) / 500F));
        if (alpha <= 0) return;
        boolean good = stampText.equals("통과") || stampText.equals("시작");
        int col = UiKit.alpha(good ? 0xFFB8322E : 0xFF5A2A6A, alpha);
        int cx = 214, cy = 60;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(sc, sc);
        int bw = 64, bh = 26;
        UiKit.outline(g, -bw / 2, -bh / 2, bw, bh, col);
        UiKit.outline(g, -bw / 2 + 2, -bh / 2 + 2, bw - 4, bh - 4, col);
        g.pose().scale(2F, 2F);
        int tw = font.width(stampText);
        g.text(font, Component.literal(stampText), -tw / 2, -4, col, false);
        g.pose().popMatrix();
    }

    private static String date(long ms) {
        LocalDateTime d = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault());
        return d.getMonthValue() + "/" + d.getDayOfMonth() + " " + d.getHour() + ":" + (d.getMinute() < 10 ? "0" : "") + d.getMinute();
    }

    /** 틱 → "12분 30초" */
    private static String dur(long ticks) {
        long s = Math.max(0, ticks) / 20;
        return s >= 60 ? (s / 60) + "분 " + (s % 60) + "초" : s + "초";
    }

    /** 큰 수 짧게: 12,300 → 1.2만 */
    private static String short_(long v) {
        long a = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (a >= 100_000_000) return sign + String.format("%.1f억", a / 100_000_000.0);
        if (a >= 10_000) return sign + String.format("%.1f만", a / 10_000.0);
        return sign + fmt(a);
    }
}
