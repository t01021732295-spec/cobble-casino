package com.snolred.cobblecasino.game;

import java.util.List;

/** 0.11.0 몹 투기장 전용 몹 10종 (모델 · 텍스처는 tools/beast_models.py). 힘이 셀수록 배당이 낮다. */
public final class Beasts {
    private Beasts() {}

    public record Info(String id, String ko, double power, float width, float height, String feature) {}

    public static final List<Info> ALL = List.of(
            new Info("chip_slime", "칩 슬라임", 0.94, 0.8F, 0.7F, "칩을 쌓아 만든 젤리, 머리 위 칩이 빙글빙글 돈다"),
            new Info("dice_golem", "주사위 골렘", 1.12, 1.0F, 1.4F, "주사위 몸통에 굵은 팔다리, 맷집이 좋다"),
            new Info("card_soldier", "카드 병정", 0.97, 0.7F, 1.6F, "납작한 하트 카드 몸통에 창을 든 병정"),
            new Info("slot_mimic", "슬롯 미믹", 1.06, 0.9F, 1.1F, "뚜껑이 입처럼 열리는 슬롯머신, 이빨이 있다"),
            new Info("roulette_spider", "룰렛 거미", 1.08, 1.3F, 0.8F, "등의 룰렛 판이 돌고 다리가 8개"),
            new Info("neon_bat", "네온 박쥐", 0.90, 0.6F, 0.9F, "분홍 형광 날개로 둥실둥실 떠다닌다"),
            new Info("vault_turtle", "금고 거북", 1.15, 1.2F, 0.9F, "등딱지가 강철 금고라 제일 단단하다"),
            new Info("jackpot_goblin", "잭팟 고블린", 1.00, 0.6F, 1.2F, "금 이빨에 등에는 금화 자루"),
            new Info("coin_serpent", "동전 뱀", 1.03, 0.8F, 0.8F, "금화를 줄줄이 이어 만든 뱀"),
            new Info("bankrupt_ghost", "파산 유령", 0.95, 0.7F, 1.6F, "넥타이를 맨 창백한 유령, 주머니가 텅 비었다"));
}
