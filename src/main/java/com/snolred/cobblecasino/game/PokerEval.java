package com.snolred.cobblecasino.game;

import java.util.List;

/** 텍사스 홀덤 족보 계산. 점수가 클수록 센 패 (같으면 비김) */
public final class PokerEval {
    private PokerEval() {}

    public static final String[] CATEGORY = {"하이카드", "원페어", "투페어", "트리플", "스트레이트", "플러시", "풀하우스", "포카드", "스트레이트 플러시"};

    /** 다섯 장 점수 */
    public static int score5(int[] c) {
        int[] cnt = new int[13];
        int suitMask0 = Cards.suit(c[0]);
        boolean flush = true;
        int bits = 0;
        for (int x : c) {
            cnt[Cards.rank(x)]++;
            bits |= 1 << Cards.rank(x);
            if (Cards.suit(x) != suitMask0) flush = false;
        }
        int straightHigh = -1;
        if (Integer.bitCount(bits) == 5) {
            for (int hi = 12; hi >= 4; hi--) {
                int m = 0x1F << (hi - 4);
                if ((bits & m) == m) {
                    straightHigh = hi;
                    break;
                }
            }
            if (straightHigh < 0 && bits == (0x100F)) straightHigh = 3; // A-2-3-4-5
        }
        // (개수, 끗) 순으로 정렬한 끗 목록
        int[] order = new int[5];
        int n = 0;
        for (int k = 4; k >= 1; k--) for (int r = 12; r >= 0; r--) if (cnt[r] == k) for (int j = 0; j < k; j++) order[n++] = r;
        int cat;
        int maxCnt = 0, pairs = 0;
        for (int r = 0; r < 13; r++) {
            maxCnt = Math.max(maxCnt, cnt[r]);
            if (cnt[r] == 2) pairs++;
        }
        if (straightHigh >= 0 && flush) cat = 8;
        else if (maxCnt == 4) cat = 7;
        else if (maxCnt == 3 && pairs == 1) cat = 6;
        else if (flush) cat = 5;
        else if (straightHigh >= 0) cat = 4;
        else if (maxCnt == 3) cat = 3;
        else if (pairs == 2) cat = 2;
        else if (pairs == 1) cat = 1;
        else cat = 0;
        int s = cat;
        if (cat == 8 || cat == 4) {
            for (int i = 0; i < 5; i++) s = s * 16 + (i == 0 ? straightHigh : 0);
            return s;
        }
        for (int i = 0; i < 5; i++) s = s * 16 + order[i];
        return s;
    }

    /** 일곱(또는 그 이하) 장 중 가장 좋은 다섯 장 */
    public static int best(List<Integer> cards) {
        int k = cards.size();
        if (k < 5) return -1;
        int best = -1;
        int[] five = new int[5];
        for (int a = 0; a < k; a++)
            for (int b = a + 1; b < k; b++)
                for (int c = b + 1; c < k; c++)
                    for (int d = c + 1; d < k; d++)
                        for (int e = d + 1; e < k; e++) {
                            five[0] = cards.get(a);
                            five[1] = cards.get(b);
                            five[2] = cards.get(c);
                            five[3] = cards.get(d);
                            five[4] = cards.get(e);
                            best = Math.max(best, score5(five));
                        }
        return best;
    }

    public static String category(int score) {
        if (score < 0) return "";
        int cat = score;
        for (int i = 0; i < 5; i++) cat /= 16;
        return CATEGORY[Math.max(0, Math.min(8, cat))];
    }
}
