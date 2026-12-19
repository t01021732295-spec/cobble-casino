package com.snolred.cobblecasino.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;

/**
 * 트럼프 카드 (0~51). 끗 = c % 13 (0 = 2 … 8 = 10, 9 = J, 10 = Q, 11 = K, 12 = A), 무늬 = c / 13 (♠ ♥ ♦ ♣).
 * 슈: 블랙잭용 6덱 묶음. 테이블마다 하나, 4분의 3을 쓰면 새로 섞는다.
 */
public final class Cards {
    private Cards() {}

    public static final String[] RANK = {"2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A"};
    public static final String[] SUIT = {"♠", "♥", "♦", "♣"};

    public static int rank(int c) {
        return c % 13;
    }

    public static int suit(int c) {
        return c / 13;
    }

    public static boolean red(int c) {
        int s = suit(c);
        return s == 1 || s == 2;
    }

    public static String name(int c) {
        return RANK[rank(c)] + SUIT[suit(c)];
    }

    public static String names(List<Integer> cs) {
        StringBuilder sb = new StringBuilder();
        for (int c : cs) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(name(c));
        }
        return sb.toString();
    }

    /** 섞인 한 벌 (또는 여러 벌) */
    public static List<Integer> deck(int decks, RandomSource rnd) {
        List<Integer> d = new ArrayList<>(52 * decks);
        for (int k = 0; k < decks; k++) for (int c = 0; c < 52; c++) d.add(c);
        for (int i = d.size() - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = d.get(i);
            d.set(i, d.get(j));
            d.set(j, t);
        }
        return d;
    }

    /** 블랙잭 6덱 슈 */
    public static final class Shoe {
        private List<Integer> cards = new ArrayList<>();
        private int pos;

        public int draw() {
            if (pos >= cards.size() * 3 / 4 || cards.isEmpty()) {
                cards = deck(6, Wager.RNG);
                pos = 0;
            }
            return cards.get(pos++);
        }

        public int left() {
            return cards.size() - pos;
        }
    }

    private static final Map<String, Shoe> SHOES = new HashMap<>();

    public static Shoe shoe(String tableKey) {
        return SHOES.computeIfAbsent(tableKey, k -> new Shoe());
    }
}
