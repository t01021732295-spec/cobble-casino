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
        B.push("phase2");
    }

    public static final ModConfigSpec.IntValue ROUND_SECONDS = B.comment("룰렛 · 주사위: 첫 베팅 뒤 이만큼 지나면 같이 돌림(초)").defineInRange("roundSeconds", 20, 3, 300);
    public static final ModConfigSpec.IntValue DEALER_FEE = B.comment("딜러 부르기 비용(칩, 계좌에서), VIP 카드는 무료").defineInRange("dealerFee", 500, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue POKER_SMALL_BLIND = B.comment("홀덤 스몰 블라인드").defineInRange("pokerSmallBlind", 10, 1, 100000);
    public static final ModConfigSpec.DoubleValue POKER_RAKE = B.comment("홀덤 레이크 (0.05 = 5%)").defineInRange("pokerRake", 0.05, 0.0, 0.5);
    public static final ModConfigSpec.IntValue POKER_RAKE_CAP = B.comment("홀덤 한 판 레이크 상한").defineInRange("pokerRakeCap", 200, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue POKER_TURN_SECONDS = B.comment("홀덤 한 차례 제한 시간(초)").defineInRange("pokerTurnSeconds", 30, 5, 600);
    public static final ModConfigSpec.DoubleValue DUEL_FEE = B.comment("동전 결투 수수료 (0.02 = 2%)").defineInRange("duelFee", 0.02, 0.0, 0.5);
    public static final ModConfigSpec.IntValue VAULT_TRY = B.comment("금고 털기 도전 한 번 비용").defineInRange("vaultTry", 100, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue HOUSE_MIN = B.comment("플레이어 하우스 테이블: 금고가 이보다 적으면 테이블이 닫힘").defineInRange("houseMin", 1000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue HOUSE_MAX_SHARE = B.comment("플레이어 하우스: 한 판 베팅은 금고의 이 비율까지").defineInRange("houseMaxShare", 0.10, 0.01, 1.0);
    public static final ModConfigSpec.DoubleValue LOAN_RATE = B.comment("은행 대출 이자 (0.10 = 10%)").defineInRange("loanRate", 0.10, 0.0, 5.0);
    public static final ModConfigSpec.DoubleValue LOAN_RATE_PLATINUM = B.comment("플래티넘 카드(5등급) 이상 대출 이자").defineInRange("loanRatePlatinum", 0.09, 0.0, 5.0);
    public static final ModConfigSpec.IntValue LOAN_DAYS = B.comment("은행 대출 기한(게임 일)").defineInRange("loanDays", 7, 1, 365);
    public static final ModConfigSpec.IntValue LOAN_MAX = B.comment("은행 대출 한도 최대(칩)").defineInRange("loanMax", 50000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue LOAN_POOL = B.comment("서버 전체 대출 잔액은 칩 총량의 이 비율까지").defineInRange("loanPool", 0.30, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue SHARK_RATE = B.comment("사채 이자 (0.30 = 30%)").defineInRange("sharkRate", 0.30, 0.0, 10.0);
    public static final ModConfigSpec.IntValue SHARK_DAYS = B.comment("사채 기한(게임 일)").defineInRange("sharkDays", 3, 1, 365);
    public static final ModConfigSpec.IntValue SHARK_MAX = B.comment("사채 최대(칩) — 0.10.0부터 쓰지 않음 (사채는 한도 없음)").defineInRange("sharkMax", 100000, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec.DoubleValue SHARK_PENALTY = B.comment("수금꾼을 처치하면 빚에 붙는 위약금").defineInRange("sharkPenalty", 0.10, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue COLLECTORS = B.comment("사채를 못 갚으면 수금꾼이 쫓아옴").define("collectors", true);
    public static final ModConfigSpec.IntValue TIER_DECAY_DAYS = B.comment("이만큼 베팅이 없으면 VIP 등급이 한 단계 내려감 (0 = 끔)").defineInRange("tierDecayDays", 30, 0, 3650);
    public static final ModConfigSpec.IntValue VIP_FREE_SPINS = B.comment("VIP 카드(6등급) 이상 하루 슬롯 무료 스핀 수").defineInRange("vipFreeSpins", 10, 0, 1000);

    static {
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private CasinoConfig() {}
}
