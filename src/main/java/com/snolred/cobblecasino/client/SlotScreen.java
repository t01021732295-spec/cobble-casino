package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.SlotGame;
import com.snolred.cobblecasino.menu.SlotMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 슬롯머신 화면 (디자인 시안: 전구 테두리 · COBBLE SLOTS · 공유 잭팟 · 릴 3개 · 오른쪽 레버 · 칩 판돈 버튼 · 당첨표).
 * 결과는 서버가 이미 정해 보냈고, 화면은 릴을 0.6 · 0.9 · 1.2초에 차례로 멈춘다.
 * 다이아 3개면 금빛 번쩍임, 크리퍼 3개면 쉬익 소리 뒤 폭발음과 화면 흔들림.
 */
public class SlotScreen extends CasinoScreen<SlotMenu> {
    private static final ItemStack[] ICON = {new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD), new ItemStack(Items.GOLD_INGOT),
            new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE), new ItemStack(Items.CREEPER_HEAD)};
    private static final long[] STOP = {600, 900, 1200};
    private static final int REEL_X = 14, REEL_Y = 40, REEL_W = 54, REEL_H = 58;

    private int seenSpin = -1;
    private long animStart = -1;
    private int stopped = 3;
    private boolean finished = true;
    private long shakeUntil;
    private final List<UiButton> lockable = new ArrayList<>();
    private LeverButton lever;

    public SlotScreen(SlotMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 206);
    }

    private boolean spinning() {
        return animStart >= 0 && Util.getMillis() - animStart < STOP[2] + 150;
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return t.getLongOr("bet", 10L) + "|" + t.getLongOr("max", 500L) + "|" + t.getIntOr("free", 0);
    }

    @Override
    protected void build() {
        lockable.clear();
        CompoundTag t = st();
        long bet = t.getLongOr("bet", 10L), max = t.getLongOr("max", 500L);
        int[] colors = {0xFFF2F2F2, 0xFFC8243A, 0xFF2E8B45, 0xFF22262A};
        int[] text = {0xFF2A1D03, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE9B949};
        for (int i = 0; i < SlotGame.BETS.length; i++) {
            long b = SlotGame.BETS[i];
            UiButton chip = button(fmt(b), 14 + i * 40, 166, 36, 22, UiButton.chip(colors[i], text[i]), () -> send(SlotMenu.A_BET, b, ""));
            chip.setSelected(b == bet);
            chip.active = b <= max;
            lockable.add(chip);
        }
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
        if (seenSpin < 0) {
            seenSpin = spin;
            return;
        }
        if (spin != seenSpin) {
            seenSpin = spin;
            animStart = Util.getMillis();
            stopped = 0;
            finished = false;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean busy = spinning();
        for (UiButton b : lockable) if (b.getMessage().getString().equals("SPIN")) b.active = !busy;
        if (lever != null) lever.active = !busy;
        if (animStart < 0) return;
        long el = Util.getMillis() - animStart;
        while (stopped < 3 && el >= STOP[stopped]) {
            stopped++;
            ClientFx.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4F + stopped * 0.15F);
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

    /** 지금 릴에 보일 심볼 (돌아가는 중이면 빠르게 바뀜) */
    private int symbol(int reel) {
        int fin = st().getIntOr("r" + reel, reel == 1 ? SlotGame.GOLD : reel * 2 % 6);
        if (animStart < 0 || reel < stopped) return fin;
        long el = Util.getMillis() - animStart;
        return (int) ((el / 55 + reel * 7 + (el / 55) * reel) % 6);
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
            g.fill(rx, y + REEL_Y, rx + REEL_W, y + REEL_Y + 6, 0x33000000);
            g.fill(rx, y + REEL_Y + REEL_H - 6, rx + REEL_W, y + REEL_Y + REEL_H, 0x33000000);
            if (animStart >= 0 && i >= stopped) {
                // 돌아가는 줄무늬
                long off = (Util.getMillis() / 25) % 12;
                for (int s = -12; s < REEL_H; s += 12) {
                    int sy = (int) (y + REEL_Y + s + off);
                    if (sy >= y + REEL_Y && sy < y + REEL_Y + REEL_H - 2) g.fill(rx + 3, sy, rx + REEL_W - 3, sy + 2, 0x22000000);
                }
            }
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
        UiKit.bold(g, "COBBLE SLOTS", 14, 22, 0xFFFFE9A8);
        UiKit.round(g, 104, 19, 120, 14, 2, 0xFF0B0B0B);
        UiKit.text(g, "공유 잭팟", 108, 22, 0xFFFF8A9B);
        UiKit.right(g, fmt(t.getLongOr("pot", 5000L)), 220, 22, (Util.getMillis() / 500) % 2 == 0 ? 0xFFFF2D4A : 0xFFFF5A6E);
        // 릴
        for (int i = 0; i < 3; i++) {
            int rx = REEL_X + i * (REEL_W + 2);
            ClientFx.item(g, ICON[symbol(i)], rx + (REEL_W - 32) / 2, REEL_Y + (REEL_H - 32) / 2, 2.0F);
        }
        boolean busy = spinning();
        boolean shown = !busy && animStart >= 0;
        long bet = t.getLongOr("bet", 10L), pay = t.getLongOr("payout", 0L);
        // 계기판: 가진 칩 · 베팅 · 당첨
        long clean = t.getLongOr("clean", 0L), dirty = t.getLongOr("dirty", 0L);
        UiKit.text(g, "칩 " + fmt(clean + dirty), 18, 113, 0xFFFFC34D);
        UiKit.text(g, "더러운 " + fmt(dirty), 18, 122, 0xFFB08A7A);
        UiKit.text(g, "베팅 " + fmt(bet), 92, 113, 0xFF7FE8F0);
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
