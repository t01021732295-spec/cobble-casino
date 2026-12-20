package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.registry.ModItems;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/**
 * 딜러 로제 초상 (게임 화면 오른쪽). 표정 6가지: 기본 · 반가움 · 진행 중(자신만만) · 하우스가 이김(비웃음) · 손님이 이김(실망) · 손님이 크게 이김(깜짝).
 * 그림은 숨긴 아이템(rose_*)의 텍스처라서, 감정 컷 PNG 만 바꾸면 그림이 바뀐다.
 * 연출 (화면 안에서만, 가벼움): 표정이 바뀔 때 부드럽게 넘어가기, 숨 쉬듯 살짝 움직이기, 손님이 이기면 금빛 반짝임과 카드 무늬가 흩날리고,
 * 손님이 지면 초상 둘레가 잠깐 어두워진다. 입자는 최대 40개.
 */
public final class Rose {
    public enum Mood { IDLE, HAPPY, DEAL, SMUG, SULK, SHOCK }

    private static final String[][] LINES = {
            {"자, 걸어 보세요. 운은 대담한 사람을 좋아하거든요", "오늘은 누가 저를 이겨 볼까요?", "카드는 거짓말을 안 해요. 저는 가끔 하지만요"},
            {"어서 와요. 오늘 운이 좋아 보이는데요?", "또 오셨네요. 반가워요", "본전이네요. 한 판 더 할까요?"},
            {"카드 나갑니다", "숨 참으세요", "자, 갑니다"},
            {"후후, 이번 판은 제 거네요", "아쉽네요. 한 판 더?", "하우스는 늘 조금 이기거든요"},
            {"흥, 운이 좋으시네요", "다음 판은 안 봐줘요", "이번엔 제가 졌네요"},
            {"잠깐, 이게 맞아요?!", "말도 안 돼… 대박이네요", "어머, 제 테이블이 털렸어요!"}};

    public static ItemStack portrait(Mood m) {
        return new ItemStack(switch (m) {
            case HAPPY -> ModItems.ROSE_HAPPY.get();
            case DEAL -> ModItems.ROSE_DEAL.get();
            case SMUG -> ModItems.ROSE_SMUG.get();
            case SULK -> ModItems.ROSE_SULK.get();
            case SHOCK -> ModItems.ROSE_SHOCK.get();
            default -> ModItems.ROSE_IDLE.get();
        });
    }

    public static String line(Mood m, int seed) {
        String[] l = LINES[m.ordinal()];
        return l[Math.floorMod(seed, l.length)];
    }

    // ───────── 화면 하나에 하나씩 두는 연출 상태 ─────────
    private record Bit(float x, float y, float vx, float vy, long born, long life, int kind, int color) {}

    private Mood shown = null, before = null;
    private long changedAt;
    private final List<Bit> bits = new ArrayList<>();

    /** 초상 판 (size × size) + 이름표 + 연출 */
    public void draw(GuiGraphicsExtractor g, int x, int y, int size, Mood m) {
        long now = Util.getMillis();
        if (m != shown) {
            before = shown;
            shown = m;
            changedAt = now;
            if (before != null) burst(x, y, size, m);
        }
        float t = Math.min(1F, (now - changedAt) / 260F);
        UiKit.round(g, x - 2, y - 2, size + 4, size + 4, 3, 0xFF0B0A0D);
        UiKit.roundGradient(g, x - 1, y - 1, size + 2, size + 2, 3, 0xFF4A1020, 0xFF1C0A12);
        // 숨 쉬기: 아주 조금 오르내리고 커졌다 작아진다
        float br = (float) Math.sin(now / 900.0);
        float sc = size / 16F * (1F + 0.012F * br);
        float dy = br * 0.8F + (m == Mood.SHOCK && t < 1F ? -2F * (1F - t) : 0F);
        g.enableScissor(x, y, x + size, y + size);
        if (before != null && t < 1F) {
            drawItem(g, portrait(before), x, y + dy, sc, size);
            drawItem(g, portrait(m), x, y + dy, sc, size);
            // 새 표정이 서서히 드러나게: 위를 판 색으로 덮었다가 걷어 낸다
            int a = (int) ((1F - t) * 200);
            g.fill(x, y, x + size, y + size, (a << 24) | 0x2A0E18);
        } else {
            drawItem(g, portrait(m), x, y + dy, sc, size);
        }
        // 손님이 지면 둘레가 잠깐 어두워진다
        if (m == Mood.SMUG && now - changedAt < 1600) {
            float k = 1F - (now - changedAt) / 1600F;
            int a = (int) (k * 140);
            for (int i = 0; i < 6; i++) {
                int c = ((a * (6 - i) / 6) << 24);
                UiKit.outline(g, x + i, y + i, size - i * 2, size - i * 2, c);
            }
        }
        g.disableScissor();
        UiKit.outline(g, x - 1, y - 1, size + 2, size + 2, m == Mood.SHOCK || m == Mood.SULK ? pulseGold(now) : 0xFF8A6A1E);
        drawBits(g, now);
        UiKit.round(g, x + 4, y + size - 9, size - 8, 11, 2, 0xE01B0A10);
        UiKit.center(g, "딜러 로제", x + size / 2, y + size - 7, 0xFFFFE9A8);
    }

    private static int pulseGold(long now) {
        float k = 0.5F + 0.5F * (float) Math.sin(now / 120.0);
        return UiKit.mix(0xFF8A6A1E, 0xFFFFE9A8, k);
    }

    private static void drawItem(GuiGraphicsExtractor g, ItemStack s, int x, float y, float scale, int size) {
        float off = (size - 16 * scale) / 2F;
        g.pose().pushMatrix();
        g.pose().translate(x + off, y + off);
        g.pose().scale(scale, scale);
        g.item(s, 0, 0);
        g.pose().popMatrix();
    }

    /** 표정에 맞춰 입자를 뿌린다: 손님이 이기면 금빛 반짝임 + 카드 무늬, 크게 이기면 더 많이 */
    private void burst(int x, int y, int size, Mood m) {
        int n = switch (m) {
            case SHOCK -> 30;
            case SULK -> 16;
            case HAPPY -> 8;
            default -> 0;
        };
        long now = Util.getMillis();
        for (int i = 0; i < n && bits.size() < 40; i++) {
            float bx = x + (float) Math.random() * size, by = y + (float) Math.random() * size * 0.6F;
            float vx = ((float) Math.random() - 0.5F) * 0.05F, vy = -0.02F - (float) Math.random() * 0.04F;
            int kind = Math.random() < 0.6 ? 0 : 1 + (int) (Math.random() * 4);
            int color = kind == 0 ? (Math.random() < 0.5 ? 0xFFFFE9A8 : 0xFFFFCF4A) : (kind == 2 || kind == 3 ? 0xFFFF6B7E : 0xFFF4EFE6);
            bits.add(new Bit(bx, by, vx, vy, now + (long) (Math.random() * 300), 900 + (long) (Math.random() * 700), kind, color));
        }
    }

    private static final String[] SUITS = {"", "♠", "♥", "♦", "♣"};

    private void drawBits(GuiGraphicsExtractor g, long now) {
        for (Iterator<Bit> it = bits.iterator(); it.hasNext(); ) {
            Bit b = it.next();
            long age = now - b.born();
            if (age < 0) continue;
            if (age > b.life()) {
                it.remove();
                continue;
            }
            float k = age / (float) b.life();
            int px = (int) (b.x() + b.vx() * age), py = (int) (b.y() + b.vy() * age + 0.00003F * age * age);
            int a = (int) ((1F - k) * 255);
            int c = (a << 24) | (b.color() & 0xFFFFFF);
            if (b.kind() == 0) {
                // 반짝임: 십자 모양
                g.fill(px - 1, py, px + 2, py + 1, c);
                g.fill(px, py - 1, px + 1, py + 2, c);
            } else {
                UiKit.text(g, SUITS[b.kind()], px, py, c);
            }
        }
    }
}
