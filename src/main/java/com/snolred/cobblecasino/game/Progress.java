package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.world.ProgressData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * 0.8.0 목표와 보상: 업적 · 랭킹 · 등급 보상.
 * 모든 게임 정산(Wager.settle · recordPvp)이 onGame 을 부르고, 특별한 순간(잭팟 · 금고 털기 · 세탁 등)은 unlock 을 바로 부른다.
 * 업적 보상은 깨끗한 칩이라 서버 칩 총량에 새로 생긴 돈(유입)으로 기록한다.
 */
public final class Progress {
    private Progress() {}

    public record Ach(String id, String name, String desc, long reward, boolean announce) {}

    public static final List<Ach> ACH = List.of(
            new Ach("first_bet", "첫 베팅", "아무 게임이나 한 판 하기", 100, false),
            new Ach("first_win", "첫 승리", "한 판에서 이기기", 100, false),
            new Ach("slot_100", "슬롯 마니아", "슬롯머신 100판 돌리기", 500, false),
            new Ach("jackpot", "잭팟!", "슬롯 공유 잭팟 터뜨리기", 2000, true),
            new Ach("roulette_number", "숫자 하나에 인생을", "룰렛 숫자 하나 맞히기 (36배)", 500, false),
            new Ach("x10", "열 배의 기적", "한 판에 판돈의 10배 이상 받기", 1000, false),
            new Ach("big_win", "대박", "한 판에 이익 1만 칩 이상", 2000, true),
            new Ach("high_roller", "하이롤러", "한 판에 5,000칩 이상 걸기", 1000, false),
            new Ach("bet_100k", "단골 손님", "누적 베팅 10만 칩", 1500, false),
            new Ach("streak5", "연승 행진", "5판 연속 이기기", 800, false),
            new Ach("unlucky10", "오늘은 아닌가 봐", "10판 연속 지기", 500, false),
            new Ach("all_games", "카지노 정복", "서로 다른 게임 12가지 해 보기", 3000, true),
            new Ach("crash_10x", "끝까지 버틴 자", "엘리트라 크래시에서 10배 넘게 착지", 1000, false),
            new Ach("race_win", "경마 왕", "동물 레이스 우승 맞히기", 300, false),
            new Ach("arena_win", "투기장 감별사", "몹 투기장 승자 맞히기", 300, false),
            new Ach("scratch_win", "긁어서 당첨", "즉석 복권 당첨", 300, false),
            new Ach("baccarat_tie", "타이!", "바카라 타이 맞히기", 800, false),
            new Ach("wheel_40", "바퀴의 축복", "빅 휠 조커나 로고 맞히기", 1000, false),
            new Ach("vault", "금고 털이범", "잃은 칩 금고 털기 성공", 5000, true),
            new Ach("launder", "깨끗한 돈", "세탁소에 처음 맡기기", 300, false),
            new Ach("drinks10", "단골 바 손님", "음료 10잔 마시기", 300, false),
            new Ach("robber", "카지노 보안관", "카지노 강도 처치", 500, false),
            new Ach("runner", "현상금 사냥꾼", "도망친 채무자 잡기", 500, false),
            new Ach("open_casino", "사장님", "내 카지노 영업 시작", 1000, true),
            new Ach("guests100", "손님이 줄을 서요", "내 카지노 손님 100명", 2000, false),
            new Ach("vip", "VIP", "VIP 등급 달성", 2000, true),
            new Ach("black_diamond", "블랙 다이아몬드", "최고 등급 달성", 10000, true),
            new Ach("all_in_win", "배짱 승부", "가진 칩을 모두 걸고(올인) 이기기", 1000, false),
            new Ach("all_in_lose", "빈털터리", "올인했다가 몽땅 잃기 (위로금)", 300, false),
            new Ach("vvip_room", "VVIP 손님", "VVIP 룸에서 한 판 하기", 1500, true),
            new Ach("all_in_big", "인생 역전", "올인해서 판돈의 5배 이상 받기", 3000, true),
            new Ach("big_chip", "큰손", "한 판에 1만 칩 이상 걸기", 1500, false),
            new Ach("whale", "고래", "한 판에 5만 칩 이상 걸기", 3000, true),
            new Ach("bet_1m", "VIP 단골", "누적 베팅 100만 칩", 5000, true),
            new Ach("bet_10m", "카지노의 전설", "누적 베팅 1,000만 칩", 20000, true),
            new Ach("shark_borrow", "위험한 거래", "사채를 처음 빌리기", 100, false),
            new Ach("shark_big", "간 큰 채무자", "사채를 한 번에 100만 칩 이상 빌리기", 500, false),
            new Ach("labor_done", "노동의 대가", "흑요석 광산에서 풀려나기", 500, false),
            new Ach("labor_3", "광산 단골", "강제 노동 3번 마치기", 1000, false),
            new Ach("concierge", "VVIP 대접", "VVIP 컨시어지 선물 받기", 500, false),
            new Ach("vvip_drink", "샴페인 서비스", "VVIP 바에서 공짜 음료 받기", 300, false),
            new Ach("safe_cracker", "금고 털이 장인", "금고 비밀번호 맞히기", 800, false),
            new Ach("safe_house", "사장님 금고", "카지노 사장 금고 털기", 2000, true),
            new Ach("hilo_5", "피에레트의 단골", "하이로우 5연속 맞히기", 1000, false),
            new Ach("double_5", "간이 배 밖으로", "더블 오어 낫싱 5번 연속 두 배", 3000, true),
            new Ach("double_million", "백만장자의 동전", "더블 오어 낫싱으로 100만 칩 챙기기", 10000, true),
            new Ach("giant_roulette", "모두의 룰렛", "카지노 가운데 큰 룰렛에서 한 판", 300, false),
            new Ach("secret_room", "책장 뒤의 방", "비밀 책장 뒤 비밀 방 찾기", 1500, true),
            new Ach("arena_debtor", "인생 역전", "투기장에서 끌려온 채무자에게 걸어 이기기", 800, false),
            new Ach("endless_5", "탑 오르기", "무한의 탑 5층 깨기", 500, false),
            new Ach("endless_10", "첫 보스 격파", "무한의 탑 10층 보스 금고 깨기", 1500, true),
            new Ach("endless_20", "끝없는 도전자", "무한의 탑 20층 깨기", 5000, true),
            new Ach("endless_30", "탑의 주인", "무한의 탑 30층 깨기", 20000, true),
            new Ach("endless_home", "무사 귀환", "무한의 탑 5층 이상에서 챙겨 나오기", 300, false),
            new Ach("challenge_1", "첫 관문", "엔드리스 챌린지 1단계 통과", 300, false),
            new Ach("challenge_5", "버티는 자", "엔드리스 챌린지 5단계 통과", 3000, true),
            new Ach("challenge_10", "끝없는 챌린저", "엔드리스 챌린지 10단계 통과", 20000, true));

    /** 서로 다른 게임으로 세는 이름 (하우스 테이블 표시는 앞부분만) */
    public static final int ALL_GAMES = 12;

    /** 등급 보상 (인덱스 = 등급 - 1): 깨끗한 칩 */
    public static final long[] TIER_CHIPS = {0, 300, 800, 1500, 2500, 4000, 6000, 8000, 10000, 20000};
    public static final String[] TIER_EXTRA = {"", "코블 콜라 3캔", "럭키 세븐 칵테일 2잔", "행운의 토끼발", "모히토 · 블루 라군 1잔씩",
            "네온 재킷", "샴페인 1병", "금빛 파티 모자", "샴페인 3병", "블랙 다이아몬드 트로피 · 블랙 다이아 칵테일"};

    public static Ach ach(String id) {
        for (Ach a : ACH) if (a.id().equals(id)) return a;
        return null;
    }

    public static ProgressData.P me(ServerPlayer p) {
        return ProgressData.get(p.level().getServer()).of(p.getUUID(), p.getName().getString());
    }

    /** 이번 주 키가 바뀌었으면 주간 순이익을 0으로 */
    private static void week(ProgressData.P r) {
        long w = Prizes.weekKey();
        if (r.week != w) {
            r.week = w;
            r.weekNet = 0;
        }
    }

    /** 게임 한 판 정산 (모든 게임) */
    public static void onGame(ServerPlayer p, String game, long bet, long payout) {
        if (bet <= 0) return;
        MinecraftServer server = p.level().getServer();
        ProgressData d = ProgressData.get(server);
        ProgressData.P r = d.of(p.getUUID(), p.getName().getString());
        week(r);
        String g = game.contains(" (") ? game.substring(0, game.indexOf(" (")) : game;
        r.games.add(g);
        r.rounds++;
        if (g.equals("슬롯")) r.slotRounds++;
        long net = payout - bet;
        r.weekNet += net;
        if (net > 0) {
            r.wins++;
            r.streakW++;
            r.streakL = 0;
            if (net > r.bestWin) {
                r.bestWin = net;
                r.bestGame = g;
            }
        } else if (net < 0) {
            r.streakL++;
            r.streakW = 0;
        }
        d.setDirty();
        unlock(p, "first_bet");
        if (net > 0) unlock(p, "first_win");
        if (r.slotRounds >= 100) unlock(p, "slot_100");
        if (payout >= bet * 10) unlock(p, "x10");
        if (net >= 10_000) unlock(p, "big_win");
        if (bet >= 5_000) unlock(p, "high_roller");
        if (bet >= 10_000) unlock(p, "big_chip");
        if (bet >= 50_000) unlock(p, "whale");
        if (r.streakW >= 5) unlock(p, "streak5");
        if (r.streakL >= 10) unlock(p, "unlucky10");
        if (r.games.size() >= ALL_GAMES) unlock(p, "all_games");
        if (net > 0) {
            switch (g) {
                case "엘리트라 크래시" -> {
                    if (payout >= bet * 10) unlock(p, "crash_10x");
                }
                case "동물 레이스" -> unlock(p, "race_win");
                case "몹 투기장" -> unlock(p, "arena_win");
                case "즉석 복권" -> unlock(p, "scratch_win");
                default -> {
                }
            }
        }
        BankData bd = BankData.get(server);
        long total = bd.totalBet(p.getUUID());
        if (total >= 100_000) unlock(p, "bet_100k");
        if (total >= 1_000_000) unlock(p, "bet_1m");
        if (total >= 10_000_000) unlock(p, "bet_10m");
        int tier = bd.tierOf(p.getUUID());
        if (tier >= 6) unlock(p, "vip");
        if (tier >= 10) unlock(p, "black_diamond");
        if (tier > r.tierClaimed) {
            p.sendOverlayMessage(Component.literal("🎁 " + Tiers.NAME[tier - 1] + " 등급 보상을 받을 수 있어요 (/cc 또는 명예의 전당)").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** 업적 달성 (이미 있으면 아무것도 안 함) */
    public static void unlock(ServerPlayer p, String id) {
        Ach a = ach(id);
        if (a == null) return;
        MinecraftServer server = p.level().getServer();
        ProgressData d = ProgressData.get(server);
        ProgressData.P r = d.of(p.getUUID(), p.getName().getString());
        if (!r.ach.add(id)) return;
        d.setDirty();
        if (a.reward() > 0) {
            Chips.give(p, a.reward(), false);
            BankData.get(server).mint(GameTime.day(server), a.reward());
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.2F);
        p.sendSystemMessage(Component.literal("🏆 업적 달성: " + a.name() + " (" + a.desc() + ") · 보상 " + GameTime.fmt(a.reward()) + "칩")
                .withStyle(ChatFormatting.GOLD));
        p.sendOverlayMessage(Component.literal("🏆 업적: " + a.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (a.announce()) {
            server.getPlayerList().broadcastSystemMessage(Component.literal("🏆 " + p.getName().getString() + " 님이 업적 '" + a.name() + "'을(를) 달성했어요!")
                    .withStyle(ChatFormatting.YELLOW), false);
        }
    }

    /** 등급 보상 받기: 아직 안 받은 가장 낮은 등급 하나. 결과 한 줄 (! 로 시작하면 실패) */
    public static String claimTier(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        ProgressData d = ProgressData.get(server);
        ProgressData.P r = d.of(p.getUUID(), p.getName().getString());
        int tier = BankData.get(server).tierOf(p.getUUID());
        if (r.tierClaimed >= tier) return "!받을 등급 보상이 없어요. 베팅이 쌓여 등급이 오르면 생겨요";
        int t = r.tierClaimed + 1;
        r.tierClaimed = t;
        d.setDirty();
        long chips = TIER_CHIPS[t - 1];
        Chips.give(p, chips, false);
        BankData.get(server).mint(GameTime.day(server), chips);
        for (ItemStack s : tierItems(t)) Chips.giveStack(p, s);
        p.inventoryMenu.broadcastChanges();
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        return Tiers.NAME[t - 1] + " 등급 보상: " + GameTime.fmt(chips) + "칩 + " + TIER_EXTRA[t - 1];
    }

    private static ItemStack drink(String id, int n) {
        return new ItemStack(ModItems.DRINKS.get(id).get(), n);
    }

    private static List<ItemStack> tierItems(int t) {
        List<ItemStack> l = new ArrayList<>();
        switch (t) {
            case 2 -> l.add(drink("cobble_cola", 3));
            case 3 -> l.add(drink("lucky_seven", 2));
            case 4 -> l.add(new ItemStack(ModItems.LUCKY_RABBIT_FOOT.get()));
            case 5 -> {
                l.add(drink("mojito", 1));
                l.add(drink("blue_lagoon", 1));
            }
            case 6 -> l.add(new ItemStack(ModItems.NEON_JACKET.get()));
            case 7 -> l.add(drink("champagne", 1));
            case 8 -> l.add(new ItemStack(ModItems.GOLD_PARTY_HAT.get()));
            case 9 -> l.add(drink("champagne", 3));
            case 10 -> {
                l.add(new ItemStack(ModItems.BLACK_DIAMOND_TROPHY.get()));
                l.add(drink("black_diamond_cocktail", 1));
            }
            default -> {
            }
        }
        return l;
    }

    // ───────── 랭킹 ─────────
    public record Row(String name, long value, boolean me) {}

    /** kind 0 = 이번 주 순이익, 1 = 최고 한 판 이익, 2 = 누적 베팅, 3 = 무한의 탑 최고 층, 4 = 엔드리스 챌린지 최고 통과 단계 (3 · 4는 0은 빼고) */
    public static List<Row> ranking(MinecraftServer server, int kind, UUID me, int limit) {
        ProgressData d = ProgressData.get(server);
        BankData bd = BankData.get(server);
        long w = Prizes.weekKey();
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<UUID, ProgressData.P> e : d.players.entrySet()) {
            ProgressData.P r = e.getValue();
            long v = switch (kind) {
                case 0 -> r.week == w ? r.weekNet : 0;
                case 1 -> r.bestWin;
                case 3 -> r.endlessBest;
                case 4 -> r.ch.best;
                default -> bd.totalBet(e.getKey());
            };
            if (kind >= 3 && v <= 0) continue;
            rows.add(new Row(r.name, v, e.getKey().equals(me)));
        }
        rows.sort(Comparator.comparingLong(Row::value).reversed());
        return rows.size() > limit ? new ArrayList<>(rows.subList(0, limit)) : rows;
    }

    public static int rankOf(MinecraftServer server, int kind, UUID me) {
        List<Row> all = ranking(server, kind, me, Integer.MAX_VALUE);
        for (int i = 0; i < all.size(); i++) if (all.get(i).me()) return i + 1;
        return -1;
    }
}
