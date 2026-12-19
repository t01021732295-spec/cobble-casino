package com.snolred.cobblecasino.game;

import java.util.ArrayList;
import java.util.List;

/**
 * 블랙잭 규칙 (6덱, 딜러는 소프트 17에서 멈춤, 블랙잭 3:2, 처음 두 장에 더블, 같은 끗 한 번 스플릿, 스플릿한 A는 한 장씩).
 * 기본 전략 기준 환수율 약 99.5%.
 */
public final class Blackjack {
    private Blackjack() {}

    public static int value(int card) {
        int r = Cards.rank(card);
        if (r == 12) return 11;
        if (r >= 8) return 10;
        return r + 2;
    }

    /** 손패 합 (A는 버스트하지 않게 1로) */
    public static int total(List<Integer> hand) {
        int t = 0, aces = 0;
        for (int c : hand) {
            t += value(c);
            if (Cards.rank(c) == 12) aces++;
        }
        while (t > 21 && aces > 0) {
            t -= 10;
            aces--;
        }
        return t;
    }

    /** A를 11로 세고 있는 패인가 */
    public static boolean soft(List<Integer> hand) {
        int t = 0, aces = 0;
        for (int c : hand) {
            t += value(c);
            if (Cards.rank(c) == 12) aces++;
        }
        while (t > 21 && aces > 0) {
            t -= 10;
            aces--;
        }
        return aces > 0;
    }

    public static boolean natural(List<Integer> hand) {
        return hand.size() == 2 && total(hand) == 21;
    }

    public static boolean canSplit(List<Integer> hand) {
        return hand.size() == 2 && value(hand.get(0)) == value(hand.get(1)) && Cards.rank(hand.get(0)) == Cards.rank(hand.get(1));
    }

    /** 딜러 차례: 17 이상(소프트 17 포함)이면 멈춤 */
    public static void dealerPlay(List<Integer> dealer, Cards.Shoe shoe) {
        while (total(dealer) < 17) dealer.add(shoe.draw());
    }

    /** 한 손의 정산 배수 (원금 포함): 이김 2, 비김 1, 짐 0. 블랙잭은 따로 2.5 */
    public static double settle(List<Integer> hand, List<Integer> dealer, boolean fromSplit) {
        int p = total(hand), d = total(dealer);
        boolean pNat = !fromSplit && natural(hand), dNat = natural(dealer);
        if (pNat && dNat) return 1;
        if (pNat) return 2.5;
        if (dNat) return 0;
        if (p > 21) return 0;
        if (d > 21) return 2;
        return p > d ? 2 : p == d ? 1 : 0;
    }

    /** 한 손 */
    public static final class Hand {
        public final List<Integer> cards = new ArrayList<>();
        public long bet;
        public boolean doubled, done, fromSplit;

        public Hand(long bet) {
            this.bet = bet;
        }
    }

    /** 확률 점검: 간단한 기본 전략으로 n판 시뮬레이션해 환수율을 돌려준다 */
    public static double simulate(int rounds, net.minecraft.util.RandomSource rnd) {
        Cards.Shoe shoe = new Cards.Shoe();
        double bet = 0, back = 0;
        for (int i = 0; i < rounds; i++) {
            List<Integer> p = new ArrayList<>(), d = new ArrayList<>();
            p.add(shoe.draw());
            d.add(shoe.draw());
            p.add(shoe.draw());
            d.add(shoe.draw());
            bet += 1;
            if (natural(p) || natural(d)) {
                back += settle(p, d, false);
                continue;
            }
            int up = value(d.get(0));
            double stake = 1;
            boolean doubled = false;
            int t = total(p);
            if (!soft(p) && (t == 11 || (t == 10 && up <= 9) || (t == 9 && up >= 3 && up <= 6))) {
                p.add(shoe.draw());
                stake = 2;
                doubled = true;
            }
            while (!doubled) {
                t = total(p);
                boolean s = soft(p);
                boolean hit = s ? t <= 17 || (t == 18 && up >= 9) : t <= 11 || (t <= 16 && up >= 7) || (t == 12 && up <= 3);
                if (!hit || t >= 21) break;
                p.add(shoe.draw());
            }
            bet += stake - 1;
            if (total(p) <= 21) dealerPlay(d, shoe);
            back += settle(p, d, false) * stake;
        }
        return back / bet;
    }
}
