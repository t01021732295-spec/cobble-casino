package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.game.Lotto;
import com.snolred.cobblecasino.menu.LottoMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/**
 * 복권 판매기 화면. 두 탭:
 * 주간 복권: 공이 튀는 추첨 통 · 숫자판 1~30 · 지난 추첨 번호(처음 보면 공이 하나씩 굴러 나옴) · 당첨금 받기.
 * 즉석 복권: 은박을 마우스로 문질러 긁는다 (누른 채 끌기). 6칸이 다 드러나면 결과.
 */
public class LottoScreen extends CasinoScreen<LottoMenu> {
    private static int seenDrawStatic = -1;
    private int tab;
    private final TreeSet<Integer> picked = new TreeSet<>();
    private long drawAnim = -1;
    private int seenCard = -1;
    /** 은박: 칸 6개 × 6×4 조각 */
    private final boolean[][] foil = new boolean[6][24];
    private boolean revealed = true, announced = true;
    private long lastScratchSound;

    public LottoScreen(LottoMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, 226);
    }

    @Override
    protected String layoutKey() {
        CompoundTag t = st();
        return tab + "|" + picked + "|" + t.getLongOr("win", 0L) + "|" + t.getListOrEmpty("mine").size() + "|" + revealed + "|" + t.getIntOr("card_id", 0);
    }

    @Override
    protected void build() {
        button("주간 복권", 10, 22, 70, 14, tab == 0 ? UiButton.GOLD : UiButton.DARK, () -> {
            tab = 0;
            rebuild();
        });
        button("즉석 복권", 84, 22, 70, 14, tab == 1 ? UiButton.GOLD : UiButton.DARK, () -> {
            tab = 1;
            rebuild();
        });
        CompoundTag t = st();
        if (tab == 0) {
            for (int n = 1; n <= Lotto.MAX_NUM; n++) {
                final int num = n;
                int col = (n - 1) % 6, row = (n - 1) / 6;
                UiButton b = button(String.valueOf(n), 160 + col * 22, 44 + row * 18, 20, 16,
                        picked.contains(n) ? UiButton.chip(0xFFC8243A, 0xFFFFFFFF) : UiButton.chip(0xFFFBF7EF, 0xFF2A1D03), () -> {
                            if (picked.contains(num)) picked.remove(num);
                            else if (picked.size() < Lotto.PICK) picked.add(num);
                            ClientFx.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F);
                            rebuild();
                        });
                b.setSelected(picked.contains(n));
            }
            button("자동 고르기", 160, 138, 64, 16, UiButton.DARK, () -> {
                picked.clear();
                for (int v : Lotto.quickPick(net.minecraft.util.RandomSource.create())) picked.add(v);
                rebuild();
            });
            UiButton buy = button("1장 · " + Lotto.PRICE + "칩", 228, 138, 62, 16, UiButton.RED, () -> {
                StringBuilder sb = new StringBuilder();
                for (int v : picked) sb.append(sb.length() > 0 ? "," : "").append(v);
                send(LottoMenu.A_BUY, 1, sb.toString());
                picked.clear();
            });
            buy.active = picked.size() == Lotto.PICK;
            button("자동 5장 · " + fmt(Lotto.PRICE * 5L) + "칩", 160, 158, 130, 16, UiButton.GOLD, () -> send(LottoMenu.A_QUICK, 5, ""));
            long win = t.getLongOr("win", 0L);
            UiButton claim = button(win > 0 ? "당첨금 받기 · " + fmt(win) + "칩" : "받을 당첨금 없음", 10, 178, 140, 18, win > 0 ? UiButton.GREEN : UiButton.DARK,
                    () -> send(LottoMenu.A_CLAIM));
            claim.active = win > 0;
            button("추첨 다시 보기", 160, 178, 130, 18, UiButton.DARK, () -> drawAnim = Util.getMillis());
        } else {
            button("한 장 사기 · 50칩", 160, 150, 130, 20, UiButton.RED, () -> send(LottoMenu.A_SCRATCH));
            UiButton all = button("다 긁기", 160, 174, 130, 18, UiButton.DARK, () -> {
                for (boolean[] f : foil) java.util.Arrays.fill(f, false);
            });
            all.active = !revealed;
        }
    }

    @Override
    protected void onState() {
        CompoundTag t = st();
        int id = t.getIntOr("draw_id", 0);
        if (id > 0 && id != seenDrawStatic) {
            seenDrawStatic = id;
            drawAnim = Util.getMillis();
        }
        int card = t.getIntOr("card_id", 0);
        if (card != seenCard) {
            if (seenCard >= 0 && card > 0) {
                for (boolean[] f : foil) java.util.Arrays.fill(f, true);
                revealed = false;
                announced = false;
            }
            seenCard = card;
        }
    }

    private boolean allScratched() {
        for (boolean[] f : foil) {
            int left = 0;
            for (boolean b : f) if (b) left++;
            if (left > 6) return false;
        }
        return true;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!revealed && allScratched()) {
            for (boolean[] f : foil) java.util.Arrays.fill(f, false);
            revealed = true;
            rebuild();
        }
        if (revealed && !announced) {
            announced = true;
            long prize = st().getLongOr("card_prize", 0L);
            ClientFx.sound(prize > 0 ? (prize > 50 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP) : SoundEvents.NOTE_BLOCK_BASS.value(),
                    prize > 0 ? 1.4F : 0.7F);
        }
    }

    private static final int CX = 16, CY = 48, CW = 40, CH = 30;

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        vegasPanel(g, x, y, w, h);
        header(g, x + 160, y + 5, 130, tab == 0 ? "WEEKLY LOTTO" : "LUCKY SCRATCH");
        long now = Util.getMillis();
        if (tab == 0) {
            // 추첨 통: 유리 원 안에서 공 15개가 튄다
            int dx = x + 42, dy = y + 50, d = 62; // 위 '당첨금 풀' 글자와 겹치지 않게 작게
            UiKit.circle(g, dx - 3, dy - 3, d + 6, 0xFFE9D9A6);
            UiKit.circle(g, dx, dy, d, 0xFF3A2440);
            for (int i = 0; i < 15; i++) {
                double a = now / (380.0 + i * 37) + i * 1.7;
                double r = 15 + 7 * Math.sin(now / 500.0 + i);
                int bx = dx + d / 2 + (int) (Math.cos(a) * r) - 5, by = dy + d / 2 + (int) (Math.sin(a * 1.3) * r) - 5;
                int c = i % 4 == 0 ? 0xFFC8243A : i % 4 == 1 ? 0xFFE9B949 : i % 4 == 2 ? 0xFF2E8B45 : 0xFF4C8DF6;
                UiKit.circle(g, bx, by, 10, c);
                g.fill(bx + 2, by + 2, bx + 4, by + 4, 0x88FFFFFF);
            }
            UiKit.circle(g, dx + 9, dy + 7, 11, 0x33FFFFFF);
            g.fill(dx + d / 2 - 6, dy + d, dx + d / 2 + 6, dy + d + 10, 0xFF8A6A1E);
            // 지난 추첨 공 (처음 보면 하나씩 굴러 나옴)
            int[] draw = st().getIntArray("draw").orElse(new int[0]);
            long since = drawAnim < 0 ? 99999 : now - drawAnim;
            for (int i = 0; i < draw.length; i++) {
                long appear = 600L * i;
                if (since < appear) continue;
                double p = Math.min(1, (since - appear) / 500.0);
                int fx = dx + d / 2 - 7, fy = dy + d + 4;
                int tx = x + 12 + i * 28, ty = y + 134;
                int bx = (int) (fx + (tx - fx) * p), by = (int) (fy + (ty - fy) * p - Math.sin(p * Math.PI) * 14);
                UiKit.circle(g, bx, by, 22, 0xFFFBF7EF);
                UiKit.circle(g, bx + 2, by + 2, 18, i % 2 == 0 ? 0xFFC8243A : 0xFFE9B949);
            }
            UiKit.round(g, x + 158, y + 42, 136, 94, 2, 0x66000000);
        } else {
            // 즉석 복권 카드
            int kx = x + 10, ky = y + 40;
            UiKit.round(g, kx, ky, 142, 112, 3, 0xFFC8243A);
            UiKit.outline(g, kx + 2, ky + 2, 138, 108, 0xFFFFE9A8);
            int[] cells = st().getIntArray("card").orElse(new int[0]);
            boolean scratching = Minecraft.getInstance().mouseHandler.isLeftPressed();
            for (int c = 0; c < 6; c++) {
                int cx = kx + 8 + (c % 3) * (CW + 4), cy = ky + 30 + (c / 3) * (CH + 4);
                UiKit.round(g, cx, cy, CW, CH, 2, 0xFFFBF7EF);
                if (cells.length < 6) continue;
                for (int k = 0; k < 24; k++) {
                    int fx = cx + (k % 6) * (CW / 6), fy = cy + (k / 6) * (CH / 4) + 1;
                    int fw = CW / 6, fh = CH / 4;
                    if (!foil[c][k]) continue;
                    if (scratching && mouseX >= fx - 3 && mouseX < fx + fw + 3 && mouseY >= fy - 3 && mouseY < fy + fh + 3) {
                        foil[c][k] = false;
                        if (now - lastScratchSound > 60) {
                            lastScratchSound = now;
                            ClientFx.sound(SoundEvents.BRUSH_GENERIC, 1.6F);
                        }
                        continue;
                    }
                    int shade = (k + c) % 3 == 0 ? 0xFFE3E7EB : (k % 2 == 0 ? 0xFFB9C0C7 : 0xFFCDD3D9);
                    g.fill(fx, fy, fx + fw, fy + fh, shade);
                }
            }
            if (cells.length < 6) UiKit.round(g, kx + 8, ky + 30, CW * 3 + 8, CH * 2 + 4, 2, 0xFFE3E7EB);
            UiKit.round(g, x + 158, y + 42, 136, 102, 2, 0x66000000);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        CompoundTag t = st();
        if (tab == 0) {
            UiKit.text(g, "당첨금 풀 " + fmt(t.getLongOr("pool", 0L)) + "칩 · 이번 주 " + t.getIntOr("sold", 0) + "장", 10, 39, 0xFFFFE9A8);
            int[] draw = t.getIntArray("draw").orElse(new int[0]);
            long since = drawAnim < 0 ? 99999 : Util.getMillis() - drawAnim;
            for (int i = 0; i < draw.length; i++) {
                if (since < 600L * i + 500) continue;
                String s = String.valueOf(draw[i]);
                UiKit.center(g, s, 12 + i * 28 + 11, 134 + 7, 0xFFFFFFFF);
            }
            UiKit.text(g, draw.length == 0 ? "아직 추첨 기록이 없어요" : t.getIntOr("draw_id", 0) + "회 추첨", 10, 123, 0xFFC9C0B3);
            String txt = t.getStringOr("draw_text", "");
            if (!txt.isEmpty()) {
                var lines = font.split(Component.literal(txt), 146);
                for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), 10, 158 + i * 9, 0xFF9A8F84, false);
            }
            UiKit.text(g, "고른 숫자 " + picked.size() + "/5", 160, 32, 0xFFE6DDD0);
            int n = t.getListOrEmpty("mine").size();
            UiKit.right(g, "내 표 " + n + "/" + Lotto.PER_WEEK, 290, 32, 0xFFE6DDD0);
            int row = 0;
            for (Tag tg : t.getListOrEmpty("mine")) {
                if (!(tg instanceof CompoundTag c) || row >= 1) break;
                int[] v = c.getIntArray("n").orElse(new int[0]);
                StringBuilder sb = new StringBuilder("최근 표 ");
                for (int k : v) sb.append(k).append(' ');
                UiKit.text(g, sb.toString().trim(), 10, 199, 0xFF8CF0B0);
                row++;
            }
        } else {
            int kx = 10, ky = 40;
            UiKit.center(g, "LUCKY SCRATCH", kx + 71, ky + 8, 0xFFFFE9A8);
            UiKit.center(g, "같은 금액 3개 = 당첨", kx + 71, ky + 18, 0xFFFFFFFF);
            int[] cells = t.getIntArray("card").orElse(new int[0]);
            if (cells.length == 6) {
                for (int c = 0; c < 6; c++) {
                    int cx = kx + 8 + (c % 3) * (CW + 4), cy = ky + 30 + (c / 3) * (CH + 4);
                    int left = 0;
                    for (boolean b : foil[c]) if (b) left++;
                    if (left < 14) UiKit.center(g, fmt(cells[c]), cx + CW / 2, cy + CH / 2 - 4, left == 0 ? 0xFF1B1B1F : 0x881B1B1F);
                }
            } else {
                UiKit.center(g, "오른쪽에서 한 장 사세요", kx + 71, ky + 60, 0xFF5B6475);
            }
            UiKit.text(g, "한 장 50칩", 164, 48, 0xFFFFE9A8);
            String[] lines = {"5,000 · 1,000 · 500", "200 · 100 · 50 · 20", "당첨 확률 36.5%", "마우스를 누른 채", "은박 위를 문지르세요"};
            for (int i = 0; i < lines.length; i++) UiKit.text(g, lines[i], 164, 62 + i * 12, 0xFFC9C0B3);
            if (revealed && cells.length == 6) {
                long prize = t.getLongOr("card_prize", 0L);
                String r = prize > 0 ? fmt(prize) + "칩 당첨!" : "꽝! 다음 기회에";
                UiKit.big(g, r, 81 - UiKit.bigWidth(r, 2) / 2, 156, 2, prize > 0 ? 0xFFFFE9A8 : 0xFFC9C0B3);
            }
            UiKit.text(g, "가진 칩 " + fmt(t.getLongOr("chips", 0L)), 160, 198, 0xFFC9C0B3);
        }
        message(g, 10, 211, 280);
    }
}
