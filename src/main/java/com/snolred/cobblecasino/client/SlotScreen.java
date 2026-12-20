package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.SlotGame;
import com.snolred.cobblecasino.menu.SlotMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 슬롯머신 화면 (디자인 시안: 전구 테두리 · COBBLE SLOTS · 공유 잭팟 · 릴 3개 · 오른쪽 레버 · 칩 판돈 버튼 · 당첨표).
 * 결과는 서버가 이미 정해 보냈고, 화면은 릴 띠를 실제처럼 굴린다: 레버를 당기면 살짝 뒤로 감겼다가 빨라지고(빠를 땐 잔상),
 * 1.1 · 1.55 · 2.0초에 차례로 천천히 멈추며 조금 넘어갔다 튕겨 돌아온다.
 * 다이아 3개면 금빛 번쩍임, 크리퍼 3개면 쉬익 소리 뒤 폭발음과 화면 흔들림.
 */
public class SlotScreen extends CasinoScreen<SlotMenu> {
    private static final ItemStack[] ICON = {new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD), new ItemStack(Items.GOLD_INGOT),
            new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE), new ItemStack(Items.CREEPER_HEAD)};
    /** 릴이 멈추는 때 (ms): 차례로 하나씩 */
    private static final long[] STOP = {1100, 1550, 2000};
    /** 멈춘 뒤 튕겼다 돌아오는 시간 */
    private static final long BOUNCE = 220;
    /** 릴 띠: 실제 슬롯처럼 심볼이 정해진 순서로 줄지어 돈다 (릴마다 시작 칸이 다름) */
    private static final int[] STRIP = {0, 4, 2, 5, 3, 1, 4, 3, 2, 5, 1, 3, 4, 2};
    private static final int CELL = 40;
    private static final int REEL_X = 14, REEL_Y = 40, REEL_W = 54, REEL_H = 58;

    private int seenSpin = -1;
    /** 릴마다 띠 위치 (칸 단위) · 이번 판 출발 위치 · 이번 판에 갈 거리 */
    private final double[] from = new double[3], dist = new double[3];
    private boolean placed;
    private long lastTick;
    private long animStart = -1;
    private int stopped = 3;
    private boolean finished = true;
    private long shakeUntil;
    private boolean big;
    private final List<UiButton> lockable = new ArrayList<>();
    private LeverButton lever;

    public SlotScreen(SlotMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 206);
    }

    private boolean spinning() {
        return animStart >= 0 && Util.getMillis() - animStart < STOP[2] + BOUNCE;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return big + "|" + t.getLongOr("bet", 10L) + "|" + t.getLongOr("max", 500L) + "|" + t.getIntOr("free", 0) + "|" + t.getBooleanOr("allin", false)
                + "|" + t.getBooleanOr("vvip", false);
    }

    @Override
    protected void build() {
        lockable.clear();
        CompoundTag t = st();
        long bet = t.getLongOr("bet", 10L), max = t.getLongOr("max", 500L);
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949};
        boolean vvip = t.getBooleanOr("vvip", false), allIn = t.getBooleanOr("allin", false);
        long[] bets = vvip || big ? SlotGame.VVIP_BETS : SlotGame.BETS;
        if (big && !vvip) {
            colors = UiButton.BIG_COLORS;
            text = UiButton.BIG_TEXT;
        }
        for (int i = 0; i < bets.length; i++) {
            long b = bets[i];
            UiButton chip = button(UiButton.chipLabel(b), 14 + i * 28, 166, 26, 22, UiButton.chip(colors[i], text[i]), () -> send(SlotMenu.A_BET, b, ""));
            chip.setSelected(b == bet && !allIn);
            chip.active = b <= max;
            lockable.add(chip);
        }
        if (!vvip) {
            UiButton tg = button(big ? "기본" : "큰칩", 126, 166, 24, 22, UiButton.bigToggle(), () -> {
                big = !big;
                rebuild();
            });
            tg.setTooltip(Tooltip.create(Component.literal("작은 칩 ↔ 큰 칩 (1천 · 5천 · 1만 · 5만)")));
            lockable.add(tg);
        }
        UiButton allChip = button("올인", 152, 166, 24, 22, UiButton.allIn(), () -> send(SlotMenu.A_ALLIN));
        allChip.setSelected(allIn);
        allChip.setTooltip(Tooltip.create(Component.literal("켜면 다음 한 판에 가진 칩을 몽땅 걸어요 (한 판 최대까지)")));
        lockable.add(allChip);
        UiButton spin = button("SPIN", 178, 164, 52, 26, UiButton.RED, this::spin);
        lockable.add(spin);
        int free = t.getIntOr("free", 0);
        if (free > 0) {
            UiButton fb = button("VIP 무료 " + free, 234, 164, 58, 26, UiButton.GOLD, () -> {
                if (!spinning()) send(SlotMenu.A_FREE);
            });
            lockable.add(fb);
        }
        lever = addRenderableWidget(new LeverButton(leftPos + 196, topPos + 34, 22, 80, this::spin));
    }

    private void spin() {
        if (spinning()) return;
        send(SlotMenu.A_SPIN);
    }

    @Override
    protected void onState() {
        int spin = st().getIntOr("spin", 0);
        if (!placed) {
            placed = true;
            for (int i = 0; i < 3; i++) from[i] = indexOf(i, finalSymbol(i), 0);
        }
        if (seenSpin < 0) {
            seenSpin = spin;
            return;
        }
        if (spin != seenSpin) {
            seenSpin = spin;
            for (int i = 0; i < 3; i++) {
                double now = animStart < 0 ? from[i] : pos(i, Util.getMillis() - animStart);
                double start = Math.floor(now + 0.5);
                int target = indexOf(i, finalSymbol(i), (int) start);
                int n = STRIP.length;
                int ahead = Math.floorMod(target - (int) start, n);
                from[i] = start;
                dist[i] = ahead + n * (3 + i);
            }
            animStart = Util.getMillis();
            stopped = 0;
            finished = false;
        }
    }

    private int finalSymbol(int reel) {
        return st().getIntOr("r" + reel, reel == 1 ? SlotGame.GOLD : reel * 2 % 6);
    }

    /** 이 릴의 띠에서 sym 이 있는 칸 (start 뒤로 가장 가까운 것) */
    private static int indexOf(int reel, int sym, int start) {
        int n = STRIP.length;
        for (int k = 0; k < n; k++) {
            int idx = start + k;
            if (STRIP[Math.floorMod(idx + reel * 5, n)] == sym) return idx;
        }
        return start;
    }

    private static int symbolAt(int reel, int idx) {
        return STRIP[Math.floorMod(idx + reel * 5, STRIP.length)];
    }

    /**
     * 시간 el(ms)에서 릴 띠 위치. 뒤로 살짝 감았다가(레버 당김) → 빨라지고 → 일정하게 돌다 → 천천히 멈추고 → 조금 넘어갔다 튕겨 돌아온다.
     */
    private double pos(int reel, long el) {
        double T = STOP[reel], D = dist[reel];
        if (el <= 0) return from[reel];
        if (el >= T + BOUNCE) return from[reel] + D;
        if (el >= T) {
            double u = (el - T) / (double) BOUNCE;
            return from[reel] + D + 0.28 * Math.sin(Math.PI * u) * (1 - u) * 1.6;
        }
        double wind = el < 140 ? -0.22 * Math.sin(Math.PI * el / 140.0) : 0;
        // 가속 a · 등속 · 감속 c 구간을 이어 붙인 속도 곡선을 정확히 D 칸이 되게 맞춘다
        double a = 260, c = Math.min(520, T * 0.45), b = T - a - c;
        double area = a / 2 + b + c / 2;
        double t = el, s;
        if (t < a) s = (t * t / (2 * a)) / area;
        else if (t < a + b) s = (a / 2 + (t - a)) / area;
        else {
            double u = (t - a - b) / c;
            s = (a / 2 + b + c * (u - u * u / 2)) / area;
        }
        return from[reel] + D * s + wind;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean busy = spinning();
        for (UiButton b : lockable) if (b.getMessage().getString().equals("SPIN")) b.active = !busy;
        if (lever != null) lever.active = !busy;
        if (animStart < 0) return;
        long el = Util.getMillis() - animStart;
        // 릴이 돌 때 칸이 지나갈 때마다 딸깍 (빠를수록 촘촘히)
        if (busy && stopped < 3 && el > 140) {
            double v = pos(stopped, el) - pos(stopped, el - 50);
            long gap = v > 0.6 ? 70 : v > 0.25 ? 110 : 170;
            if (Util.getMillis() - lastTick > gap) {
                lastTick = Util.getMillis();
                ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 2.0F - stopped * 0.1F);
            }
        }
        while (stopped < 3 && el >= STOP[stopped]) {
            stopped++;
            ClientFx.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.9F + stopped * 0.1F);
            ClientFx.sound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.5F);
        }
        if (!finished && stopped == 3) {
            finished = true;
            CompoundTag t = st();
            long pay = t.getLongOr("payout", 0L), bet = t.getLongOr("bet", 10L);
            if (t.getBooleanOr("creeper", false)) {
                ClientFx.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.1F);
                shakeUntil = Util.getMillis() + 550;
            } else if (t.getBooleanOr("jackpot", false)) {
                ClientFx.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            } else if (pay > bet) {
                ClientFx.sound(SoundEvents.PLAYER_LEVELUP, 1.6F);
            } else if (pay > 0) {
                ClientFx.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
            }
        }
    }

    /** 릴 하나 그리기: 띠를 위에서 아래로 굴리고, 빠를 때는 심볼이 세로로 늘어나며 잔상이 남는다 */
    private void drawReel(GuiGraphicsExtractor g, int reel, int rx, int ry) {
        long el = animStart < 0 ? 0 : Util.getMillis() - animStart;
        double p = animStart < 0 ? from[reel] : pos(reel, el);
        double v = animStart < 0 ? 0 : Math.abs(pos(reel, el) - pos(reel, el - 16));
        float stretch = (float) Math.min(0.9, v * 1.4);
        int base = (int) Math.floor(p);
        double frac = p - base;
        int cy = ry + REEL_H / 2;
        g.enableScissor(rx, ry, rx + REEL_W, ry + REEL_H);
        // 띠는 아래로 흐른다: 위치가 늘면 심볼이 아래로 내려감. 빠를 땐 위쪽에 흐린 잔상을 먼저 깔고 덮는다
        if (v > 0.18) {
            for (int k = -2; k <= 2; k++) {
                int iy = (int) Math.round(cy + (k + frac) * CELL);
                drawIcon(g, symbolAt(reel, base - k), rx + REEL_W / 2, iy - (int) (v * CELL * 0.45), stretch);
            }
            g.fill(rx, ry, rx + REEL_W, ry + REEL_H, 0x99F4EEE2);
        }
        for (int k = -2; k <= 2; k++) {
            int iy = (int) Math.round(cy + (k + frac) * CELL);
            drawIcon(g, symbolAt(reel, base - k), rx + REEL_W / 2, iy, stretch);
        }
        if (v > 0.18) {
            int a = (int) Math.min(60, v * 60);
            g.fill(rx, ry, rx + REEL_W, ry + REEL_H, (a << 24) | 0xF4EEE2);
            long off = (Util.getMillis() / 12) % 9;
            for (int s = -9; s < REEL_H; s += 9) {
                int sy = (int) (ry + s + off);
                if (sy >= ry) g.fill(rx + 2, sy, rx + REEL_W - 2, sy + 1, 0x18000000);
            }
        }
        g.disableScissor();
        // 둥근 릴처럼 위아래 그늘
        g.fillGradient(rx, ry, rx + REEL_W, ry + 14, 0x88000000, 0x00000000);
        g.fillGradient(rx, ry + REEL_H - 14, rx + REEL_W, ry + REEL_H, 0x00000000, 0x88000000);
        g.fill(rx + REEL_W - 3, ry, rx + REEL_W, ry + REEL_H, 0x22000000);
        g.fill(rx, ry, rx + 2, ry + REEL_H, 0x33FFFFFF);
    }

    private static void drawIcon(GuiGraphicsExtractor g, int sym, int cx, int cy, float stretch) {
        float sx = 2.0F - stretch * 0.3F, sy = 2.0F * (1F + stretch);
        g.pose().pushMatrix();
        g.pose().translate(cx - 8 * sx, cy - 8 * sy);
        g.pose().scale(sx, sy);
        g.item(ICON[sym], 0, 0);
        g.pose().popMatrix();
    }

    private float leverPull() {
        if (animStart < 0) return 0;
        long el = Util.getMillis() - animStart;
        if (el < 180) return el / 180F;
        if (el < 420) return 1F - (el - 180) / 240F;
        return 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (lever != null) lever.pulled = leverPull();
        long now = Util.getMillis();
        if (now < shakeUntil) {
            int dx = (int) ((now / 30) % 5) - 2, dy = (int) ((now / 40) % 3) - 1;
            g.pose().pushMatrix();
            g.pose().translate(dx * 2, dy * 2);
            super.extractRenderState(g, mouseX, mouseY, partialTick);
            g.pose().popMatrix();
        } else {
            super.extractRenderState(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        CompoundTag t = st();
        boolean win = !spinning() && animStart >= 0 && t.getLongOr("payout", 0L) > 0;
        boolean jackpot = !spinning() && animStart >= 0 && t.getBooleanOr("jackpot", false);
        vegasPanel(g, x, y, w, h);
        // 전구 테두리 (번갈아 깜빡임)
        long blink = Util.getMillis() / (win ? 120 : 400);
        for (int i = 0; i < 24; i++) {
            boolean on = (i + blink) % 2 == 0;
            int c = on ? (jackpot ? 0xFFFFF1A8 : 0xFFFFCF4A) : 0xFF6B4A1A;
            UiKit.circle(g, x + 10 + i * 12, y + 6, 5, c);
        }
        // 기계 본체
        UiKit.round(g, x + 6, y + 16, 222, 144, 3, 0xFF0B0A0D);
        UiKit.roundGradient(g, x + 7, y + 17, 220, 142, 3, 0xFF8A1A2C, 0xFF4A0D18);
        UiKit.outline(g, x + 8, y + 18, 218, 140, 0xFFE9B949);
        // 릴 창
        UiKit.round(g, x + REEL_X - 4, y + REEL_Y - 4, REEL_W * 3 + 12, REEL_H + 8, 3, 0xFF0B0A0D);
        for (int i = 0; i < 3; i++) {
            int rx = x + REEL_X + i * (REEL_W + 2);
            g.fillGradient(rx, y + REEL_Y, rx + REEL_W, y + REEL_Y + REEL_H, 0xFFFBF7EF, 0xFFE6DDD0);
            drawReel(g, i, rx, y + REEL_Y);
            if (win && t.getIntOr("mult", 0) > 0) UiKit.outline(g, rx - 1, y + REEL_Y - 1, REEL_W + 2, REEL_H + 2, 0xFFFFCF4A);
        }
        // 당첨선
        g.fill(x + REEL_X - 4, y + REEL_Y + REEL_H / 2, x + REEL_X, y + REEL_Y + REEL_H / 2 + 2, 0xFFFF2D4A);
        g.fill(x + REEL_X + REEL_W * 3 + 4, y + REEL_Y + REEL_H / 2, x + REEL_X + REEL_W * 3 + 8, y + REEL_Y + REEL_H / 2 + 2, 0xFFFF2D4A);
        // 계기판
        UiKit.screen(g, x + 14, y + 110, 170, 22, 0xFF0B0B0B, 0xFF151515);
        // 칩 투입구 장식
        UiKit.groove(g, x + 196, y + 122, 22, 4);
        // 당첨표
        UiKit.round(g, x + 232, y + 16, 62, 184, 3, 0xFF0B0A0D);
        UiKit.round(g, x + 233, y + 17, 60, 182, 3, FELT);
        if (jackpot) UiKit.outline(g, x + 1, y + 1, w - 2, h - 2, (Util.getMillis() / 150) % 2 == 0 ? 0xFFFFF1A8 : 0xFFFF4FA3);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        // 제목 · 잭팟
        boolean vvipSlot = t.getBooleanOr("vvip", false);
        UiKit.bold(g, vvipSlot ? "VVIP SLOTS" : "COBBLE SLOTS", 14, 22, vvipSlot ? 0xFFE0B0FF : 0xFFFFE9A8);
        UiKit.round(g, 104, 19, 120, 14, 2, 0xFF0B0B0B);
        UiKit.text(g, "공유 잭팟", 108, 22, 0xFFFF8A9B);
        UiKit.right(g, fmt(t.getLongOr("pot", 5000L)), 220, 22, (Util.getMillis() / 500) % 2 == 0 ? 0xFFFF2D4A : 0xFFFF5A6E);
        boolean busy = spinning();
        boolean shown = !busy && animStart >= 0;
        long bet = t.getLongOr("bet", 10L), pay = t.getLongOr("payout", 0L);
        // 계기판: 가진 칩 · 베팅 · 당첨
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L);
        UiKit.text(g, "칩 " + fmt(clean + dirty), 18, 113, 0xFFFFC34D);
        UiKit.text(g, "더러운 " + fmt(dirty), 18, 122, 0xFFB08A7A);
        if (t.getBooleanOr("allin", false)) UiKit.text(g, "베팅 올인!", 92, 113, (Util.getMillis() / 300) % 2 == 0 ? 0xFFFF5A6E : 0xFFFFE066);
        else UiKit.text(g, "베팅 " + fmt(bet), 92, 113, 0xFF7FE8F0);
        UiKit.text(g, "당첨 " + (shown ? fmt(pay) : "-"), 92, 122, shown && pay > 0 ? 0xFF8CF0B0 : 0xFFC9C0B3);
        if (busy) UiKit.text(g, "릴이 돌아가는 중…", 14, 140, 0xFFFFE9A8);
        else if (shown || animStart < 0) message(g, 14, 136, 214);
        if (shown && t.getBooleanOr("jackpot", false)) {
            int c = (Util.getMillis() / 150) % 2 == 0 ? 0xFFFFF1A8 : 0xFFFF4FA3;
            UiKit.big(g, "JACKPOT!", 27, 59, 3, 0xFF2A1D03);
            UiKit.big(g, "JACKPOT!", 26, 58, 3, c);
        }
        UiKit.right(g, "최대 " + fmt(t.getLongOr("max", 500L)), 180, 113, 0xFF9A8F84);
        // 당첨표
        UiKit.center(g, "당첨표", 263, 21, 0xFFFFE9A8);
        int[][] rows = {{0, 0, 0}, {1, 1, 1}, {2, 2, 2}, {3, 3, 3}, {4, 4, 4}, {0, 0, -1}, {5, 5, 5}};
        String[] mult = {"×200", "×60", "×25", "×12", "×6", "×2", "꽝"};
        for (int r = 0; r < rows.length; r++) {
            int ry = 32 + r * 20;
            if (r % 2 == 0) g.fill(235, ry - 3, 291, ry + 14, 0x18FFFFFF);
            for (int k = 0; k < 3; k++) if (rows[r][k] >= 0) ClientFx.item(g, ICON[rows[r][k]], 236 + k * 9, ry + 1, 0.5F);
            UiKit.right(g, mult[r], 290, ry + 1, r == 0 ? 0xFFFFE9A8 : r == 6 ? 0xFFFF8A9B : 0xFFF4EFE6);
        }
        UiKit.text(g, "앞 2칸", 237, 174, 0xFF9A8F84);
        UiKit.right(g, "원금", 290, 174, 0xFFC9C0B3);
        for (int k = 0; k < 3; k++) ClientFx.item(g, ICON[0], 236 + k * 9, 187, 0.5F);
        UiKit.right(g, "+잭팟", 290, 186, 0xFFFFCF4A);
    }
}
