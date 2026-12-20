package com.snolred.cobblecasino.game;

/**
 * 룰렛 (0~36, 0이 하나뿐인 유러피언 휠, 환수율 97.3%).
 * 숫자 하나: 36배 (35:1). 빨강·검정·홀수·짝수·1~18·19~36: 2배 (1:1), 0이 나오면 모두 하우스.
 */
public final class RouletteGame {
    private RouletteGame() {}

    public static final int[] REDS = {1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36};
    /** 실제 휠 순서 (화면 연출용) */
    public static final int[] WHEEL = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9,
            22, 18, 29, 7, 28, 12, 35, 3, 26};
    public static final String[] OUTSIDE = {"low", "even", "red", "black", "odd", "high"};
    public static final String[] OUTSIDE_NAME = {"1~18", "짝수", "빨강", "검정", "홀수", "19~36"};
    public static final long[] UNITS = {10, 50, 100, 500};
    /** VVIP 룸 하이리밋 룰렛 칩 */
    public static final long[] VVIP_UNITS = {1_000, 5_000, 10_000, 50_000};

    public static boolean isRed(int n) {
        for (int r : REDS) if (r == n) return true;
        return false;
    }

    public static boolean validKey(String key) {
        if (key.startsWith("n")) {
            try {
                int n = Integer.parseInt(key.substring(1));
                return n >= 0 && n <= 36;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        for (String o : OUTSIDE) if (o.equals(key)) return true;
        return false;
    }

    /** 이 칸에 건 칩이 몇 배로 돌아오는지 (원금 포함, 0 = 잃음) */
    public static int mult(String key, int n) {
        if (key.equals("n" + n)) return 36;
        if (n == 0 || key.startsWith("n")) return 0;
        return switch (key) {
            case "red" -> isRed(n) ? 2 : 0;
            case "black" -> !isRed(n) ? 2 : 0;
            case "even" -> n % 2 == 0 ? 2 : 0;
            case "odd" -> n % 2 == 1 ? 2 : 0;
            case "low" -> n <= 18 ? 2 : 0;
            case "high" -> n >= 19 ? 2 : 0;
            default -> 0;
        };
    }

    public static String label(String key) {
        if (key.startsWith("n")) return key.substring(1) + "번";
        for (int i = 0; i < OUTSIDE.length; i++) if (OUTSIDE[i].equals(key)) return OUTSIDE_NAME[i];
        return key;
    }

    public static String describe(int n) {
        if (n == 0) return "초록 0";
        return n + " " + (isRed(n) ? "빨강" : "검정") + " · " + (n % 2 == 1 ? "홀수" : "짝수");
    }

    /** 여럿이 같이 거는 판 규칙 */
    public static final TableRound.Rules RULES = rules("룰렛", UNITS);
    /** VVIP 룸 하이리밋 룰렛 (같은 휠, 큰 칩) */
    public static final TableRound.Rules VVIP_RULES = rules("VVIP 룰렛", VVIP_UNITS);
    /** 0.11.0 카지노 가운데 큰 룰렛 (모두가 한 판을 같이 돌린다, 바닥 휠에 공이 돈다) */
    public static final TableRound.Rules GIANT_RULES = rules("큰 룰렛", UNITS);

    private static TableRound.Rules rules(String name, long[] units) {
        return new TableRound.Rules() {
        private final int[][] all = make();

        private static int[][] make() {
            int[][] o = new int[37][];
            for (int i = 0; i < 37; i++) o[i] = new int[]{i};
            return o;
        }

        public String game() {
            return name;
        }

        public boolean validKey(String key) {
            return RouletteGame.validKey(key);
        }

        public long[] units() {
            return units;
        }

        public int[] roll(net.minecraft.util.RandomSource rnd) {
            return new int[]{rnd.nextInt(37)};
        }

        public int mult(String key, int[] r) {
            return RouletteGame.mult(key, r[0]);
        }

        public String label(String key) {
            return RouletteGame.label(key);
        }

        public String describe(int[] r) {
            return RouletteGame.describe(r[0]);
        }

        public int[][] outcomes() {
            return all;
        }
    };
    }
}
