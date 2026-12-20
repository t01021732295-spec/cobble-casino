package com.snolred.cobblecasino.game;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * 0.8.0 새 테이블 게임 3가지. 룰렛 · 주사위처럼 여럿이 한 테이블에 같이 건다 (game.TableRound).
 * <ul>
 * <li>바카라 (EZ 바카라): 플레이어 · 뱅커 2배, 타이 9배, 드래곤 7 41배, 판다 8 26배.
 * 뱅커가 카드 3장 합 7로 이기면 뱅커 베팅은 원금만 (커미션 없는 바카라). 타이가 나오면 플레이어 · 뱅커 베팅은 그대로 돌려준다.</li>
 * <li>드래곤 타이거: 카드 한 장씩, 높은 쪽 2배. 같으면 타이 9배, 드래곤 · 타이거 베팅은 하우스 몫.</li>
 * <li>빅 휠 (머니 휠): 54칸 바퀴. 1칸 24 · 2칸 15 · 5칸 7 · 10칸 4 · 20칸 2 · 조커 1 · 로고 1.</li>
 * </ul>
 * 카드는 무한 덱(매번 52장 중 하나)으로 뽑는다. 카드 번호 0~51 은 game.Cards 와 같다.
 */
public final class TableGames {
    private TableGames() {}

    public static final int BACCARAT = 0, DRAGON_TIGER = 1, BIG_WHEEL = 2;
    public static final String[] TITLE = {"바카라", "드래곤 타이거", "빅 휠"};

    public static TableRound.Rules rules(int kind) {
        return switch (kind) {
            case BACCARAT -> BACC;
            case DRAGON_TIGER -> DT;
            default -> WHEEL_R;
        };
    }

    /** 숫자 1~13 (A=1, J=11, Q=12, K=13). 카드 번호는 game.Cards 와 같다 */
    public static int rank(int card) {
        int i = card % 13;
        return i == 12 ? 1 : i + 2;
    }

    public static String cardName(int card) {
        return Cards.name(card);
    }

    // ───────── 바카라 ─────────
    public static final String[] BACC_KEYS = {"player", "banker", "tie", "dragon7", "panda8"};
    public static final String[] BACC_NAMES = {"플레이어", "뱅커", "타이", "드래곤 7", "판다 8"};

    private static int bv(int card) {
        int r = rank(card);
        return r >= 10 ? 0 : r;
    }

    /**
     * 결과 [승자(0 플레이어 · 1 뱅커 · 2 타이), p1, p2, p3, b1, b2, b3, 플레이어 합, 뱅커 합, 드래곤7(1/0), 판다8(1/0)]. 안 뽑은 셋째 카드는 -1.
     */
    public static int[] baccarat(RandomSource rnd) {
        int p1 = rnd.nextInt(52), b1 = rnd.nextInt(52), p2 = rnd.nextInt(52), b2 = rnd.nextInt(52);
        int p3 = -1, b3 = -1;
        int p = (bv(p1) + bv(p2)) % 10, b = (bv(b1) + bv(b2)) % 10;
        if (p < 8 && b < 8) {
            if (p <= 5) {
                p3 = rnd.nextInt(52);
                p = (p + bv(p3)) % 10;
            }
            boolean draw;
            if (p3 < 0) draw = b <= 5;
            else {
                int v = bv(p3);
                draw = switch (b) {
                    case 0, 1, 2 -> true;
                    case 3 -> v != 8;
                    case 4 -> v >= 2 && v <= 7;
                    case 5 -> v >= 4 && v <= 7;
                    case 6 -> v == 6 || v == 7;
                    default -> false;
                };
            }
            if (draw) {
                b3 = rnd.nextInt(52);
                b = (b + bv(b3)) % 10;
            }
        }
        int win = p > b ? 0 : b > p ? 1 : 2;
        int dragon = win == 1 && b3 >= 0 && b == 7 ? 1 : 0;
        int panda = win == 0 && p3 >= 0 && p == 8 ? 1 : 0;
        return new int[]{win, p1, p2, p3, b1, b2, b3, p, b, dragon, panda};
    }

    public static int baccMult(String key, int[] r) {
        int win = r[0];
        return switch (key) {
            case "player" -> win == 0 ? 2 : win == 2 ? 1 : 0;
            case "banker" -> win == 1 ? (r[9] == 1 ? 1 : 2) : win == 2 ? 1 : 0;
            case "tie" -> win == 2 ? 9 : 0;
            case "dragon7" -> r[9] == 1 ? 41 : 0;
            case "panda8" -> r[10] == 1 ? 26 : 0;
            default -> 0;
        };
    }

    public static String baccDescribe(int[] r) {
        String head = r[0] == 0 ? "플레이어 승" : r[0] == 1 ? "뱅커 승" : "타이";
        String s = head + " (" + r[7] + " : " + r[8] + ")";
        if (r[9] == 1) s += " 드래곤 7";
        if (r[10] == 1) s += " 판다 8";
        return s;
    }

    private static final TableRound.Rules BACC = new TableRound.Rules() {
        public String game() {
            return "바카라";
        }

        public boolean validKey(String key) {
            for (String k : BACC_KEYS) if (k.equals(key)) return true;
            return false;
        }

        public long[] units() {
            return new long[]{50, 100, 500, 1000};
        }

        public int[] roll(RandomSource rnd) {
            return baccarat(rnd);
        }

        public int mult(String key, int[] r) {
            return baccMult(key, r);
        }

        public String label(String key) {
            for (int i = 0; i < BACC_KEYS.length; i++) if (BACC_KEYS[i].equals(key)) return BACC_NAMES[i];
            return key;
        }

        public String describe(int[] r) {
            return baccDescribe(r);
        }

        public int[][] outcomes() {
            List<int[]> o = new ArrayList<>();
            int[] z = new int[11];
            for (int w = 0; w < 3; w++) {
                for (int dr = 0; dr < 2; dr++) {
                    for (int pa = 0; pa < 2; pa++) {
                        int[] r = z.clone();
                        r[0] = w;
                        r[9] = w == 1 ? dr : 0;
                        r[10] = w == 0 ? pa : 0;
                        o.add(r);
                    }
                }
            }
            return o.toArray(new int[0][]);
        }
    };

    // ───────── 드래곤 타이거 ─────────
    public static final String[] DT_KEYS = {"dragon", "tiger", "tie"};
    public static final String[] DT_NAMES = {"드래곤", "타이거", "타이"};

    public static int dtMult(String key, int[] r) {
        int d = rank(r[0]), t = rank(r[1]);
        return switch (key) {
            case "dragon" -> d > t ? 2 : 0;
            case "tiger" -> t > d ? 2 : 0;
            case "tie" -> d == t ? 9 : 0;
            default -> 0;
        };
    }

    private static final TableRound.Rules DT = new TableRound.Rules() {
        public String game() {
            return "드래곤 타이거";
        }

        public boolean validKey(String key) {
            for (String k : DT_KEYS) if (k.equals(key)) return true;
            return false;
        }

        public long[] units() {
            return new long[]{10, 50, 100, 500};
        }

        public int[] roll(RandomSource rnd) {
            return new int[]{rnd.nextInt(52), rnd.nextInt(52)};
        }

        public int mult(String key, int[] r) {
            return dtMult(key, r);
        }

        public String label(String key) {
            for (int i = 0; i < DT_KEYS.length; i++) if (DT_KEYS[i].equals(key)) return DT_NAMES[i];
            return key;
        }

        public String describe(int[] r) {
            int d = rank(r[0]), t = rank(r[1]);
            return "드래곤 " + cardName(r[0]) + " vs 타이거 " + cardName(r[1]) + (d > t ? " · 드래곤 승" : t > d ? " · 타이거 승" : " · 타이");
        }

        public int[][] outcomes() {
            return new int[][]{{12, 0}, {0, 12}, {0, 13}};
        }
    };

    // ───────── 빅 휠 ─────────
    /** 바퀴 54칸 (시계 방향). 1 · 2 · 5 · 10 · 20 = 그 숫자, 0 = 조커, -1 = 로고 */
    public static final int[] WHEEL = makeWheel();
    public static final String[] WHEEL_KEYS = {"1", "2", "5", "10", "20", "joker", "logo"};
    public static final String[] WHEEL_NAMES = {"1", "2", "5", "10", "20", "조커", "로고"};

    private static int[] makeWheel() {
        // 1 이 24칸, 2 가 15칸, 5 가 7칸, 10 이 4칸, 20 이 2칸, 조커 · 로고 1칸씩 (고르게 섞음)
        String pattern = "1,2,1,5,2,1,10,1,2,1,5,1,2,20,1,2,1,1,5,10,2,1,2,1,1,2,-1,0,5,1,1,2,1,2,10,5,1,1,2,1,2,20,1,5,1,2,1,10,1,2,5,1,2,1";
        String[] p = pattern.split(",");
        int[] w = new int[p.length];
        for (int i = 0; i < p.length; i++) w[i] = Integer.parseInt(p[i]);
        return w;
    }

    public static String segName(int v) {
        return v == 0 ? "조커" : v < 0 ? "로고" : String.valueOf(v);
    }

    public static String wheelDescribe(int idx) {
        return "바퀴가 " + segName(WHEEL[Math.floorMod(idx, WHEEL.length)]) + "에 멈췄어요";
    }

    public static int wheelMult(String key, int[] r) {
        int v = WHEEL[Math.floorMod(r[0], WHEEL.length)];
        return switch (key) {
            case "joker" -> v == 0 ? 41 : 0;
            case "logo" -> v < 0 ? 41 : 0;
            default -> {
                try {
                    int k = Integer.parseInt(key);
                    yield k == v ? k + 1 : 0;
                } catch (NumberFormatException e) {
                    yield 0;
                }
            }
        };
    }

    private static final TableRound.Rules WHEEL_R = new TableRound.Rules() {
        public String game() {
            return "빅 휠";
        }

        public boolean validKey(String key) {
            for (String k : WHEEL_KEYS) if (k.equals(key)) return true;
            return false;
        }

        public long[] units() {
            return new long[]{10, 50, 100, 500};
        }

        public int[] roll(RandomSource rnd) {
            return new int[]{rnd.nextInt(TableGames.WHEEL.length)};
        }

        public int mult(String key, int[] r) {
            return wheelMult(key, r);
        }

        public String label(String key) {
            for (int i = 0; i < WHEEL_KEYS.length; i++) if (WHEEL_KEYS[i].equals(key)) return WHEEL_NAMES[i];
            return key;
        }

        public String describe(int[] r) {
            return wheelDescribe(r[0]);
        }

        public int[][] outcomes() {
            int[][] o = new int[TableGames.WHEEL.length][];
            for (int i = 0; i < o.length; i++) o[i] = new int[]{i};
            return o;
        }
    };
}
