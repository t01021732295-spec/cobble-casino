package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Arena;
import com.snolred.cobblecasino.menu.ArenaMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 몹 투기장 화면: 철창 우리 안 두 몹이 서버가 정한 대본대로 달려들어 때리고, 맞으면 빨갛게 번쩍이며 체력이 깎인다.
 * 마지막 일격에 쓰러지면 K.O. 글자. 아래는 두 몹의 배당 · 최근 전적 · 걸기 버튼.
 */
public class ArenaScreen extends CasinoScreen<ArenaMenu> {
    private static final int AX = 10, AY = 24, AW = 280, AH = 100;
    private static final long ALL = com.snolred.cobblecasino.game.Wager.ALL_IN;
    private boolean big;
    private long unit = 10;
    private long recvMs = Util.getMillis();
    private int seenPhase = -1, lastHitSeen = -1;

    public ArenaScreen(ArenaMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 226);
    }

    private int phase() {
        return st().getIntOr("phase", 0);
    }

    private List<CompoundTag> sides() {
        List<CompoundTag> out = new ArrayList<>();
        for (Tag tg : st().getListOrEmpty("sides")) if (tg instanceof CompoundTag c) out.add(c);
        return out;
    }

    private double ft() {
        long base = st().getLongOr("ft", -999L);
        if (base == -999L) return -999;
        if (phase() != Arena.Phase.FIGHT.ordinal()) return base;
        return base + (Util.getMillis() - recvMs) / 50.0;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        StringBuilder sb = new StringBuilder();
        for (CompoundTag s : sides()) sb.append(s.getStringOr("name", "")).append(s.getLongOr("mine", 0L));
        return phase() + "|" + unit + "|" + big + "|" + sb + "|" + t.getBooleanOr("ready", false) + "|" + t.getLongOr("total", 0L) + "|" + t.getLongOr("max", 500L);
    }

    @Override
    protected void build() {
        CompoundTag t = st();
        boolean open = phase() == Arena.Phase.OPEN.ordinal();
        List<CompoundTag> ss = sides();
        for (int i = 0; i < ss.size(); i++) {
            final int side = i;
            UiButton b = button(ss.get(i).getStringOr("name", "?") + "에 걸기", 14 + i * 140, 156, 132, 14, i == 0 ? UiButton.GREEN : UiButton.STEEL,
                    () -> send(ArenaMenu.A_BET, unit, String.valueOf(side)));
            b.active = open;
        }
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949};
        long max = t.getLongOr("max", 500L);
        long[] units = big ? com.snolred.cobblecasino.game.Wager.BIG_UNITS : Arena.UNITS;
        if (big) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        if (unit != ALL && java.util.Arrays.stream(units).noneMatch(x -> x == unit)) unit = units[0];
        for (int i = 0; i < units.length; i++) {
            long u = units[i];
            UiButton chip = button(UiButton.chipLabel(u), 10 + i * 27, 176, 25, 18, UiButton.chip(colors[i], text[i]), () -> {
                unit = u;
                rebuild();
            });
            chip.setSelected(u == unit);
            chip.active = u <= max;
        }
        UiButton tg = button(big ? "기본" : "큰칩", 118, 176, 24, 18, UiButton.bigToggle(), () -> {
            big = !big;
            rebuild();
        });
        tg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
        UiButton allChip = button("올인", 144, 176, 26, 18, UiButton.allIn(), () -> {
            unit = ALL;
            rebuild();
        });
        allChip.setSelected(unit == ALL);
        allChip.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("고른 뒤 걸기를 누르면 가진 칩을 몽땅 (한 판 최대까지)")));
        UiButton clear = button("거두기", 172, 176, 26, 18, UiButton.DARK, () -> send(ArenaMenu.A_CLEAR));
        clear.active = open && t.getLongOr("total", 0L) > 0;
        boolean ready = t.getBooleanOr("ready", false);
        UiButton go = button(!open ? "경기 중" : ready ? "준비 완료" : "경기 시작!", 200, 174, 90, 22, ready || !open ? UiButton.DARK : UiButton.RED,
                () -> send(ArenaMenu.A_READY));
        go.active = open && !ready && t.getLongOr("total", 0L) > 0;
    }

    @Override
    protected void onState() {
        recvMs = Util.getMillis();
        int ph = phase();
        if (seenPhase >= 0 && ph != seenPhase && ph == Arena.Phase.DONE.ordinal()) {
            long pay = st().getLongOr("payout", 0L), stake = st().getLongOr("stake", 0L);
            if (stake > 0) ClientFx.sound(pay > stake ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.value(), pay > stake ? 1.4F : 0.7F);
        }
        if (ph != Arena.Phase.FIGHT.ordinal()) lastHitSeen = -1;
        seenPhase = ph;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (phase() != Arena.Phase.FIGHT.ordinal()) return;
        double ft = ft();
        int[] who = st().getIntArray("who").orElse(new int[0]);
        int idx = ft < 0 ? -1 : (int) ((ft - 5) / Arena.HIT_TICKS);
        if (ft >= 5 && idx >= 0 && idx < who.length && idx != lastHitSeen) {
            lastHitSeen = idx;
            ClientFx.sound(idx == who.length - 1 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, 0.9F + (float) Math.random() * 0.3F);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 6, y + 5, w - 12, "⚔ 몹 투기장 · MOB ARENA ⚔");
        UiKit.round(g, x + AX - 2, y + AY - 2, AW + 4, AH + 4, 2, 0xFF0B0A0D);
        g.fillGradient(x + AX, y + AY, x + AX + AW, y + AY + AH, 0xFF2B2420, 0xFF3A302A);
        // 모래 바닥
        g.fill(x + AX, y + AY + AH - 22, x + AX + AW, y + AY + AH, 0xFF8A7454);
        for (int i = 0; i < AW; i += 5) g.fill(x + AX + i, y + AY + AH - 22 + (i * 7 % 9), x + AX + i + 1, y + AY + AH - 21 + (i * 7 % 9), 0xFF6E5C40);
        // 철창
        for (int i = 0; i < AW; i += 22) g.fill(x + AX + i, y + AY, x + AX + i + 2, y + AY + AH - 22, 0x668E959D);
        g.fill(x + AX, y + AY + 4, x + AX + AW, y + AY + 6, 0xAA8E959D);
        List<CompoundTag> ss = sides();
        if (ss.size() < 2) return;
        int ph = phase();
        double ft = ft();
        int[] who = st().getIntArray("who").orElse(new int[0]);
        int[] dmg = st().getIntArray("dmg").orElse(new int[0]);
        int winner = st().getIntOr("winner", -1);
        int[] hp = {Arena.HP, Arena.HP};
        int idx = -1, within = 0;
        boolean fighting = ph != Arena.Phase.OPEN.ordinal() && who.length > 0;
        double tt = ph == Arena.Phase.DONE.ordinal() ? 99999 : ft;
        if (fighting && tt >= 0) {
            idx = (int) (tt / Arena.HIT_TICKS);
            within = (int) (tt % Arena.HIT_TICKS);
            for (int k = 0; k < who.length; k++) {
                if (k < idx || (k == idx && within >= 5)) hp[1 - who[k]] -= dmg[k];
            }
        }
        boolean over = hp[0] <= 0 || hp[1] <= 0;
        long now = Util.getMillis();
        for (int i = 0; i < 2; i++) {
            double lunge = 0;
            int flash = 0;
            if (fighting && idx >= 0 && idx < who.length && !over) {
                if (who[idx] == i) lunge = within < 5 ? within / 5.0 : within < 9 ? 1 : Math.max(0, 1 - (within - 9) / 5.0);
                if (who[idx] != i && within >= 5 && within < 11) flash = 6 - Math.abs(within - 7);
            }
            boolean dead = hp[i] <= 0;
            int baseX = i == 0 ? x + AX + 70 : x + AX + AW - 70 - 16;
            int mx = baseX + (int) ((i == 0 ? 1 : -1) * lunge * 60);
            int my = y + AY + AH - 22 - 52 + (int) (Math.sin(now / 250.0 + i) * 1.5);
            float swing = (float) Math.max(0, lunge - 0.5) * 2;
            if (dead) {
                // 쓰러짐: 옆으로 누워 흐려짐
                g.fill(baseX - 10, y + AY + AH - 30, baseX + 40, y + AY + AH - 22, 0x66000000);
                Sprites.face(g, ss.get(i).getIntOr("kind", 0), baseX - 8, y + AY + AH - 38, 2, 0);
            } else {
                Sprites.mob(g, ss.get(i).getIntOr("kind", 0), mx, my, 2, i == 0, swing, flash);
            }
            // 체력 막대
            int bx = i == 0 ? x + AX + 10 : x + AX + AW - 110;
            g.fill(bx, y + AY + 10, bx + 100, y + AY + 18, 0xFF15121A);
            int fillW = (int) (98 * Math.max(0, hp[i]) / (double) Arena.HP);
            int hc = hp[i] > 12 ? 0xFF34C075 : hp[i] > 6 ? 0xFFFFB020 : 0xFFE5484D;
            if (i == 0) g.fill(bx + 1, y + AY + 11, bx + 1 + fillW, y + AY + 17, hc);
            else g.fill(bx + 99 - fillW, y + AY + 11, bx + 99, y + AY + 17, hc);
            if (ph == Arena.Phase.DONE.ordinal() && winner == i) {
                for (int k = 0; k < 6; k++) {
                    int sx = mx + 8 + (int) (Math.cos(now / 200.0 + k) * 20), sy = my - 8 + (int) (Math.sin(now / 200.0 + k) * 8);
                    g.fill(sx, sy, sx + 2, sy + 2, 0xFFFFE9A8);
                }
            }
        }
        // 떠오르는 피해 숫자는 글씨 단계에서
        UiKit.round(g, x + 10, y + 128, 136, 44, 2, FELT2);
        UiKit.round(g, x + 154, y + 128, 136, 44, 2, FELT2);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        List<CompoundTag> ss = sides();
        int ph = phase();
        double ft = ft();
        if (ss.size() == 2) {
            UiKit.text(g, ss.get(0).getStringOr("name", "?"), AX + 10, AY + 20, 0xFFF4EFE6);
            UiKit.right(g, ss.get(1).getStringOr("name", "?"), AX + AW - 10, AY + 20, 0xFFF4EFE6);
            UiKit.big(g, "VS", AX + AW / 2 - UiKit.bigWidth("VS", 2) / 2, AY + 12, 2, 0xFFFF4FA3);
            for (int i = 0; i < 2; i++) {
                CompoundTag s = ss.get(i);
                int cx = 14 + i * 144;
                UiKit.text(g, s.getStringOr("name", "?") + "  배당 " + String.format("%.2f×", s.getIntOr("odds", 100) / 100.0), cx, 131, 0xFFFFE9A8);
                int[] f = s.getIntArray("form").orElse(new int[0]);
                StringBuilder sb = new StringBuilder("최근 ");
                if (f.length == 0) sb.append("기록 없음");
                for (int v : f) sb.append(v == 1 ? "승" : "패");
                UiKit.text(g, sb.toString(), cx, 142, 0xFFC9C0B3);
                long mine = s.getLongOr("mine", 0L);
                UiKit.right(g, mine > 0 ? "내 칩 " + fmt(mine) : "", cx + 128, 142, 0xFF8CF0B0);
            }
            int[] who = t.getIntArray("who").orElse(new int[0]);
            int[] dmg = t.getIntArray("dmg").orElse(new int[0]);
            if (ph == Arena.Phase.FIGHT.ordinal() && ft >= 0) {
                int idx = (int) (ft / Arena.HIT_TICKS), within = (int) (ft % Arena.HIT_TICKS);
                if (idx < who.length && within >= 5) {
                    int victim = 1 - who[idx];
                    int vx = victim == 0 ? AX + 78 : AX + AW - 78;
                    int vy = AY + 30 - (within - 5) * 2;
                    UiKit.center(g, "-" + dmg[idx], vx, vy, 0xFFFF5A6E);
                }
            } else if (ph == Arena.Phase.FIGHT.ordinal()) {
                UiKit.center(g, "준비… " + (int) Math.ceil(-ft / 20.0), AX + AW / 2, AY + 40, 0xFFFFE9A8);
            }
            if (ph == Arena.Phase.DONE.ordinal()) {
                UiKit.big(g, "K.O.", AX + AW / 2 - UiKit.bigWidth("K.O.", 3) / 2, AY + 34, 3, 0xFFFF4FA3);
                int wnr = t.getIntOr("winner", 0);
                UiKit.center(g, ss.get(Math.max(0, Math.min(1, wnr))).getStringOr("name", "?") + " 승!", AX + AW / 2, AY + 62, 0xFFFFE9A8);
            } else if (ph == Arena.Phase.OPEN.ordinal()) {
                int secs = t.getIntOr("secs", -1);
                String wait = secs >= 0 ? "경기까지 " + secs + "초" : "칩을 걸면 30초 뒤 시작";
                int ww = font.width(wait);
                // 몹 그림 위에 글자가 겹쳐 안 읽히지 않게 어두운 띠를 깔아 준다
                UiKit.round(g, AX + AW / 2 - ww / 2 - 4, AY + 38, ww + 8, 12, 2, 0xC0101216);
                UiKit.center(g, wait, AX + AW / 2, AY + 40, 0xFFFFE9A8);
            }
        }
        UiKit.text(g, "건 칩 " + fmt(t.getLongOr("total", 0L)) + " · 가진 칩 " + fmt(t.getLongOr("clean", 0L) + t.getLongOr("dirty", 0L)), 10, 199, 0xFFC9C0B3);
        message(g, 10, 211, 280);
    }
}
