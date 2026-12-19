package com.snolred.cobblecasino.bank;

import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 코블 은행 장부 (world/data/cobblecasino_bank.dat).
 * 계좌 · 카드 · 수표 · 거래 내역 · 세탁 맡김 · 환율 · 경제 로그 · 카지노 인장 위치를 모두 여기 저장한다.
 * 모든 돈 계산은 서버에서만 하고, 화면은 결과만 받아 그린다.
 */
public class BankData extends SavedData {
    public static final Codec<BankData> CODEC = ExtraCodecs.converter(NbtOps.INSTANCE).xmap(BankData::decode, BankData::encode);
    public static final SavedDataType<BankData> TYPE =
            new SavedDataType<>(Identifier.fromNamespaceAndPath("cobblecasino", "cobblecasino_bank"), BankData::new, CODEC);

    public static BankData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // ───────── 계좌 ─────────
    public static final class Account {
        public final UUID owner;
        public String no;
        public String name;
        public long balance;
        public long totalBet;
        public int credit = 3;
        public long openedDay;
        public long lastInterestDay;
        /** ATM 하루 출금: [날짜, 금액] */
        public long atmDay = -1, atmOut;
        /** 지금 쓰는 카드 번호 ("" = 없음) */
        public String card = "";

        Account(UUID owner, String no, String name) {
            this.owner = owner;
            this.no = no;
            this.name = name;
        }

        public int tier() {
            return Tiers.tierFor(totalBet);
        }
    }

    // ───────── 카드 ─────────
    public static final class Card {
        public final String no;
        public final UUID owner;
        public int tier;
        public String salt = "", pinHash = "";
        public int fails;
        public boolean locked, lost;

        Card(String no, UUID owner, int tier) {
            this.no = no;
            this.owner = owner;
            this.tier = tier;
        }

        public boolean active() {
            return !lost;
        }

        public boolean checkPin(String pin) {
            return !pinHash.isEmpty() && Codes.hashPin(salt, pin).equals(pinHash);
        }

        public void setPin(String pin) {
            salt = Codes.salt();
            pinHash = Codes.hashPin(salt, pin);
            fails = 0;
        }
    }

    // ───────── 수표 ─────────
    public static final int CHECK_VALID = 0, CHECK_STOPPED = 1, CHECK_CASHED = 2;

    public static final class Check {
        public final long serial;
        public final UUID issuer;
        public final String issuerName;
        public final long amount;
        public final long day;
        public int status;

        Check(long serial, UUID issuer, String issuerName, long amount, long day, int status) {
            this.serial = serial;
            this.issuer = issuer;
            this.issuerName = issuerName;
            this.amount = amount;
            this.day = day;
            this.status = status;
        }
    }

    // ───────── 장부 한 줄 ─────────
    public record Entry(long day, String kind, long amount, long after, String memo) {}

    // ───────── 세탁 ─────────
    public static final class Laundry {
        public long dirty;
        public long payout;
        public long readyTick;

        public Laundry(long dirty, long payout, long readyTick) {
            this.dirty = dirty;
            this.payout = payout;
            this.readyTick = readyTick;
        }
    }

    public final Map<UUID, Account> accounts = new LinkedHashMap<>();
    public final Map<String, Card> cards = new HashMap<>();
    public final Map<Long, Check> checks = new HashMap<>();
    public final Map<UUID, Deque<Entry>> ledger = new HashMap<>();
    public final Map<UUID, Laundry> laundry = new HashMap<>();
    /** 환전소 하루 환전: 플레이어 → [날짜, 칩] (계좌가 없어도 적용) */
    public final Map<UUID, long[]> exchanged = new HashMap<>();
    public long cardSerial = 4_826_000L;
    public long checkSerial;

    // ───────── 환전·경제 ─────────
    /** 자원 id → 환율 배수 (1.0 = 기본, 최저 0.5) */
    public final Map<String, Double> rateMul = new HashMap<>();
    /** 자원 id → 마지막 배수 하락 뒤 팔린 개수 */
    public final Map<String, Integer> soldCount = new HashMap<>();
    public long rateDay = -1;
    /** 서버가 새로 만든 칩 (환전 · 이자) 과 없앤 칩 (수수료 · 압수) 누계 */
    public long minted, burned;
    /** 날짜 → [유입, 유출] (최근 30일) */
    public final Map<Long, long[]> daily = new LinkedHashMap<>();
    /** 카지노 인장: "차원|좌표" */
    public final List<String> seals = new ArrayList<>();

    // ───────── 게임 (1단계) ─────────
    /** 서버 공유 잭팟 (칩 × 100, 소수 적립용). -1 = 아직 기본금을 안 채움 */
    public long jackpot100 = -1;
    /** 잃은 칩 금고 (칩 × 100). 금고 털기(나중 단계) 상금 */
    public long lostVault100;
    /** 계좌가 아직 없는 사람의 누적 베팅 (계좌를 열면 옮겨 감) */
    public final Map<UUID, Long> looseBets = new HashMap<>();
    /** 경품 주간 재고: 이번 주 키(일요일 날짜의 epochDay)와 경품 id → 이번 주 팔린 개수 */
    public long prizeWeek = Long.MIN_VALUE;
    public final Map<String, Integer> prizeSold = new HashMap<>();
    /** 게임 결과 기록 (최근 300건, 서버가 정한 결과) */
    public record GameRec(long day, String player, String game, long bet, long payout, String detail) {}

    public final Deque<GameRec> games = new ArrayDeque<>();

    public void record(long day, String player, String game, long bet, long payout, String detail) {
        games.addFirst(new GameRec(day, player, game, bet, payout, detail == null ? "" : detail));
        while (games.size() > 300) games.removeLast();
        setDirty();
    }

    /** 누적 베팅 (등급용). 계좌가 없으면 따로 모아 둔다 */
    public long totalBet(UUID player) {
        Account a = accounts.get(player);
        return a != null ? a.totalBet : looseBets.getOrDefault(player, 0L);
    }

    public void addBet(UUID player, long bet) {
        Account a = accounts.get(player);
        if (a != null) a.totalBet += bet;
        else looseBets.merge(player, bet, Long::sum);
        setDirty();
    }

    public int tierOf(UUID player) {
        return Tiers.tierFor(totalBet(player));
    }

    // ───────── 계좌 도구 ─────────
    public Optional<Account> account(UUID player) {
        return Optional.ofNullable(accounts.get(player));
    }

    public Optional<Account> byNo(String no) {
        String n = no.replace(" ", "");
        for (Account a : accounts.values()) if (a.no.equals(n)) return Optional.of(a);
        return Optional.empty();
    }

    public Optional<Account> byName(String name) {
        for (Account a : accounts.values()) if (a.name.equalsIgnoreCase(name.trim())) return Optional.of(a);
        return Optional.empty();
    }

    public Account open(UUID player, String name, long day) {
        Account a = accounts.get(player);
        if (a != null) return a;
        String no;
        do {
            no = Codes.randomAccountNo();
        } while (byNo(no).isPresent());
        a = new Account(player, no, name);
        a.openedDay = day;
        a.lastInterestDay = day;
        Long loose = looseBets.remove(player);
        if (loose != null) a.totalBet += loose;
        accounts.put(player, a);
        log(player, day, "계좌 개설", 0, 0, a.no);
        setDirty();
        return a;
    }

    public Card issueCard(Account a, int tier, String pin) {
        if (!a.card.isEmpty()) {
            Card old = cards.get(a.card);
            if (old != null) old.lost = true;
        }
        String no;
        do {
            cardSerial++;
            no = Codes.cardNumber(tier, cardSerial);
        } while (cards.containsKey(no));
        Card c = new Card(no, a.owner, tier);
        c.setPin(pin);
        cards.put(no, c);
        a.card = no;
        setDirty();
        return c;
    }

    public Optional<Card> card(String no) {
        return Optional.ofNullable(cards.get(no));
    }

    /** 잔액 변경 + 장부 기록. 잔액이 모자라면 false */
    public boolean change(Account a, long delta, long day, String kind, String memo) {
        if (a.balance + delta < 0) return false;
        a.balance += delta;
        log(a.owner, day, kind, delta, a.balance, memo);
        setDirty();
        return true;
    }

    public void log(UUID player, long day, String kind, long amount, long after, String memo) {
        Deque<Entry> d = ledger.computeIfAbsent(player, k -> new ArrayDeque<>());
        d.addFirst(new Entry(day, kind, amount, after, memo == null ? "" : memo));
        while (d.size() > 60) d.removeLast();
        setDirty();
    }

    public List<Entry> history(UUID player, int n) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ledger.getOrDefault(player, new ArrayDeque<>())) {
            if (out.size() >= n) break;
            out.add(e);
        }
        return out;
    }

    public Check newCheck(UUID issuer, String issuerName, long amount, long day) {
        checkSerial++;
        Check c = new Check(checkSerial, issuer, issuerName, amount, day, CHECK_VALID);
        checks.put(c.serial, c);
        setDirty();
        return c;
    }

    // ───────── 경제 로그 ─────────
    public void flow(long day, long in, long out) {
        long[] v = daily.computeIfAbsent(day, k -> new long[2]);
        v[0] += in;
        v[1] += out;
        while (daily.size() > 30) daily.remove(daily.keySet().iterator().next());
        setDirty();
    }

    public void mint(long day, long chips) {
        minted += chips;
        flow(day, chips, 0);
    }

    public void burn(long day, long chips) {
        burned += chips;
        flow(day, 0, chips);
    }

    /** 서버에 도는 칩 총량 (만든 칩 − 없앤 칩) */
    public long circulating() {
        return minted - burned;
    }

    /** 오늘 이 플레이어가 환전한 칩 */
    public long exchangedToday(UUID player, long day) {
        long[] v = exchanged.get(player);
        return v != null && v[0] == day ? v[1] : 0L;
    }

    public void addExchanged(UUID player, long day, long chips) {
        exchanged.put(player, new long[]{day, exchangedToday(player, day) + chips});
        setDirty();
    }

    public long totalDeposits() {
        long s = 0;
        for (Account a : accounts.values()) s += a.balance;
        return s;
    }

    // ───────── 저장 ─────────
    private CompoundTag encode() {
        CompoundTag root = new CompoundTag();
        ListTag acc = new ListTag();
        for (Account a : accounts.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("owner", a.owner.toString());
            t.putString("no", a.no);
            t.putString("name", a.name);
            t.putLong("balance", a.balance);
            t.putLong("bet", a.totalBet);
            t.putInt("credit", a.credit);
            t.putLong("opened", a.openedDay);
            t.putLong("interest", a.lastInterestDay);
            t.putLong("atm_day", a.atmDay);
            t.putLong("atm_out", a.atmOut);
            t.putString("card", a.card);
            acc.add(t);
        }
        root.put("accounts", acc);
        ListTag cl = new ListTag();
        for (Card c : cards.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("no", c.no);
            t.putString("owner", c.owner.toString());
            t.putInt("tier", c.tier);
            t.putString("salt", c.salt);
            t.putString("pin", c.pinHash);
            t.putInt("fails", c.fails);
            t.putBoolean("locked", c.locked);
            t.putBoolean("lost", c.lost);
            cl.add(t);
        }
        root.put("cards", cl);
        ListTag ch = new ListTag();
        for (Check c : checks.values()) {
            CompoundTag t = new CompoundTag();
            t.putLong("serial", c.serial);
            t.putString("issuer", c.issuer.toString());
            t.putString("issuer_name", c.issuerName);
            t.putLong("amount", c.amount);
            t.putLong("day", c.day);
            t.putInt("status", c.status);
            ch.add(t);
        }
        root.put("checks", ch);
        CompoundTag led = new CompoundTag();
        ledger.forEach((k, d) -> {
            ListTag l = new ListTag();
            for (Entry e : d) {
                CompoundTag t = new CompoundTag();
                t.putLong("d", e.day());
                t.putString("k", e.kind());
                t.putLong("a", e.amount());
                t.putLong("b", e.after());
                t.putString("m", e.memo());
                l.add(t);
            }
            led.put(k.toString(), l);
        });
        root.put("ledger", led);
        CompoundTag lau = new CompoundTag();
        laundry.forEach((k, v) -> lau.putLongArray(k.toString(), new long[]{v.dirty, v.payout, v.readyTick}));
        root.put("laundry", lau);
        CompoundTag exc = new CompoundTag();
        exchanged.forEach((k, v) -> exc.putLongArray(k.toString(), v.clone()));
        root.put("exchanged", exc);
        root.putLong("card_serial", cardSerial);
        root.putLong("check_serial", checkSerial);
        CompoundTag rates = new CompoundTag();
        rateMul.forEach(rates::putDouble);
        root.put("rate_mul", rates);
        CompoundTag sold = new CompoundTag();
        soldCount.forEach(sold::putInt);
        root.put("sold", sold);
        root.putLong("rate_day", rateDay);
        root.putLong("minted", minted);
        root.putLong("burned", burned);
        CompoundTag dl = new CompoundTag();
        daily.forEach((k, v) -> dl.putLongArray(String.valueOf(k), v.clone()));
        root.put("daily", dl);
        ListTag sl = new ListTag();
        for (String s : seals) {
            CompoundTag t = new CompoundTag();
            t.putString("s", s);
            sl.add(t);
        }
        root.put("seals", sl);
        root.putLong("jackpot", jackpot100);
        root.putLong("lost_vault", lostVault100);
        CompoundTag lb = new CompoundTag();
        looseBets.forEach((k, v) -> lb.putLong(k.toString(), v));
        root.put("loose_bets", lb);
        root.putLong("prize_week", prizeWeek);
        CompoundTag ps = new CompoundTag();
        prizeSold.forEach(ps::putInt);
        root.put("prize_sold", ps);
        ListTag gl = new ListTag();
        for (GameRec g : games) {
            CompoundTag t = new CompoundTag();
            t.putLong("d", g.day());
            t.putString("p", g.player());
            t.putString("g", g.game());
            t.putLong("b", g.bet());
            t.putLong("w", g.payout());
            t.putString("x", g.detail());
            gl.add(t);
        }
        root.put("games", gl);
        return root;
    }

    private static BankData decode(Tag tag) {
        BankData d = new BankData();
        if (!(tag instanceof CompoundTag root)) return d;
        for (Tag t0 : root.getListOrEmpty("accounts")) {
            if (!(t0 instanceof CompoundTag t)) continue;
            parse(t.getStringOr("owner", "")).ifPresent(u -> {
                Account a = new Account(u, t.getStringOr("no", ""), t.getStringOr("name", "?"));
                a.balance = t.getLongOr("balance", 0L);
                a.totalBet = t.getLongOr("bet", 0L);
                a.credit = t.getIntOr("credit", 3);
                a.openedDay = t.getLongOr("opened", 0L);
                a.lastInterestDay = t.getLongOr("interest", 0L);
                a.atmDay = t.getLongOr("atm_day", -1L);
                a.atmOut = t.getLongOr("atm_out", 0L);
                a.card = t.getStringOr("card", "");
                d.accounts.put(u, a);
            });
        }
        for (Tag t0 : root.getListOrEmpty("cards")) {
            if (!(t0 instanceof CompoundTag t)) continue;
            parse(t.getStringOr("owner", "")).ifPresent(u -> {
                Card c = new Card(t.getStringOr("no", ""), u, t.getIntOr("tier", 1));
                c.salt = t.getStringOr("salt", "");
                c.pinHash = t.getStringOr("pin", "");
                c.fails = t.getIntOr("fails", 0);
                c.locked = t.getBooleanOr("locked", false);
                c.lost = t.getBooleanOr("lost", false);
                d.cards.put(c.no, c);
            });
        }
        for (Tag t0 : root.getListOrEmpty("checks")) {
            if (!(t0 instanceof CompoundTag t)) continue;
            parse(t.getStringOr("issuer", "")).ifPresent(u -> {
                Check c = new Check(t.getLongOr("serial", 0L), u, t.getStringOr("issuer_name", "?"), t.getLongOr("amount", 0L),
                        t.getLongOr("day", 0L), t.getIntOr("status", CHECK_VALID));
                d.checks.put(c.serial, c);
            });
        }
        CompoundTag led = root.getCompoundOrEmpty("ledger");
        for (String k : led.keySet()) {
            parse(k).ifPresent(u -> {
                Deque<Entry> dq = new ArrayDeque<>();
                for (Tag t0 : led.getListOrEmpty(k)) {
                    if (t0 instanceof CompoundTag t) {
                        dq.addLast(new Entry(t.getLongOr("d", 0L), t.getStringOr("k", ""), t.getLongOr("a", 0L), t.getLongOr("b", 0L),
                                t.getStringOr("m", "")));
                    }
                }
                d.ledger.put(u, dq);
            });
        }
        CompoundTag lau = root.getCompoundOrEmpty("laundry");
        for (String k : lau.keySet()) {
            parse(k).ifPresent(u -> lau.getLongArray(k).ifPresent(arr -> {
                if (arr.length >= 3) d.laundry.put(u, new Laundry(arr[0], arr[1], arr[2]));
            }));
        }
        CompoundTag exc = root.getCompoundOrEmpty("exchanged");
        for (String k : exc.keySet()) {
            parse(k).ifPresent(u -> exc.getLongArray(k).ifPresent(arr -> {
                if (arr.length >= 2) d.exchanged.put(u, new long[]{arr[0], arr[1]});
            }));
        }
        d.cardSerial = root.getLongOr("card_serial", d.cardSerial);
        d.checkSerial = root.getLongOr("check_serial", 0L);
        CompoundTag rates = root.getCompoundOrEmpty("rate_mul");
        for (String k : rates.keySet()) d.rateMul.put(k, rates.getDoubleOr(k, 1.0));
        CompoundTag sold = root.getCompoundOrEmpty("sold");
        for (String k : sold.keySet()) d.soldCount.put(k, sold.getIntOr(k, 0));
        d.rateDay = root.getLongOr("rate_day", -1L);
        d.minted = root.getLongOr("minted", 0L);
        d.burned = root.getLongOr("burned", 0L);
        CompoundTag dl = root.getCompoundOrEmpty("daily");
        for (String k : dl.keySet()) {
            try {
                long day = Long.parseLong(k);
                dl.getLongArray(k).ifPresent(arr -> {
                    if (arr.length >= 2) d.daily.put(day, new long[]{arr[0], arr[1]});
                });
            } catch (NumberFormatException ignored) {
                // 손상된 날짜는 건너뜀
            }
        }
        for (Tag t0 : root.getListOrEmpty("seals")) {
            if (t0 instanceof CompoundTag t) {
                String s = t.getStringOr("s", "");
                if (!s.isEmpty() && !d.seals.contains(s)) d.seals.add(s);
            }
        }
        d.jackpot100 = root.getLongOr("jackpot", -1L);
        d.lostVault100 = root.getLongOr("lost_vault", 0L);
        CompoundTag lb = root.getCompoundOrEmpty("loose_bets");
        for (String k : lb.keySet()) parse(k).ifPresent(u -> d.looseBets.put(u, lb.getLongOr(k, 0L)));
        d.prizeWeek = root.getLongOr("prize_week", Long.MIN_VALUE);
        CompoundTag ps = root.getCompoundOrEmpty("prize_sold");
        for (String k : ps.keySet()) d.prizeSold.put(k, ps.getIntOr(k, 0));
        for (Tag t0 : root.getListOrEmpty("games")) {
            if (t0 instanceof CompoundTag t) {
                d.games.addLast(new GameRec(t.getLongOr("d", 0L), t.getStringOr("p", "?"), t.getStringOr("g", "?"), t.getLongOr("b", 0L),
                        t.getLongOr("w", 0L), t.getStringOr("x", "")));
            }
        }
        return d;
    }

    private static Optional<UUID> parse(String s) {
        try {
            return Optional.of(UUID.fromString(s));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
