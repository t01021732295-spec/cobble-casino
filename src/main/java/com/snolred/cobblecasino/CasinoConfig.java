package com.snolred.cobblecasino;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 서버 설정 (서버가 클라이언트에 맞춰 줌, SYNCED). 0단계 경제 · 은행 · 세탁 + 1단계 게임. */
public final class CasinoConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    static {
        B.push("exchange");
    }

    public static final ModConfigSpec.IntValue RATE_IRON = B.comment("철 주괴 1개 기본 환율(칩)").defineInRange("rateIron", 1, 0, 100000);
    public static final ModConfigSpec.IntValue RATE_GOLD = B.comment("금 주괴 1개 기본 환율(칩)").defineInRange("rateGold", 4, 0, 100000);
    public static final ModConfigSpec.IntValue RATE_EMERALD = B.comment("에메랄드 1개 기본 환율(칩)").defineInRange("rateEmerald", 10, 0, 100000);
    public static final ModConfigSpec.IntValue RATE_DIAMOND = B.comment("다이아몬드 1개 기본 환율(칩)").defineInRange("rateDiamond", 40, 0, 100000);
    public static final ModConfigSpec.IntValue DROP_EVERY = B.comment("서버 전체에서 이만큼 팔릴 때마다 환율이 내려감").defineInRange("dropEvery", 64, 1, 100000);
    public static final ModConfigSpec.DoubleValue DROP_STEP = B.comment("한 번 내려갈 때 비율 (0.02 = 2%)").defineInRange("dropStep", 0.02, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue RECOVER = B.comment("게임 하루마다 회복하는 비율 (0.05 = 5%)").defineInRange("recoverPerDay", 0.05, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue MIN_RATE = B.comment("환율 최저 비율 (0.5 = 기본의 50%)").defineInRange("minRate", 0.5, 0.0, 1.0);
    public static final ModConfigSpec.IntValue DAILY_LIMIT = B.comment("1인 하루 환전 한도(칩)").defineInRange("dailyLimit", 2000, 0, Integer.MAX_VALUE);

    static {
        B.pop();
        B.push("bank");
    }

    public static final ModConfigSpec.IntValue ATM_DAILY = B.comment("ATM 하루 출금 한도(칩), 창구는 한도 없음").defineInRange("atmDailyWithdraw", 20000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue TRANSFER_FEE = B.comment("송금 수수료 (0.01 = 1%)").defineInRange("transferFee", 0.01, 0.0, 1.0);
    public static final ModConfigSpec.IntValue CHECK_MIN = B.comment("수표 최소 금액").defineInRange("checkMin", 10000, 1, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue CHECK_STOP_FEE = B.comment("수표 지급 정지 수수료").defineInRange("checkStopFee", 50, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue INTEREST = B.comment("게임 7일마다 붙는 예금 이자 (0.005 = 0.5%)").defineInRange("interest", 0.005, 0.0, 1.0);
    public static final ModConfigSpec.IntValue INTEREST_CAP = B.comment("한 번에 붙는 이자 최대(칩)").defineInRange("interestCap", 500, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue PIN_TRIES = B.comment("비밀번호를 이만큼 틀리면 카드가 잠김").defineInRange("pinTries", 3, 1, 10);
    public static final ModConfigSpec.IntValue REISSUE_FEE = B.comment("카드 재발급 수수료").defineInRange("reissueFee", 100, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue ATM_PRICE = B.comment("은행에서 사는 ATM 가격").defineInRange("atmPrice", 5000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.BooleanValue ATM_NEEDS_SEAL = B.comment("ATM 이 카지노 인장 구역 안에서만 작동").define("atmNeedsSeal", true);

    static {
        B.pop();
        B.push("laundry");
    }

    public static final ModConfigSpec.DoubleValue LAUNDRY_FEE = B.comment("세탁소 수수료 (0.2 = 20%)").defineInRange("fee", 0.2, 0.0, 1.0);
    public static final ModConfigSpec.IntValue LAUNDRY_TICKS = B.comment("세탁에 걸리는 시간(틱, 24000 = 게임 하루)").defineInRange("ticks", 24000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.BooleanValue LAUNDRY_NIGHT_ONLY = B.comment("세탁소는 밤에만 영업").define("nightOnly", true);
    public static final ModConfigSpec.BooleanValue CRACKDOWN = B.comment("더러운 칩을 많이 들고 다니면 가끔 압수").define("crackdown", true);
    public static final ModConfigSpec.IntValue CRACKDOWN_OVER = B.comment("이만큼 넘게 들고 다니면 단속 대상").defineInRange("crackdownOver", 5000, 0, Integer.MAX_VALUE);

    static {
        B.pop();
        B.push("seal");
    }

    public static final ModConfigSpec.IntValue SEAL_RADIUS = B.comment("카지노 인장 구역 반경(칸)").defineInRange("radius", 32, 1, 256);

    static {
        B.pop();
        B.push("games");
    }

    public static final ModConfigSpec.BooleanValue GAMES_NEED_SEAL = B.comment("슬롯머신 · 룰렛 · 경품 진열대가 카지노 인장 구역 안에서만 작동").define("needSeal", true);
    public static final ModConfigSpec.IntValue JACKPOT_SEED = B.comment("공유 잭팟 기본금(칩), 터진 뒤 하우스가 다시 채움").defineInRange("jackpotSeed", 5000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue JACKPOT_RATE = B.comment("슬롯 베팅 중 잭팟에 쌓이는 비율 (0.01 = 1%)").defineInRange("jackpotRate", 0.01, 0.0, 0.2);
    public static final ModConfigSpec.DoubleValue LOST_VAULT_SHARE = B.comment("잃은 칩 중 금고(금고 털기 상금)에 쌓이는 비율").defineInRange("lostVaultShare", 0.2, 0.0, 1.0);
    public static final ModConfigSpec.IntValue LOST_VAULT_CAP = B.comment("잃은 칩 금고 최대(칩)").defineInRange("lostVaultCap", 500000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue PRIZE_DISCOUNT = B.comment("실버 카드(3등급)부터 경품 할인 (0.03 = 3%)").defineInRange("prizeDiscount", 0.03, 0.0, 0.5);

    static {
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private CasinoConfig() {}
}
