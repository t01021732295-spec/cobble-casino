package com.snolred.cobblecasino.game;

import net.minecraft.util.RandomSource;

/**
 * 즉석 복권 (LUCKY SCRATCH): 한 장 50칩, 칸 6개를 긁어 같은 금액 3개가 나오면 그 금액을 받는다.
 * 당첨 확률 36.5%, 환수율 70%. 결과는 살 때 서버가 정하고 바로 정산한다 (화면은 긁는 연출만).
 */
public final class Scratch {
    private Scratch() {}

    public static final long PRICE = 50;
    public static final int[] PRIZE = {5000, 1000, 500, 200, 100, 50, 20};
    /** 1만 분의 몇 */
    public static final int[] CHANCE = {10, 50, 140, 150, 600, 1200, 1500};
    /** 칸에 나올 수 있는 금액 (꽝 칸 채우기용 포함) */
    public static final int[] FACES = {5000, 1000, 500, 200, 100, 50, 20, 10};

    /** 결과: 칸 6개 · 받는 금액 */
    public record Card(int[] cells, long prize) {}

    public static Card make(RandomSource r) {
        int roll = r.nextInt(10000), win = -1, acc = 0;
        for (int i = 0; i < PRIZE.length; i++) {
            acc += CHANCE[i];
            if (roll < acc) {
                win = PRIZE[i];
                break;
            }
        }
        int[] cells = new int[6];
        while (true) {
            int k = 0;
            if (win > 0) {
                for (int i = 0; i < 3; i++) cells[k++] = win;
            }
            // 나머지 칸: 같은 금액이 3개가 되지 않게
            while (k < 6) {
                int f = FACES[r.nextInt(FACES.length)];
                int same = 0;
                for (int i = 0; i < k; i++) if (cells[i] == f) same++;
                if (same >= 2) continue;
                if (win > 0 && f == win) continue;
                cells[k++] = f;
            }
            // 섞기
            for (int i = 5; i > 0; i--) {
                int j = r.nextInt(i + 1);
                int t = cells[i];
                cells[i] = cells[j];
                cells[j] = t;
            }
            return new Card(cells, Math.max(0, win));
        }
    }

    /** 점검: 칸에서 다시 계산한 당첨금이 맞는지 + 환수율 */
    public static String check(int n, RandomSource r) {
        long back = 0;
        int bad = 0;
        for (int i = 0; i < n; i++) {
            Card c = make(r);
            long found = 0;
            for (int f : FACES) {
                int same = 0;
                for (int v : c.cells()) if (v == f) same++;
                if (same >= 3) found = f;
            }
            if (found != c.prize()) bad++;
            back += c.prize();
        }
        return String.format("RTP_SCRATCH %.2f%% · CARD_BAD %d", back * 100.0 / (n * PRICE), bad);
    }
}
