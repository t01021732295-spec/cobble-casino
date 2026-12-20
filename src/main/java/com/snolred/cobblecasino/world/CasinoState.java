package com.snolred.cobblecasino.world;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * 2단계 장부 (world/data/cobblecasino_world.dat): 은행 대출 · 사채 · 플레이어 하우스 테이블 · VIP 하루 혜택 · 주간 손실(돌려받기용).
 * 0·1단계 장부(BankData)와 따로 둔다. 신용 등급은 은행 계좌(BankData.Account.credit)에 있다.
 */
public class CasinoState extends SavedData {
    public static final Codec<CasinoState> CODEC = ExtraCodecs.converter(NbtOps.INSTANCE).xmap(CasinoState::decode, CasinoState::encode);
    public static final SavedDataType<CasinoState> TYPE =
            new SavedDataType<>(Identifier.fromNamespaceAndPath("cobblecasino", "cobblecasino_world"), CasinoState::new, CODEC);

    public static CasinoState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // ───────── 은행 대출 ─────────
    public static final class Loan {
        /** 빌린 원금 */
        public long principal;
        /** 갚을 돈 (원금 + 이자, 갚은 만큼 줄어듦) */
        public long owed;
        public long takenDay, dueDay;
        public boolean extended;
        /** 연체를 이미 신용에 반영했는가 */
        public boolean lateMarked;
        public long lastCollectDay = -1;
    }

    // ───────── 사채 ─────────
    public static final class Shark {
        public long owed;
        public long takenDay, dueDay;
        /** 수금꾼을 처치한 횟수 (다음 수금꾼이 그만큼 더 셈) */
        public int kills;
        /** 마지막으로 수금꾼이 온 날 */
        public long lastSpawnDay = -1;
        /** 로열 카드: 한 번의 빚에 1번 하루 늦게 옴 */
        public boolean royalUsed;
        public String name = "?";
    }

    // ───────── 플레이어 하우스 테이블 ─────────
    public static final class House {
        public UUID owner;
        public String ownerName;
        /** 테이블 금고 (칩) */
        public long bank;
        /** 주인이 넣은 원금 (뺄 때 이만큼은 깨끗한 칩, 넘는 건 더러운 칩) */
        public long principal;
        /** 진행 중인 판에 묶인 돈 (지급 대비) */
        public transient long reserved;
        public long profit;
    }

    public final Map<UUID, Loan> loans = new HashMap<>();
    public final Map<UUID, Shark> sharks = new HashMap<>();
    /** "차원|좌표" → 하우스 */
    public final Map<String, House> houses = new LinkedHashMap<>();
    /** 플레이어 → 혜택 이름 → 마지막으로 쓴 날 / 쓴 횟수 */
    public final Map<UUID, CompoundTag> perks = new HashMap<>();
    /** 이번 주 서버 하우스 게임 순손실 (돌려받기) */
    public final Map<UUID, Long> weekLoss = new HashMap<>();
    public long weekStartDay = -1;
    /** 도박 전용 모드: 시작 칩 · 하루 한 번 기본 칩 (/casino gamblemode) */
    public boolean gambleMode;
    /** 마지막 베팅한 날 (등급 유지) */
    public final Map<UUID, Long> lastBetDay = new HashMap<>();

    // ───────── 주간 복권 ─────────
    public record Ticket(UUID owner, String name, int[] nums) {}

    /** 이번 회차 주 키 (Prizes.weekKey) */
    public long lottoWeek = -1;
    /** 이번 회차 당첨금 풀 (이월 포함) */
    public long lottoPool;
    public final java.util.List<Ticket> tickets = new java.util.ArrayList<>();
    /** 지난 추첨: 번호 · 회차 번호 · 결과 한 줄 */
    public int[] lastDraw = new int[0];
    public int drawId;
    public String lastDrawText = "";
    /** /casino build 로 지은 VVIP 룸 안쪽 상자: "차원|x0|y0|z0|x1|y1|z1" */
    public final java.util.List<String> vvipRooms = new java.util.ArrayList<>();
    /** 찾아가지 않은 당첨금 */
    public final Map<UUID, Long> lottoWin = new HashMap<>();

    // ───────── 혜택 도구 ─────────
    public CompoundTag perk(UUID p) {
        return perks.computeIfAbsent(p, k -> new CompoundTag());
    }

    /** 오늘 이 혜택을 몇 번 썼나 */
    public int usedToday(UUID p, String key, long day) {
        CompoundTag t = perk(p);
        return t.getLongOr(key + "_day", -1L) == day ? t.getIntOr(key + "_n", 0) : 0;
    }

    public void use(UUID p, String key, long day) {
        int n = usedToday(p, key, day);
        CompoundTag t = perk(p);
        t.putLong(key + "_day", day);
        t.putInt(key + "_n", n + 1);
        setDirty();
    }

    public Optional<Loan> loan(UUID p) {
        return Optional.ofNullable(loans.get(p));
    }

    public long totalLoans() {
        long s = 0;
        for (Loan l : loans.values()) s += l.owed;
        return s;
    }

    public long totalShark() {
        long s = 0;
        for (Shark l : sharks.values()) s += l.owed;
        return s;
    }

    // ───────── 저장 ─────────
    private CompoundTag encode() {
        CompoundTag root = new CompoundTag();
        CompoundTag lo = new CompoundTag();
        loans.forEach((k, l) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("p", l.principal);
            t.putLong("o", l.owed);
            t.putLong("t", l.takenDay);
            t.putLong("d", l.dueDay);
            t.putBoolean("x", l.extended);
            t.putBoolean("late", l.lateMarked);
            t.putLong("c", l.lastCollectDay);
            lo.put(k.toString(), t);
        });
        root.put("loans", lo);
        CompoundTag sh = new CompoundTag();
        sharks.forEach((k, l) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("o", l.owed);
            t.putLong("t", l.takenDay);
            t.putLong("d", l.dueDay);
            t.putInt("k", l.kills);
            t.putLong("s", l.lastSpawnDay);
            t.putBoolean("r", l.royalUsed);
            t.putString("n", l.name);
            sh.put(k.toString(), t);
        });
        root.put("sharks", sh);
        ListTag hl = new ListTag();
        houses.forEach((k, h) -> {
            CompoundTag t = new CompoundTag();
            t.putString("pos", k);
            t.putString("owner", h.owner.toString());
            t.putString("name", h.ownerName);
            t.putLong("bank", h.bank);
            t.putLong("principal", h.principal);
            t.putLong("profit", h.profit);
            hl.add(t);
        });
        root.put("houses", hl);
        CompoundTag pk = new CompoundTag();
        perks.forEach((k, v) -> pk.put(k.toString(), v.copy()));
        root.put("perks", pk);
        CompoundTag wl = new CompoundTag();
        weekLoss.forEach((k, v) -> wl.putLong(k.toString(), v));
        root.put("week_loss", wl);
        root.putLong("week_start", weekStartDay);
        root.putBoolean("gamble_mode", gambleMode);
        CompoundTag lb = new CompoundTag();
        lastBetDay.forEach((k, v) -> lb.putLong(k.toString(), v));
        root.put("last_bet", lb);
        root.putLong("lotto_week", lottoWeek);
        root.putLong("lotto_pool", lottoPool);
        ListTag tl = new ListTag();
        for (Ticket tk : tickets) {
            CompoundTag t = new CompoundTag();
            t.putString("o", tk.owner().toString());
            t.putString("n", tk.name());
            t.putIntArray("x", tk.nums());
            tl.add(t);
        }
        root.put("tickets", tl);
        root.putIntArray("last_draw", lastDraw);
        root.putInt("draw_id", drawId);
        root.putString("last_draw_text", lastDrawText);
        root.putString("vvip_rooms", String.join(";", vvipRooms));
        CompoundTag lw = new CompoundTag();
        lottoWin.forEach((k, v) -> lw.putLong(k.toString(), v));
        root.put("lotto_win", lw);
        return root;
    }

    private static CasinoState decode(Tag tag) {
        CasinoState d = new CasinoState();
        if (!(tag instanceof CompoundTag root)) return d;
        CompoundTag lo = root.getCompoundOrEmpty("loans");
        for (String k : lo.keySet()) {
            parse(k).ifPresent(u -> {
                CompoundTag t = lo.getCompoundOrEmpty(k);
                Loan l = new Loan();
                l.principal = t.getLongOr("p", 0L);
                l.owed = t.getLongOr("o", 0L);
                l.takenDay = t.getLongOr("t", 0L);
                l.dueDay = t.getLongOr("d", 0L);
                l.extended = t.getBooleanOr("x", false);
                l.lateMarked = t.getBooleanOr("late", false);
                l.lastCollectDay = t.getLongOr("c", -1L);
                if (l.owed > 0) d.loans.put(u, l);
            });
        }
        CompoundTag sh = root.getCompoundOrEmpty("sharks");
        for (String k : sh.keySet()) {
            parse(k).ifPresent(u -> {
                CompoundTag t = sh.getCompoundOrEmpty(k);
                Shark l = new Shark();
                l.owed = t.getLongOr("o", 0L);
                l.takenDay = t.getLongOr("t", 0L);
                l.dueDay = t.getLongOr("d", 0L);
                l.kills = t.getIntOr("k", 0);
                l.lastSpawnDay = t.getLongOr("s", -1L);
                l.royalUsed = t.getBooleanOr("r", false);
                l.name = t.getStringOr("n", "?");
                if (l.owed > 0) d.sharks.put(u, l);
            });
        }
        for (Tag t0 : root.getListOrEmpty("houses")) {
            if (!(t0 instanceof CompoundTag t)) continue;
            parse(t.getStringOr("owner", "")).ifPresent(u -> {
                House h = new House();
                h.owner = u;
                h.ownerName = t.getStringOr("name", "?");
                h.bank = t.getLongOr("bank", 0L);
                h.principal = t.getLongOr("principal", 0L);
                h.profit = t.getLongOr("profit", 0L);
                d.houses.put(t.getStringOr("pos", ""), h);
            });
        }
        CompoundTag pk = root.getCompoundOrEmpty("perks");
        for (String k : pk.keySet()) parse(k).ifPresent(u -> d.perks.put(u, pk.getCompoundOrEmpty(k).copy()));
        CompoundTag wl = root.getCompoundOrEmpty("week_loss");
        for (String k : wl.keySet()) parse(k).ifPresent(u -> d.weekLoss.put(u, wl.getLongOr(k, 0L)));
        d.weekStartDay = root.getLongOr("week_start", -1L);
        d.gambleMode = root.getBooleanOr("gamble_mode", false);
        CompoundTag lb = root.getCompoundOrEmpty("last_bet");
        for (String k : lb.keySet()) parse(k).ifPresent(u -> d.lastBetDay.put(u, lb.getLongOr(k, 0L)));
        d.lottoWeek = root.getLongOr("lotto_week", -1L);
        d.lottoPool = root.getLongOr("lotto_pool", 0L);
        for (Tag t0 : root.getListOrEmpty("tickets")) {
            if (!(t0 instanceof CompoundTag t)) continue;
            parse(t.getStringOr("o", "")).ifPresent(u -> d.tickets.add(new Ticket(u, t.getStringOr("n", "?"), t.getIntArray("x").orElse(new int[0]))));
        }
        d.lastDraw = root.getIntArray("last_draw").orElse(new int[0]);
        d.drawId = root.getIntOr("draw_id", 0);
        d.lastDrawText = root.getStringOr("last_draw_text", "");
        for (String v : root.getStringOr("vvip_rooms", "").split(";")) if (!v.isBlank()) d.vvipRooms.add(v);
        CompoundTag lw = root.getCompoundOrEmpty("lotto_win");
        for (String k : lw.keySet()) parse(k).ifPresent(u -> d.lottoWin.put(u, lw.getLongOr(k, 0L)));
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
