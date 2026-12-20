package com.snolred.cobblecasino.block;

import java.util.HashMap;
import java.util.Map;

/** tools/phase5_assets.py 가 만든 표: 블록 이름 → 부분 → 상자들 (북쪽을 보는 모델 좌표, 픽셀). 직접 고치지 말 것. */
final class ShapeData {
    private ShapeData() {}

    static final Map<String, double[][][]> BOXES = build();

    private static Map<String, double[][][]> build() {
        Map<String, double[][][]> m = new HashMap<>();
        m.put("arena_cage", new double[][][]{{{1D, 0D, 3D, 15D, 12D, 16D}, {0D, 12D, 1D, 16D, 14D, 16D}, {5D, 14D, 6D, 11D, 16D, 12D}}});
        m.put("atm", new double[][][]{{{1D, 0D, 3D, 15D, 16D, 16D}}, {{1D, 0D, 3D, 15D, 13D, 16D}, {1D, 13D, 1D, 15D, 15D, 16D}}});
        m.put("bank_counter", new double[][][]{{{0D, 0D, 2D, 16D, 11D, 16D}, {0D, 11D, 0D, 16D, 12D, 16D}, {14.5D, 12D, 8D, 16D, 16D, 9.5D}}, {{0D, 0D, 2D, 16D, 11D, 16D}, {0D, 11D, 0D, 16D, 12D, 16D}, {0D, 12D, 8D, 1.5D, 16D, 9.5D}}});
        m.put("black_market", new double[][][]{{{1D, 0D, 2D, 15D, 10D, 15D}, {0D, 10D, 0D, 1.5D, 15D, 1.5D}, {14.5D, 10D, 0D, 16D, 15D, 1.5D}, {0D, 10D, 14.5D, 1.5D, 15D, 16D}, {14.5D, 10D, 14.5D, 16D, 15D, 16D}, {0D, 15D, 0D, 16D, 16D, 16D}}});
        m.put("card_table", new double[][][]{{{0D, 10D, 0D, 16D, 14D, 16D}, {12.5D, 0D, 1.5D, 15D, 10D, 4D}, {12.5D, 0D, 12D, 15D, 10D, 14.5D}}, {{0D, 10D, 0D, 16D, 14D, 16D}, {1D, 0D, 1.5D, 3.5D, 10D, 4D}, {1D, 0D, 12D, 3.5D, 10D, 14.5D}}});
        m.put("chandelier", new double[][][]{{{2D, 4D, 2D, 14D, 16D, 14D}}});
        m.put("coin_duel", new double[][][]{{{3D, 0D, 3D, 13D, 2D, 13D}, {5D, 2D, 5D, 11D, 10D, 11D}, {2D, 10D, 2D, 14D, 12D, 14D}}});
        m.put("crash_launcher", new double[][][]{{{0D, 0D, 0D, 16D, 3D, 16D}, {3D, 3D, 3D, 13D, 10D, 13D}, {1D, 10D, 1D, 15D, 11D, 15D}}});
        m.put("dice_table", new double[][][]{{{0D, 10D, 0D, 16D, 14D, 16D}, {12.5D, 0D, 1.5D, 15D, 10D, 4D}, {12.5D, 0D, 12D, 15D, 10D, 14.5D}}, {{0D, 10D, 0D, 16D, 14D, 16D}, {1D, 0D, 1.5D, 3.5D, 10D, 4D}, {1D, 0D, 12D, 3.5D, 10D, 14.5D}}});
        m.put("exchange_counter", new double[][][]{{{0D, 0D, 2D, 16D, 11D, 16D}, {0D, 11D, 0D, 16D, 12D, 16D}, {0D, 12D, 8D, 1.5D, 16D, 9.5D}, {14.5D, 12D, 8D, 16D, 16D, 9.5D}}});
        m.put("gacha_machine", new double[][][]{{{3D, 0D, 3D, 13D, 7D, 13D}, {3.5D, 7D, 3.5D, 12.5D, 15D, 12.5D}, {6D, 15D, 6D, 10D, 16D, 10D}}});
        m.put("gold_stool", new double[][][]{{{3D, 0D, 3D, 13D, 11D, 13D}}});
        m.put("jackpot_board", new double[][][]{{{0D, 1D, 12D, 16D, 15D, 16D}}});
        m.put("laundry_counter", new double[][][]{{{0D, 0D, 3D, 16D, 12D, 16D}, {0D, 12D, 2D, 16D, 13D, 16D}, {10D, 13D, 7D, 14D, 16D, 11D}}});
        m.put("loan_shark_desk", new double[][][]{{{0D, 11D, 1D, 16D, 13D, 15D}, {1D, 0D, 2D, 15D, 11D, 3D}, {1D, 0D, 12D, 3D, 11D, 14D}, {13D, 0D, 12D, 15D, 11D, 14D}, {3D, 13D, 5D, 7D, 14.5D, 8D}}});
        m.put("lotto_machine", new double[][][]{{{2D, 0D, 4D, 14D, 2D, 15D}, {3D, 2D, 5D, 13D, 14D, 15D}, {2D, 14D, 4D, 14D, 16D, 15D}}});
        m.put("mini_slot", new double[][][]{{{4D, 0D, 6D, 12D, 10D, 13D}, {3.5D, 10D, 5.5D, 12.5D, 11D, 13.5D}}});
        m.put("neon_sign", new double[][][]{{{0D, 2D, 13D, 16D, 14D, 16D}}});
        m.put("prize_shelf", new double[][][]{{{0D, 0D, 3D, 16D, 2D, 16D}, {0D, 2D, 5D, 16D, 14D, 16D}, {0D, 14D, 4D, 16D, 15D, 16D}}, {{0D, 0D, 3D, 16D, 2D, 16D}, {0D, 2D, 5D, 16D, 14D, 16D}, {0D, 14D, 4D, 16D, 15D, 16D}}});
        m.put("rabbit_statue", new double[][][]{{{3D, 0D, 3D, 13D, 16D, 13D}}});
        m.put("race_gate", new double[][][]{{{0D, 0D, 4D, 16D, 2D, 12D}, {0D, 2D, 6D, 2D, 12D, 10D}, {14D, 2D, 6D, 16D, 12D, 10D}, {0D, 12D, 6D, 16D, 16D, 10D}}});
        m.put("roulette_table", new double[][][]{{{0D, 10D, 0D, 16D, 14D, 16D}, {12D, 0D, 1D, 15D, 10D, 4D}}, {{0D, 10D, 0D, 16D, 14D, 16D}, {1D, 0D, 1D, 4D, 10D, 4D}}, {{0D, 10D, 0D, 16D, 14D, 16D}, {12D, 0D, 12D, 15D, 10D, 15D}}, {{0D, 10D, 0D, 16D, 14D, 16D}, {1D, 0D, 12D, 4D, 10D, 15D}}});
        m.put("slot_machine", new double[][][]{{{0D, 0D, 1D, 16D, 2D, 16D}, {1D, 2D, 2D, 15D, 16D, 16D}, {0.5D, 9D, 0.5D, 15.5D, 10D, 2D}}, {{1D, 0D, 3D, 15D, 13D, 16D}, {0.5D, 13D, 1D, 15.5D, 16D, 16D}}});
        return m;
    }
}
