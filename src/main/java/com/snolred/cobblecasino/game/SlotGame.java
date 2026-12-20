package com.snolred.cobblecasino.game;

import net.minecraft.util.RandomSource;

/**
 * 슬롯머신 규칙 (릴 3개, 한 줄).
 * 릴마다 심볼 34칸: 다이아 1 · 에메랄드 2 · 금 3 · 철 7 · 레드스톤 16 · 크리퍼 5.
 * 같은 심볼 3개: 다이아 ×200(+잭팟) · 에메랄드 ×60 · 금 ×25 · 철 ×12 · 레드스톤 ×6 · 크리퍼 꽝.
 * 다이아 아무 데나 2개 ×2, 앞 두 칸 같음(크리퍼 제외) 원금.
 * 기본 환수율 93.1% + 잭팟 적립 1% ≈ 94%, 당첨(원금 포함) 확률 약 28%.
 */
public final class SlotGame {
    private SlotGame() {}

    public static final int DIA = 0, EME = 1, GOLD = 2, IRON = 3, RED = 4, CREEPER = 5;
    public static final String[] NAME = {"다이아몬드", "에메랄드", "금 주괴", "철 주괴", "레드스톤", "크리퍼"};
    public static final int[] WEIGHT = {1, 2, 3, 7, 16, 5};
    public static final int[] TRIPLE = {200, 60, 25, 12, 6, 0};
    public static final long[] BETS = {10, 50, 100, 500};
    /** VVIP 룸 하이리밋 슬롯 판돈 */
    public static final long[] VVIP_BETS = {1_000, 5_000, 10_000, 50_000};

    public static long[] bets(boolean vvip) {
        return vvip ? VVIP_BETS : BETS;
    }
    /** 잭팟 전액은 최대 판돈(500)일 때. 작게 걸면 그 비율만큼 */
    public static final long JACKPOT_FULL_BET = 500;

    public static int roll(RandomSource r) {
        int total = 0;
        for (int w : WEIGHT) total += w;
        int x = r.nextInt(total);
        for (int i = 0; i < WEIGHT.length; i++) {
            x -= WEIGHT[i];
            if (x < 0) return i;
        }
        return RED;
    }

    /** mult = 판돈의 몇 배를 돌려주는지 (원금 포함) */
    public record Result(int[] reels, int mult, String label, boolean jackpot, boolean creeper) {}

    public static Result evaluate(int[] r) {
        int dia = 0;
        for (int s : r) if (s == DIA) dia++;
        if (r[0] == r[1] && r[1] == r[2]) {
            int s = r[0];
            if (s == CREEPER) return new Result(r, 0, "크리퍼 3개! 콰광, 꽝", false, true);
            return new Result(r, TRIPLE[s], NAME[s] + " 3개! ×" + TRIPLE[s], s == DIA, false);
        }
        if (dia == 2) return new Result(r, 2, "다이아 2개, ×2", false, false);
        if (r[0] == r[1] && r[0] != CREEPER) return new Result(r, 1, "앞 두 칸 같음, 원금", false, false);
        return new Result(r, 0, "아쉬워요", false, false);
    }

    public static boolean validBet(long bet) {
        for (long b : BETS) if (b == bet) return true;
        return false;
    }
}
