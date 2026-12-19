package com.snolred.cobblecasino.game;

/**
 * 대·소 주사위 (주사위 3개).
 * 대(합 11~17) · 소(4~10) · 홀 · 짝: 2배, 같은 눈 3개(트리플)가 나오면 하우스 승 → 환수율 97.2%.
 * 아무 트리플: 31배 (환수율 86%). 숫자 하나(1~6): 그 눈이 나온 주사위 수만큼 1:1 (1개 2배 · 2개 3배 · 3개 4배, 환수율 92%).
 */
public final class SicBo {
    private SicBo() {}

    public static final String[] KEYS = {"small", "big", "odd", "even", "triple", "d1", "d2", "d3", "d4", "d5", "d6"};
    public static final String[] NAMES = {"소", "대", "홀", "짝", "트리플", "1", "2", "3", "4", "5", "6"};

    public static boolean validKey(String k) {
        for (String s : KEYS) if (s.equals(k)) return true;
        return false;
    }

    public static boolean triple(int[] d) {
        return d[0] == d[1] && d[1] == d[2];
    }

    public static int sum(int[] d) {
        return d[0] + d[1] + d[2];
    }

    public static int mult(String key, int[] d) {
        int s = sum(d);
        boolean t = triple(d);
        return switch (key) {
            case "small" -> !t && s <= 10 ? 2 : 0;
            case "big" -> !t && s >= 11 ? 2 : 0;
            case "odd" -> !t && s % 2 == 1 ? 2 : 0;
            case "even" -> !t && s % 2 == 0 ? 2 : 0;
            case "triple" -> t ? 31 : 0;
            default -> {
                if (key.length() == 2 && key.charAt(0) == 'd') {
                    int n = key.charAt(1) - '0', k = 0;
                    for (int x : d) if (x == n) k++;
                    yield k == 0 ? 0 : 1 + k;
                }
                yield 0;
            }
        };
    }

    public static String label(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i >= 5 ? NAMES[i] + " 눈" : NAMES[i];
        return key;
    }

    public static String describe(int[] d) {
        int s = sum(d);
        return d[0] + "·" + d[1] + "·" + d[2] + " 합 " + s + (triple(d) ? " 트리플 (하우스 승)" : s >= 11 ? " 대" : " 소");
    }

    public static final long[] UNITS = {10, 50, 100, 500};

    public static final TableRound.Rules RULES = new TableRound.Rules() {
        private final int[][] all = make();

        private static int[][] make() {
            int[][] o = new int[216][];
            int i = 0;
            for (int a = 1; a <= 6; a++) for (int b = 1; b <= 6; b++) for (int c = 1; c <= 6; c++) o[i++] = new int[]{a, b, c};
            return o;
        }

        public String game() {
            return "대소 주사위";
        }

        public boolean validKey(String key) {
            return SicBo.validKey(key);
        }

        public long[] units() {
            return UNITS;
        }

        public int[] roll(net.minecraft.util.RandomSource rnd) {
            return new int[]{1 + rnd.nextInt(6), 1 + rnd.nextInt(6), 1 + rnd.nextInt(6)};
        }

        public int mult(String key, int[] r) {
            return SicBo.mult(key, r);
        }

        public String label(String key) {
            return SicBo.label(key);
        }

        public String describe(int[] r) {
            return SicBo.describe(r);
        }

        public int[][] outcomes() {
            return all;
        }
    };
}
