package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.TableGames;
import com.snolred.cobblecasino.menu.TableGameMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 바카라 · 드래곤 타이거 · 빅 휠 화면. 왼쪽은 테이블(카드나 바퀴), 아래는 배팅 칸, 오른쪽은 딜러 초상과 한마디 (1층 로제, 2층 빅 휠은 피에레트).
 * 결과는 서버가 보낸 값만 쓰고, 화면은 그 결과까지 카드를 한 장씩 뒤집거나 바퀴를 돌리는 연출만 한다.
 */
public class TableGameScreen extends CasinoScreen<TableGameMenu> {
    private static final long ANIM_MS = 3200;
    private static final UiButton.Style BLUE_CELL = new UiButton.Style(0xFF1F4E9C, 0xFF1F4E9C, 0xFFE9B949, 0xFFFFFFFF, false, UiButton.Shape.FLAT);
    private static final UiButton.Style RED_CELL = new UiButton.Style(0xFF9C1C2E, 0xFF9C1C2E, 0xFFE9B949, 0xFFFFFFFF, false, UiButton.Shape.FLAT);
    private static final UiButton.Style GREEN_CELL = new UiButton.Style(0xFF14653A, 0xFF14653A, 0xFFE9B949, 0xFFF4EFE6, false, UiButton.Shape.FLAT);
    private static final UiButton.Style CREAM_CELL = new UiButton.Style(0xFFE9E2D0, 0xFFE9E2D0, 0xFFE9B949, 0xFF2A1D12, false, UiButton.Shape.FLAT);
    private static final UiButton.Style GOLD_CELL = new UiButton.Style(0xFF6B4A0A, 0xFF6B4A0A, 0xFFFFE9A8, 0xFFFFE9A8, false, UiButton.Shape.FLAT);
    private static final int PX = 244, PY = 24, PS = 80;

    private static final long ALL = com.snolred.cobblecasino.game.Wager.ALL_IN;
    private boolean big;
    private long unit = -1;
    private int seenSpin = -1;
    private long animStart = -1;
    private boolean landed = true;
    private long lastTick;
    private int lineSeed = (int) (Math.random() * 100);

    public TableGameScreen(TableGameMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 336, 214);
    }

    private int kind() {
        return menu.kind;
    }

    private boolean animating() {
        return animStart >= 0 && Util.getMillis() - animStart < ANIM_MS;
    }

    private long[] units() {
        return switch (kind()) {
            case TableGames.BACCARAT -> new long[]{50, 100, 500, 1000};
            default -> new long[]{10, 50, 100, 500};
        };
    }

    private String[] keys() {
        return switch (kind()) {
            case TableGames.BACCARAT -> TableGames.BACC_KEYS;
            case TableGames.DRAGON_TIGER -> TableGames.DT_KEYS;
            default -> TableGames.WHEEL_KEYS;
        };
    }

    private String[] names() {
        return switch (kind()) {
            case TableGames.BACCARAT -> TableGames.BACC_NAMES;
            case TableGames.DRAGON_TIGER -> TableGames.DT_NAMES;
            default -> TableGames.WHEEL_NAMES;
        };
    }

    private String payText(String k) {
        return switch (k) {
            case "player", "dragon", "tiger" -> "1:1";
            case "banker" -> "1:1 (3장 7이면 원금)";
            case "tie" -> "8:1";
            case "dragon7" -> "40:1 뱅커 3장 7";
            case "panda8" -> "25:1 플레이어 3장 8";
            case "joker", "logo" -> "40:1";
            default -> k + ":1";
        };
    }

    /** 배팅 칸 자리 [x, y, w, h] */
    private int[] rect(int i) {
        int y = 118;
        return switch (kind()) {
            case TableGames.BACCARAT -> switch (i) {
                case 0 -> new int[]{10, y, 70, 30};
                case 2 -> new int[]{84, y, 68, 30};
                case 1 -> new int[]{156, y, 70, 30};
                case 3 -> new int[]{10, y + 33, 108, 14};
                default -> new int[]{122, y + 33, 104, 14};
            };
            case TableGames.DRAGON_TIGER -> new int[]{10 + i * 72, y, 68, 40};
            default -> i < 5 ? new int[]{10 + i * 44, y, 42, 26} : new int[]{10 + (i - 5) * 110, y + 29, 106, 18};
        };
    }

    private UiButton.Style style(String k) {
        return switch (k) {
            case "player", "tiger", "2" -> BLUE_CELL;
            case "banker", "dragon", "5" -> RED_CELL;
            case "1" -> CREAM_CELL;
            case "20", "joker", "logo", "dragon7", "panda8" -> GOLD_CELL;
            default -> GREEN_CELL;
        };
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return unit + "|" + big + "|" + t.getCompoundOrEmpty("bets") + "|" + t.getBooleanOr("has_last", false) + "|" + t.getLongOr("max", 500L)
                + "|" + t.getBooleanOr("ready", false) + "|" + t.getBooleanOr("locked", false);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        long[] us = units();
        if (unit < 0) unit = us[0];
        boolean locked = t.getBooleanOr("locked", false);
        String[] ks = keys(), ns = names();
        for (int i = 0; i < ks.length; i++) {
            String k = ks[i];
            int[] r = rect(i);
            UiButton b = button(ns[i], r[0], r[1], r[2], r[3], style(k), () -> {
                if (!animating()) send(TableGameMenu.A_BET, unit, k);
            });
            long on = t.getCompoundOrEmpty("bets").getLongOr(k, 0L);
            b.setTooltip(Tooltip.create(Component.literal(ns[i] + " · " + payText(k) + (on > 0 ? " · 건 칩 " + fmt(on) : ""))));
            b.active = !locked;
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF22262A, 0xFF6B2FA3};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFE9B949, 0xFFFFFFFF};
        if (kind() == TableGames.BACCARAT) {
            colors = new int[]{0xFF2E8B45, 0xFF22262A, 0xFF6B2FA3, 0xFFE9B949};
            text = new int[]{0xFFFFFFFF, 0xFFE9B949, 0xFFFFFFFF, 0xFF2A1D03};
        }
        long max = t.getLongOr("max", 500L);
        long[] units = big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : us;
        if (big) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        if (unit != ALL && java.util.Arrays.stream(units).noneMatch(x -> x == unit)) unit = units[0];
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), 10 + i * 28, 168, 26, 16, UiButton.chip(colors[i], text[i]), () -> {
                unit = u;
                rebuild();
            });
            chip.setSelected(u == unit);
            chip.active = u <= max && !locked;
        }
        UiButton tg = button(big ? "기본" : "큰칩", 122, 168, 24, 16, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(Tooltip.create(Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", 148, 168, 24, 16, UiButton.allIn(), () -> {
            unit = ALL;
            rebuild();
        });
        allChip.setSelected(unit == ALL);
        allChip.active = !locked;
        allChip.setTooltip(Tooltip.create(Component.literal("고른 뒤 칸을 누르면 가진 칩을 몽땅 그 칸에 (한 판 최대까지)")));
        UiButton clear = button("거두기", 175, 168, 30, 16, UiButton.DARK, () -> send(TableGameMenu.A_CLEAR));
        clear.active = t.getLongOr("total", 0L) > 0;
        UiButton again = button("다시", 207, 168, 30, 16, UiButton.DARK, () -> send(TableGameMenu.A_REBET));
        again.active = t.getBooleanOr("has_last", false) && !locked;
        boolean ready = t.getBooleanOr("ready", false);
        String go = kind() == TableGames.BIG_WHEEL ? "돌리기" : "카드 받기";
        UiButton start = button(ready ? "준비됨" : go, PX, 168, PS, 20, ready ? UiButton.DARK : UiButton.RED, () -> {
            if (!animating()) send(TableGameMenu.A_SPIN);
        });
        start.active = !ready && !locked;
    }

    @Override
    protected void onState() {
        int spin = st().getIntOr("spin", 0);
        if (seenSpin < 0) {
            seenSpin = spin;
            return;
        }
        if (spin != seenSpin) {
            seenSpin = spin;
            animStart = Util.getMillis();
            landed = false;
            lineSeed++;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (animating()) {
            long el = Util.getMillis() - animStart;
            if (kind() == TableGames.BIG_WHEEL) {
                float p = el / (float) ANIM_MS;
                long gap = (long) (40 + p * p * 420);
                if (Util.getMillis() - lastTick > gap) {
                    lastTick = Util.getMillis();
                    ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F);
                }
            } else if (el / 450 != lastTick) {
                lastTick = el / 450;
                ClientFx.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F);
            }
        }
        if (!landed && !animating() && animStart >= 0) {
            landed = true;
            CompoundTag t = st();
            long pay = t.getLongOr("payout", 0L), stake = t.getLongOr("stake", 0L);
            if (pay > stake) ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.5F);
            else if (pay > 0) ClientFx.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
            else ClientFx.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
        }
    }

    private final Rose rose = new Rose(), pierrette = Rose.pierrette();

    /** 2층 빅 휠은 피에레트가 맡는다 (서버가 테이블 뒤 딜러를 보고 알려 준다) */
    private Rose dealer() {
        return st().getBooleanOr("pierrette", false) ? pierrette : rose;
    }
    private final long openedAt = Util.getMillis();

    private Rose.Mood mood() {
        if (animating()) return Rose.Mood.DEAL;
        CompoundTag t = st();
        long pay = t.getLongOr("payout", 0L), stake = t.getLongOr("stake", 0L);
        if (stake <= 0 || animStart < 0) return Util.getMillis() - openedAt < 4000 ? Rose.Mood.HAPPY : Rose.Mood.IDLE;
        if (pay >= stake * 5) return Rose.Mood.SHOCK;
        return pay > stake ? Rose.Mood.SULK : pay < stake ? Rose.Mood.SMUG : Rose.Mood.HAPPY;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        String head = switch (kind()) {
            case TableGames.BACCARAT -> "♠ 바카라 · BACCARAT ♠";
            case TableGames.DRAGON_TIGER -> "♦ 드래곤 타이거 · DRAGON TIGER ♦";
            default -> "★ 빅 휠 · BIG WHEEL ★";
        };
        header(g, x + 6, y + 5, w - 12, head);
        // 테이블 펠트
        int felt = kind() == TableGames.DRAGON_TIGER ? 0xFF5A0F1C : kind() == TableGames.BIG_WHEEL ? 0xFF1A1030 : 0xFF0F5A32;
        UiKit.round(g, x + 7, y + 23, 224, 90, 4, 0xFF0B0A0D);
        UiKit.round(g, x + 8, y + 24, 222, 88, 4, felt);
        UiKit.outline(g, x + 9, y + 25, 220, 86, 0xFF8A6A1E);
        UiKit.round(g, x + PX - 4, y + PY + PS + 6, PS + 8, 52, 3, FELT2);
        UiKit.round(g, x + 6, y + 188, w - 12, 20, 2, FELT);
        dealer().draw(g, x + PX, y + PY, PS, mood());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        int[] res = t.getIntArray("result").orElse(new int[0]);
        long el = animStart < 0 ? ANIM_MS : Util.getMillis() - animStart;
        float p = Math.min(1F, el / (float) ANIM_MS);
        switch (kind()) {
            case TableGames.BACCARAT -> drawBaccarat(g, res, p);
            case TableGames.DRAGON_TIGER -> drawDragonTiger(g, res, p);
            default -> drawWheel(g, res, p);
        }
        // 칸 위 칩
        String[] ks = keys();
        CompoundTag bets = t.getCompoundOrEmpty("bets"), others = t.getCompoundOrEmpty("others");
        for (int i = 0; i < ks.length; i++) {
            int[] r = rect(i);
            long v = bets.getLongOr(ks[i], 0L);
            if (v > 0) CardArt.chip(g, r[0] + r[2] - 9, r[1] + r[3] - 9, 8, v);
            if (others.getLongOr(ks[i], 0L) > 0) {
                UiKit.circle(g, r[0] + 1, r[1] + 1, 6, 0xFFFFFFFF);
                UiKit.circle(g, r[0] + 2, r[1] + 2, 4, 0xFF5FE0D9);
            }
            if (p >= 1F && res.length > 0 && TableGames.rules(kind()).mult(ks[i], res) > 1) {
                int c = (Util.getMillis() / 200) % 2 == 0 ? 0xFFFFE9A8 : 0xFFFFCF4A;
                UiKit.outline(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, c);
            }
        }
        // 딜러 (로제 · 피에레트)
        Rose.Mood m = mood();
        List<FormattedCharSequence> lines = font.split(Component.literal(dealer().line(m, lineSeed)), PS + 2);
        for (int i = 0; i < Math.min(4, lines.size()); i++) g.text(font, lines.get(i), PX - 1, PY + PS + 10 + i * 10, 0xFFF4EFE6, false);
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L), total = t.getLongOr("total", 0L);
        UiKit.text(g, "가진 칩 " + fmt(clean + dirty) + " · 건 칩 " + fmt(total), 10, 192, 0xFFFFC34D);
        int secs = t.getIntOr("secs", -1);
        if (animating()) UiKit.right(g, kind() == TableGames.BIG_WHEEL ? "바퀴가 도는 중…" : "카드를 나누는 중…", w - 10, 192, 0xFFFFE9A8);
        else if (secs >= 0) UiKit.right(g, "⏱ " + secs + "초 뒤 시작", w - 10, 192, 0xFFFF7FBF);
        if (!animating()) message(g, 10, 201, w - 20);
        var people = t.getListOrEmpty("people");
        if (people.size() > 1) {
            StringBuilder sb = new StringBuilder("같이:");
            for (int i = 0; i < people.size(); i++) {
                if (!(people.get(i) instanceof CompoundTag pt)) continue;
                sb.append(' ').append(pt.getStringOr("name", "?")).append(pt.getBooleanOr("ready", false) ? "✓" : "");
            }
            String line = sb.toString();
            if (font.width(line) > 200) line = font.plainSubstrByWidth(line, 196) + "…";
            UiKit.text(g, line, 12, 100, 0xFF9EE7F0);
        }
    }

    /** 카드 n 장째를 보여 줄 시각 (0~1) */
    private static boolean shown(float p, int order, int count) {
        return p >= (order + 1) / (float) (count + 1);
    }

    private void drawBaccarat(GuiGraphicsExtractor g, int[] r, float p) {
        UiKit.center(g, "플레이어", 64, 28, 0xFF9EC5FF);
        UiKit.center(g, "뱅커", 172, 28, 0xFFFF9EAE);
        if (r.length < 11) {
            for (int i = 0; i < 2; i++) {
                CardArt.card(g, 40 + i * 26, 42, -1);
                CardArt.card(g, 148 + i * 26, 42, -1);
            }
            UiKit.center(g, "칩을 걸고 카드 받기를 누르세요", 118, 82, 0xFFC9C0B3);
            return;
        }
        int count = 4 + (r[3] >= 0 ? 1 : 0) + (r[6] >= 0 ? 1 : 0);
        // 순서: 플레이어1, 뱅커1, 플레이어2, 뱅커2, 플레이어3, 뱅커3
        int[] pc = {r[1], r[2], r[3]}, bc = {r[4], r[5], r[6]};
        int[] porder = {0, 2, 4}, border = {1, 3, r[3] >= 0 ? 5 : 4};
        for (int i = 0; i < 3; i++) {
            if (pc[i] >= 0) CardArt.card(g, 28 + i * 24, 42, shown(p, porder[i], count) ? pc[i] : -1);
            if (bc[i] >= 0) CardArt.card(g, 136 + i * 24, 42, shown(p, border[i], count) ? bc[i] : -1);
        }
        if (p >= 1F) {
            UiKit.big(g, String.valueOf(r[7]), 58, 76, 2, 0xFFFFFFFF);
            UiKit.big(g, String.valueOf(r[8]), 166, 76, 2, 0xFFFFFFFF);
            UiKit.center(g, TableGames.baccDescribe(r), 118, 92, 0xFFFFE9A8);
        }
    }

    private void drawDragonTiger(GuiGraphicsExtractor g, int[] r, float p) {
        UiKit.center(g, "드래곤 龍", 70, 30, 0xFFFF9EAE);
        UiKit.center(g, "타이거 虎", 168, 30, 0xFF9EC5FF);
        UiKit.center(g, "VS", 119, 58, 0xFFE9B949);
        boolean has = r.length >= 2;
        g.pose().pushMatrix();
        g.pose().translate(48, 42);
        g.pose().scale(1.5F, 1.5F);
        CardArt.card(g, 0, 0, has && shown(p, 0, 2) ? r[0] : -1);
        g.pose().popMatrix();
        g.pose().pushMatrix();
        g.pose().translate(146, 42);
        g.pose().scale(1.5F, 1.5F);
        CardArt.card(g, 0, 0, has && shown(p, 1, 2) ? r[1] : -1);
        g.pose().popMatrix();
        if (has && p >= 1F) {
            int d = TableGames.rank(r[0]), ti = TableGames.rank(r[1]);
            UiKit.center(g, d > ti ? "드래곤 승!" : ti > d ? "타이거 승!" : "타이!", 119, 92, 0xFFFFE9A8);
        } else if (!has) UiKit.center(g, "한 장씩, 높은 쪽이 이겨요 (A가 가장 낮음)", 119, 92, 0xFFC9C0B3);
    }

    private static int segColor(int v) {
        return switch (v) {
            case 1 -> 0xFFF2F2F2;
            case 2 -> 0xFF4C8DF6;
            case 5 -> 0xFFC8243A;
            case 10 -> 0xFF2E8B45;
            case 20 -> 0xFF6B2FA3;
            default -> 0xFFE9B949;
        };
    }

    private void drawWheel(GuiGraphicsExtractor g, int[] r, float p) {
        int n = TableGames.WHEEL.length;
        int target = r.length > 0 ? r[0] : 0;
        // 바퀴 띠: 가운데 칸이 결과. 멈추기 전에는 빠르게 흐르다 천천히 멈춘다 (3바퀴 + α)
        float e = 1F - (1F - p) * (1F - p) * (1F - p);
        float pos = animStart < 0 ? target : target - (1F - e) * n * 3;
        int cw = 26, cx = 119, cy = 50;
        int base = (int) Math.floor(pos);
        float frac = pos - base;
        for (int k = -5; k <= 5; k++) {
            int idx = Math.floorMod(base + k, n);
            int v = TableGames.WHEEL[idx];
            int sx = (int) (cx - cw / 2F + (k - frac) * cw);
            if (sx < 12 || sx + cw > 226) continue;
            UiKit.round(g, sx, cy - 16, cw - 2, 34, 2, 0xFF0B0A0D);
            UiKit.round(g, sx + 1, cy - 15, cw - 4, 32, 2, segColor(v));
            int tc = v == 1 ? 0xFF2A1D03 : 0xFFFFFFFF;
            String s = TableGames.segName(v);
            if (v <= 0) s = v == 0 ? "J" : "★";
            UiKit.center(g, s, sx + cw / 2 - 1, cy - 4, tc);
        }
        // 바늘
        UiKit.round(g, cx - 2, cy - 22, 4, 8, 1, 0xFFFFE9A8);
        UiKit.outline(g, cx - cw / 2 - 1, cy - 17, cw, 36, 0xFFFFE9A8);
        if (r.length > 0 && p >= 1F) {
            UiKit.center(g, TableGames.wheelDescribe(r[0]), 119, 90, 0xFFFFE9A8);
        } else if (r.length == 0) UiKit.center(g, "숫자 칸은 그 숫자 배, 조커 · 로고는 40배", 119, 90, 0xFFC9C0B3);
    }
}
