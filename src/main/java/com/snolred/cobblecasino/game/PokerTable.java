package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * 텍사스 홀덤 테이블 (딜러가 없는 카드 테이블). 2~4명이 칩을 걸고 겨루고, 하우스는 판돈의 5%(한 판 최대 200칩, 플롭이 열린 판만)만 가져간다.
 * 칩은 걸 때마다 가방에서 가져가고, 가진 칩이 모자라면 올인. 사이드 팟까지 나눈다.
 * 차례마다 제한 시간(30초)이 지나면 체크할 수 있으면 체크, 아니면 폴드한다. 화면을 닫으면 자리에서 일어난다.
 * 딴 칩: 내가 건 만큼은 낸 칩 그대로, 그 이상은 더러운 칩.
 */
public final class PokerTable {
    public static final int SEATS = 4;
    public static final int WAITING = 0, PREFLOP = 1, FLOP = 2, TURN = 3, RIVER = 4, SHOWDOWN = 5;
    public static final String[] PHASE = {"대기", "프리플롭", "플롭", "턴", "리버", "쇼다운"};

    public static final class Seat {
        public final UUID id;
        public String name;
        public final List<Integer> hole = new ArrayList<>();
        public long street, contributed;
        public Wager.@Nullable Stake stake;
        public boolean folded, allIn, acted, inHand, show;
        public int score = -1;
        public long won;

        Seat(UUID id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static final Map<String, PokerTable> TABLES = new HashMap<>();

    public final ServerLevel level;
    public final BlockPos pos;
    public final Seat[] seats = new Seat[SEATS];
    public final List<Integer> board = new ArrayList<>();
    private List<Integer> deck = new ArrayList<>();
    private int deckPos;
    public int phase = WAITING, button = -1, turn = -1, handId;
    public long currentBet, minRaise, turnDeadline = -1, showUntil = -1;
    public String lastResult = "";

    private PokerTable(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    public static PokerTable get(ServerLevel level, BlockPos pos) {
        return TABLES.computeIfAbsent(House.key(level, pos), k -> new PokerTable(level, pos));
    }

    public static boolean busy(ServerLevel level, BlockPos pos) {
        PokerTable t = TABLES.get(House.key(level, pos));
        return t != null && t.phase >= PREFLOP && t.phase <= RIVER;
    }

    public long bigBlind() {
        return CasinoConfig.POKER_SMALL_BLIND.get() * 2L;
    }

    public long smallBlind() {
        return CasinoConfig.POKER_SMALL_BLIND.get();
    }

    public long pot() {
        long p = 0;
        for (Seat s : seats) if (s != null) p += s.contributed;
        return p;
    }

    public int seatOf(UUID id) {
        for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].id.equals(id)) return i;
        return -1;
    }

    private @Nullable ServerPlayer player(Seat s) {
        return level.getServer().getPlayerList().getPlayer(s.id);
    }

    private long chips(Seat s) {
        ServerPlayer p = player(s);
        return p == null ? 0 : Wager.available(p);
    }

    public long chipsOf(Seat s) {
        return chips(s);
    }

    // ───────── 자리 ─────────
    public String sit(ServerPlayer sp) {
        if (seatOf(sp.getUUID()) >= 0) return "!이미 앉아 있어요";
        if (Wager.available(sp) < bigBlind()) return "!빅 블라인드(" + GameTime.fmt(bigBlind()) + "칩)보다 칩이 많아야 앉을 수 있어요";
        for (int i = 0; i < SEATS; i++) {
            if (seats[i] == null) {
                seats[i] = new Seat(sp.getUUID(), sp.getName().getString());
                if (phase == WAITING) maybeStart();
                return (i + 1) + "번 자리에 앉았어요";
            }
        }
        return "!자리가 다 찼어요 (최대 " + SEATS + "명)";
    }

    public void stand(UUID id) {
        int i = seatOf(id);
        if (i < 0) return;
        Seat s = seats[i];
        if (s.inHand && !s.folded && phase >= PREFLOP && phase <= RIVER) {
            s.folded = true;
            s.acted = true;
            tell(s.name + ": 자리를 떠나 폴드");
            if (countIn(x -> x.inHand && !x.folded) <= 1) award();
            else if (turn == i) afterAction(i);
        }
        if (phase >= PREFLOP && phase <= RIVER && s.inHand) {
            // 판이 끝날 때까지 기록용으로 남겨 두고, 끝나면 비운다
            s.show = false;
            pendingLeave.add(id);
        } else {
            seats[i] = null;
        }
    }

    private final List<UUID> pendingLeave = new ArrayList<>();

    // ───────── 판 진행 ─────────
    private int next(int from, java.util.function.Predicate<Seat> ok) {
        for (int k = 1; k <= SEATS; k++) {
            int i = (from + k + SEATS) % SEATS;
            if (seats[i] != null && ok.test(seats[i])) return i;
        }
        return -1;
    }

    private int countIn(java.util.function.Predicate<Seat> ok) {
        int n = 0;
        for (Seat s : seats) if (s != null && ok.test(s)) n++;
        return n;
    }

    public boolean canStart() {
        int n = 0;
        for (Seat s : seats) if (s != null && player(s) != null && chips(s) >= bigBlind()) n++;
        return n >= 2;
    }

    public void maybeStart() {
        if (phase != WAITING || !canStart()) return;
        start();
    }

    private void start() {
        board.clear();
        deck = Cards.deck(1, Wager.RNG);
        deckPos = 0;
        lastResult = "";
        for (Seat s : seats) {
            if (s == null) continue;
            s.hole.clear();
            s.street = s.contributed = 0;
            s.stake = null;
            s.folded = s.allIn = s.acted = s.show = false;
            s.score = -1;
            s.won = 0;
            s.inHand = player(s) != null && chips(s) >= bigBlind();
        }
        handId++;
        button = next(button < 0 ? -1 : button, s -> s.inHand);
        int players = countIn(s -> s.inHand);
        int sb = players == 2 ? button : next(button, s -> s.inHand);
        int bb = next(sb, s -> s.inHand);
        for (int r = 0; r < 2; r++) for (int k = 0; k < SEATS; k++) {
            int i = (button + 1 + k) % SEATS;
            if (seats[i] != null && seats[i].inHand) seats[i].hole.add(deck.get(deckPos++));
        }
        phase = PREFLOP;
        put(sb, smallBlind());
        put(bb, bigBlind());
        currentBet = bigBlind();
        minRaise = bigBlind();
        for (Seat s : seats) if (s != null) s.acted = false;
        turn = next(bb, s -> s.inHand && !s.folded && !s.allIn);
        if (turn < 0 || countIn(s -> s.inHand && !s.folded && !s.allIn) <= 1 && streetSettled()) {
            runOut();
            return;
        }
        resetClock();
        tell(seats[sb].name + "(SB " + smallBlind() + ") · " + seats[bb].name + "(BB " + bigBlind() + ")");
    }

    /** seat i 가 amount 를 더 건다 (모자라면 올인) */
    private void put(int i, long amount) {
        Seat s = seats[i];
        ServerPlayer p = player(s);
        if (p == null || amount <= 0) return;
        long have = Wager.available(p);
        long pay = Math.min(amount, have);
        Wager.Stake st = Wager.take(p, pay);
        if (st == null) return;
        s.stake = Wager.plus(s.stake, st);
        s.street += pay;
        s.contributed += pay;
        if (pay >= have) s.allIn = true;
    }

    private void resetClock() {
        turnDeadline = level.getGameTime() + CasinoConfig.POKER_TURN_SECONDS.get() * 20L;
    }

    public int secondsLeft() {
        return turnDeadline < 0 ? -1 : (int) Math.max(0, (turnDeadline - level.getGameTime() + 19) / 20);
    }

    public long toCall(Seat s) {
        return Math.max(0, currentBet - s.street);
    }

    /** 레이즈할 때 최소 '총액' */
    public long minRaiseTo() {
        return currentBet + Math.max(minRaise, bigBlind());
    }

    public static final int FOLD = 1, CHECK_CALL = 2, RAISE = 3, ALLIN = 4;

    public String act(ServerPlayer sp, int action, long raiseTo) {
        int i = seatOf(sp.getUUID());
        if (i < 0) return "!자리에 앉아 주세요";
        if (phase < PREFLOP || phase > RIVER) return "!판이 시작되지 않았어요";
        if (i != turn) return "!내 차례가 아니에요";
        Seat s = seats[i];
        long call = toCall(s);
        String said;
        switch (action) {
            case FOLD -> {
                s.folded = true;
                said = "폴드";
            }
            case CHECK_CALL -> {
                if (call == 0) said = "체크";
                else {
                    put(i, call);
                    said = s.allIn ? "올인 콜" : "콜 " + GameTime.fmt(call);
                }
            }
            case RAISE, ALLIN -> {
                long have = Wager.available(sp);
                long target = action == ALLIN ? s.street + have : raiseTo;
                if (action == RAISE && target < minRaiseTo() && s.street + have > target) return "!최소 " + GameTime.fmt(minRaiseTo()) + "칩까지 올려야 해요";
                if (target <= currentBet) {
                    if (action == ALLIN) {
                        put(i, have);
                        said = "올인 " + GameTime.fmt(s.street);
                        break;
                    }
                    return "!지금 베팅보다 높게 올려 주세요";
                }
                long before = currentBet;
                put(i, target - s.street);
                if (s.street > before) {
                    long inc = s.street - before;
                    if (inc >= minRaise) minRaise = inc;
                    currentBet = s.street;
                    for (Seat o : seats) if (o != null && o != s && !o.folded && !o.allIn) o.acted = false;
                }
                said = (s.allIn ? "올인 " : "레이즈 ") + GameTime.fmt(s.street);
            }
            default -> {
                return "!";
            }
        }
        s.acted = true;
        tell(s.name + ": " + said);
        afterAction(i);
        return said;
    }

    private boolean streetSettled() {
        for (Seat s : seats) {
            if (s == null || !s.inHand || s.folded || s.allIn) continue;
            if (!s.acted || s.street != currentBet) return false;
        }
        return true;
    }

    private void afterAction(int from) {
        if (countIn(s -> s.inHand && !s.folded) <= 1) {
            award();
            return;
        }
        if (streetSettled()) {
            nextStreet();
            return;
        }
        turn = next(from, s -> s.inHand && !s.folded && !s.allIn);
        resetClock();
    }

    private void nextStreet() {
        for (Seat s : seats) {
            if (s == null) continue;
            s.street = 0;
            s.acted = false;
        }
        currentBet = 0;
        minRaise = bigBlind();
        if (phase == RIVER) {
            showdown();
            return;
        }
        int n = phase == PREFLOP ? 3 : 1;
        for (int k = 0; k < n; k++) board.add(deck.get(deckPos++));
        phase++;
        if (countIn(s -> s.inHand && !s.folded && !s.allIn) <= 1) {
            runOut();
            return;
        }
        turn = next(button, s -> s.inHand && !s.folded && !s.allIn);
        resetClock();
    }

    /** 더 걸 사람이 없으면 리버까지 깔고 쇼다운 */
    private void runOut() {
        while (board.size() < 5) board.add(deck.get(deckPos++));
        phase = RIVER;
        showdown();
    }

    private void showdown() {
        for (Seat s : seats) {
            if (s == null || !s.inHand || s.folded) continue;
            List<Integer> all = new ArrayList<>(s.hole);
            all.addAll(board);
            s.score = PokerEval.best(all);
            s.show = true;
        }
        distribute();
    }

    /** 한 사람만 남았을 때 */
    private void award() {
        distribute();
    }

    private void distribute() {
        MinecraftServer server = level.getServer();
        long total = pot();
        long rake = 0;
        if (board.size() >= 3) rake = Math.min(CasinoConfig.POKER_RAKE_CAP.get(), (long) Math.floor(total * CasinoConfig.POKER_RAKE.get()));
        // 사이드 팟: 건 금액 단계별로
        List<Long> levels = new ArrayList<>();
        for (Seat s : seats) if (s != null && s.inHand && s.contributed > 0 && !levels.contains(s.contributed)) levels.add(s.contributed);
        levels.sort(Long::compare);
        long prev = 0;
        long rakeLeft = rake;
        for (long lv : levels) {
            long part = 0;
            for (Seat s : seats) if (s != null && s.inHand) part += Math.max(0, Math.min(s.contributed, lv) - prev);
            long cut = Math.min(rakeLeft, part);
            part -= cut;
            rakeLeft -= cut;
            List<Seat> eligible = new ArrayList<>();
            int best = -2;
            for (Seat s : seats) {
                if (s == null || !s.inHand || s.folded || s.contributed < lv) continue;
                if (s.score > best) {
                    best = s.score;
                    eligible.clear();
                }
                if (s.score == best) eligible.add(s);
            }
            if (eligible.isEmpty()) {
                // 이 단계에 남은 사람이 없으면 (모두 폴드) 그 단계까지 건 사람 중 안 접은 사람에게
                for (Seat s : seats) if (s != null && s.inHand && !s.folded) eligible.add(s);
            }
            if (!eligible.isEmpty()) {
                long share = part / eligible.size(), rem = part - share * eligible.size();
                for (int k = 0; k < eligible.size(); k++) eligible.get(k).won += share + (k == 0 ? rem : 0);
            }
            prev = lv;
        }
        StringBuilder sb = new StringBuilder();
        for (Seat s : seats) {
            if (s == null || !s.inHand) continue;
            ServerPlayer p = player(s);
            if (p != null && s.stake != null && s.won > 0) Wager.pay(p, s.stake, s.won);
            if (p != null && s.contributed > 0) {
                Wager.recordPvp(p, "홀덤", s.contributed, s.won, (s.show ? Cards.names(s.hole) + " " + PokerEval.category(s.score) : "폴드")
                        + " · 보드 " + Cards.names(board));
            }
            if (s.won > 0) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(s.name).append(' ').append(GameTime.fmt(s.won)).append("칩");
                if (s.show && s.score >= 0) sb.append(" (").append(PokerEval.category(s.score)).append(')');
            }
        }
        if (rake > 0) BankData.get(server).burn(GameTime.day(server), rake);
        lastResult = "🏆 " + sb + (rake > 0 ? " · 레이크 " + GameTime.fmt(rake) : "");
        tell(lastResult);
        phase = SHOWDOWN;
        turn = -1;
        turnDeadline = -1;
        showUntil = level.getGameTime() + 120;
        for (UUID id : pendingLeave) {
            int i = seatOf(id);
            if (i >= 0) seats[i] = null;
        }
        pendingLeave.clear();
    }

    private void tell(String msg) {
        for (Seat s : seats) {
            if (s == null) continue;
            ServerPlayer p = player(s);
            if (p != null) p.sendSystemMessage(Component.literal("🃏 " + msg).withStyle(ChatFormatting.GRAY));
        }
    }

    // ───────── 시간 ─────────
    public static void tickAll() {
        for (PokerTable t : TABLES.values()) t.tick();
    }

    private void tick() {
        long now = level.getGameTime();
        // 떠난 사람 정리
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s != null && player(s) == null && !(s.inHand && phase >= PREFLOP && phase <= RIVER)) seats[i] = null;
        }
        if (phase == SHOWDOWN && now >= showUntil) {
            phase = WAITING;
            showUntil = -1;
        }
        if (phase == WAITING && now % 20 == 0) maybeStart();
        if (phase >= PREFLOP && phase <= RIVER && turn >= 0 && turnDeadline >= 0 && now >= turnDeadline) {
            Seat s = seats[turn];
            if (s == null) return;
            ServerPlayer p = player(s);
            if (p != null && toCall(s) == 0) act(p, CHECK_CALL, 0);
            else {
                s.folded = true;
                s.acted = true;
                tell(s.name + ": 시간 초과로 폴드");
                afterAction(turn);
            }
        }
    }
}
