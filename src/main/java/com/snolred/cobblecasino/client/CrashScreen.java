package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Crash;
import com.snolred.cobblecasino.menu.CrashMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 엘리트라 크래시 화면: 밤하늘에서 엘리트라 탄 사람이 폭죽을 달고 오르며 배수 곡선을 그린다.
 * 별이 배수가 오를수록 빨리 흐르고, 추락하면 폭죽이 터지며 사람이 빙글빙글 떨어진다.
 */
public class CrashScreen extends CasinoScreen<CrashMenu> {
    private static final int SX = 10, SY = 24, SW = 196, SH = 112;
    private static final String[] AUTO_LABEL = {"끔", "1.5배", "2배", "3배", "5배", "10배"};
    private long recvMs = Util.getMillis();
    private int seenPhase = -1, seenRound = -1;
    private long crashMs = -1, launchMs = -1;
    private int autoIdx;
    private boolean big;
    private long lastBeep;

    public CrashScreen(CrashMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 222);
    }

    private int phase() {
        return st().getIntOr("phase", 0);
    }

    /** 지금 경과 틱 (받은 값 + 받은 뒤 흐른 시간) */
    private double el() {
        if (phase() != Crash.Phase.FLYING.ordinal()) return st().getLongOr("el", 0L);
        return st().getLongOr("el", 0L) + (Util.getMillis() - recvMs) / 50.0;
    }

    private double mult() {
        int p = phase();
        if (p == Crash.Phase.CRASHED.ordinal()) return st().getIntOr("crash", 100) / 100.0;
        if (p != Crash.Phase.FLYING.ordinal()) return 1.0;
        return Math.min(Crash.MAX, Math.exp(Crash.GROWTH * el() / 20.0));
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return big + "|" + phase() + "|" + t.getLongOr("bet", 0L) + "|" + t.getIntOr("cashed", 0) + "|" + t.getBooleanOr("riding", false) + "|" + autoIdx
                + "|" + t.getBooleanOr("ready", false) + "|" + t.getLongOr("max", 500L);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        int ph = phase();
        long max = t.getLongOr("max", 500L);
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A, 0xFF6B2FA3};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949, 0xFFFFFFFF};
        boolean canBet = ph != Crash.Phase.FLYING.ordinal();
        long[] units = big ? new long[]{500, 1_000, 5_000, 10_000, 50_000} : Crash.UNITS;
        if (big) {
            colors = new int[]{0xFF6B2FA3, 0xFFE9B949, 0xFFE0661A, 0xFF1F6FD1, 0xFF7A1FA2};
            text = new int[]{0xFFFFFFFF, 0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFE066};
        }
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), 10 + i * 25, 160, 23, 18, UiButton.chip(colors[i], text[i]), () -> send(CrashMenu.A_BET, u, ""));
            chip.active = canBet && u <= max;
        }
        UiButton tg = button(big ? "기본" : "큰칩", 135, 160, 22, 18, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", 159, 160, 22, 18, UiButton.allIn(), () -> send(CrashMenu.A_BET, com.snolred.cobblecasino.game.Wager.ALL_IN, ""));
        allChip.active = canBet;
        allChip.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("가진 칩을 몽땅 판돈에 (한 판 최대까지)")));
        button("자동 착지 " + AUTO_LABEL[autoIdx], 184, 160, 66, 18, UiButton.DARK, () -> {
            autoIdx = (autoIdx + 1) % AUTO_LABEL.length;
            send(CrashMenu.A_AUTO, autoIdx, "");
            rebuild();
        });
        UiButton clear = button("거두기", 253, 160, 37, 18, UiButton.DARK, () -> send(CrashMenu.A_CLEAR));
        clear.active = canBet && t.getLongOr("bet", 0L) > 0;
        boolean riding = t.getBooleanOr("riding", false) && t.getIntOr("cashed", 0) == 0;
        if (riding) {
            button("착지하기!", 10, 182, 280, 22, UiButton.RED, () -> send(CrashMenu.A_CASH));
        } else if (ph == Crash.Phase.FLYING.ordinal()) {
            UiButton b = button(t.getIntOr("cashed", 0) > 0 ? "착지 완료 · 구경 중" : "날아가는 중 · 다음 판에 타세요", 10, 182, 280, 22, UiButton.DARK, () -> {});
            b.active = false;
        } else {
            boolean ready = t.getBooleanOr("ready", false);
            UiButton b = button(ready ? "준비 완료" : "이륙 준비", 10, 182, 280, 22, ready ? UiButton.DARK : UiButton.GOLD, () -> send(CrashMenu.A_READY));
            b.active = !ready && t.getLongOr("bet", 0L) > 0;
        }
    }

    @Override
    protected void onState() {
        recvMs = Util.getMillis();
        int ph = phase(), round = st().getIntOr("round", 0);
        if (seenPhase >= 0 && ph != seenPhase) {
            if (ph == Crash.Phase.FLYING.ordinal()) {
                launchMs = recvMs;
                ClientFx.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F);
            } else if (ph == Crash.Phase.CRASHED.ordinal()) {
                crashMs = recvMs;
                ClientFx.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.9F);
                ClientFx.sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.1F);
            }
        }
        if (seenRound >= 0 && round != seenRound && ph == Crash.Phase.FLYING.ordinal() && launchMs < 0) launchMs = recvMs;
        seenPhase = ph;
        seenRound = round;
        int a = st().getIntOr("auto", 0);
        for (int i = 0; i < Crash.AUTO.length; i++) if (Math.round(Crash.AUTO[i] * 100) == a && st().getLongOr("bet", 0L) > 0) autoIdx = i;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (phase() == Crash.Phase.FLYING.ordinal()) {
            double m = mult();
            long gap = (long) Math.max(90, 420 / m);
            if (Util.getMillis() - lastBeep > gap) {
                lastBeep = Util.getMillis();
                ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), (float) Math.min(2.0, 0.8 + m * 0.12));
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "✦ 엘리트라 크래시 · ELYTRA CRASH ✦");
        int ph = phase();
        double m = mult();
        long now = Util.getMillis();
        // 하늘
        UiKit.round(g, x + SX - 1, y + SY - 1, SW + 2, SH + 2, 2, 0xFF0B0A0D);
        g.fillGradient(x + SX, y + SY, x + SX + SW, y + SY + SH, 0xFF1A1030, 0xFF2A1440);
        g.enableScissor(x + SX, y + SY, x + SX + SW, y + SY + SH);
        double speed = ph == Crash.Phase.FLYING.ordinal() ? 0.02 + m * 0.02 : 0.004;
        for (int i = 0; i < 40; i++) {
            int sx = (int) Math.floorMod((long) (i * 53 - now * speed * (1 + i % 3)), SW);
            int sy = (i * 37) % SH;
            int c = i % 5 == 0 ? 0xFFFFF1A8 : 0x88FFFFFF;
            g.fill(x + SX + sx, y + SY + sy, x + SX + sx + 1, y + SY + sy + 1, c);
        }
        // 땅 (네온 도시 실루엣)
        for (int i = 0; i < SW; i += 8) {
            int bh = 6 + (i * 7 % 13);
            g.fill(x + SX + i, y + SY + SH - bh, x + SX + i + 7, y + SY + SH, 0xFF120C1C);
            if ((i / 8 + now / 400) % 3 == 0) g.fill(x + SX + i + 2, y + SY + SH - bh + 2, x + SX + i + 4, y + SY + SH - bh + 3, 0xFFFF4FA3);
        }
        double e = el();
        if (ph == Crash.Phase.FLYING.ordinal() || ph == Crash.Phase.CRASHED.ordinal()) {
            double crashedEl = ph == Crash.Phase.CRASHED.ordinal() ? Crash.ticksTo(m) : e;
            double span = Math.max(160, crashedEl * 1.15);
            double top = Math.max(2.0, m * 1.25);
            int lastX = -1, lastY = -1;
            for (int k = 0; k <= 60; k++) {
                double tt = crashedEl * k / 60.0;
                double mm = Math.exp(Crash.GROWTH * tt / 20.0);
                int px = x + SX + 6 + (int) (tt / span * (SW - 20));
                int py = y + SY + SH - 8 - (int) ((mm - 1) / (top - 1) * (SH - 22));
                if (lastX >= 0) {
                    int x0 = Math.min(lastX, px), x1 = Math.max(lastX, px) + 2, y0 = Math.min(lastY, py), y1 = Math.max(lastY, py) + 2;
                    g.fill(x0, y0, x1, y1, ph == Crash.Phase.CRASHED.ordinal() ? 0xFFC8243A : 0xFFFF4FA3);
                    g.fill(x0, y1, x1, y + SY + SH - 8, 0x22FF4FA3);
                }
                lastX = px;
                lastY = py;
            }
            int frame = (int) (now / 120);
            if (ph == Crash.Phase.FLYING.ordinal()) {
                Sprites.glider(g, lastX, lastY, 1, frame, false);
            } else {
                long since = crashMs < 0 ? 9999 : now - crashMs;
                // 폭발: 퍼지는 불꽃 고리
                if (since < 900) {
                    float p = since / 900F;
                    int r = (int) (4 + p * 26);
                    for (int a = 0; a < 16; a++) {
                        double ang = a * Math.PI / 8;
                        int fx = lastX + (int) (Math.cos(ang) * r), fy = lastY + (int) (Math.sin(ang) * r);
                        int col = a % 3 == 0 ? 0xFFFFE9A8 : a % 3 == 1 ? 0xFFFF4FA3 : 0xFF5FE0D9;
                        g.fill(fx, fy, fx + 2, fy + 2, UiKit.alpha(col, (int) (255 * (1 - p))));
                    }
                }
                int fall = (int) Math.min(SH, since * since / 6000.0);
                Sprites.glider(g, lastX - (int) (since / 40), Math.min(y + SY + SH - 4, lastY + fall), 1, frame, true);
            }
        } else {
            // 발사대 위에서 대기
            int bob = (int) (Math.sin(now / 300.0) * 2);
            Sprites.glider(g, x + SX + 24, y + SY + SH - 18 + bob, 1, (int) (now / 400), true);
            g.fill(x + SX + 14, y + SY + SH - 10, x + SX + 34, y + SY + SH - 6, 0xFF6F767E);
        }
        g.disableScissor();
        // 오른쪽: 탄 사람
        UiKit.round(g, x + 212, y + SY - 1, 80, SH + 2, 2, 0xFF0B0A0D);
        UiKit.round(g, x + 213, y + SY, 78, SH, 2, FELT2);
        // 지난 판 배수 띠
        UiKit.round(g, x + 10, y + 140, 280, 16, 2, 0xFF15121A);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int ph = phase();
        double m = mult();
        String big = String.format("%.2f×", m);
        int col = ph == Crash.Phase.CRASHED.ordinal() ? 0xFFFF5A6E : m >= 2 ? 0xFFFFE9A8 : 0xFFFFFFFF;
        UiKit.big(g, big, SX + SW / 2 - UiKit.bigWidth(big, 3) / 2, SY + 30, 3, col);
        String sub = switch (Crash.Phase.values()[ph]) {
            case WAIT -> "칩을 걸면 10초 뒤 이륙";
            case BETTING -> "이륙까지 " + Math.max(0, t.getIntOr("secs", 0)) + "초";
            case FLYING -> t.getIntOr("cashed", 0) > 0 ? String.format("%.2f배에서 착지했어요", t.getIntOr("cashed", 0) / 100.0)
                    : t.getBooleanOr("riding", false) ? "판돈 " + fmt(t.getLongOr("bet", 0L)) + " → " + fmt((long) Math.floor(t.getLongOr("bet", 0L) * m)) + "칩" : "구경 중";
            case CRASHED -> "펑! 추락했어요";
        };
        UiKit.center(g, sub, SX + SW / 2, SY + 58, 0xFFE6DDD0);
        UiKit.text(g, "판돈 " + fmt(t.getLongOr("bet", 0L)), SX + 4, SY + 4, 0xFFC9C0B3);
        // 탄 사람
        UiKit.center(g, "탄 사람", 252, SY + 4, 0xFFE9B949);
        int row = 0;
        for (Tag tg : t.getListOrEmpty("people")) {
            if (!(tg instanceof CompoundTag p) || row >= 9) continue;
            String name = p.getStringOr("name", "?");
            if (font.width(name) > 40) name = font.plainSubstrByWidth(name, 38) + "…";
            int c = p.getBooleanOr("me", false) ? 0xFFFFE9A8 : 0xFFE6DDD0;
            UiKit.text(g, name, 216, SY + 16 + row * 11, c);
            int cashed = p.getIntOr("cashed", 0);
            String r = cashed > 0 ? String.format("%.2f×", cashed / 100.0) : ph == Crash.Phase.CRASHED.ordinal() ? "추락" : fmt(p.getLongOr("bet", 0L));
            UiKit.right(g, r, 288, SY + 16 + row * 11, cashed > 0 ? 0xFF8CF0B0 : ph == Crash.Phase.CRASHED.ordinal() ? 0xFFFF7A7A : 0xFFC9C0B3);
            row++;
        }
        if (row == 0) UiKit.center(g, "아직 없어요", 252, SY + 20, 0xFF7A7068);
        // 지난 판
        int[] hist = t.getIntArray("hist").orElse(new int[0]);
        int hx = 14;
        for (int v : hist) {
            String s = String.format("%.2f", v / 100.0);
            int c = v >= 1000 ? 0xFFFF4FA3 : v >= 200 ? 0xFFE9B949 : 0xFF9A8F84;
            UiKit.text(g, s, hx, 144, c);
            hx += font.width(s) + 6;
            if (hx > 280) break;
        }
        if (hist.length == 0) UiKit.text(g, "지난 판 기록이 여기에 쌓여요", 14, 144, 0xFF7A7068);
        message(g, 10, 208, 280);
    }
}
