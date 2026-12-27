package com.snolred.cobblecasino.world;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 0.8.0 장부 (world/data/cobblecasino_progress.dat): 업적 · 랭킹 기록 · 등급 보상 · 사건 설정 · 플레이어 카지노(경영).
 * 돈 장부(BankData · CasinoState)와 따로 둔다.
 */
public class ProgressData extends SavedData {
    public static final Codec<ProgressData> CODEC = ExtraCodecs.converter(NbtOps.INSTANCE).xmap(ProgressData::decode, ProgressData::encode);
    public static final SavedDataType<ProgressData> TYPE =
            new SavedDataType<>(Identifier.fromNamespaceAndPath("cobblecasino", "cobblecasino_progress"), ProgressData::new, CODEC);

    public static ProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** 한 사람의 기록 */
    public static final class P {
        public String name = "?";
        public final Set<String> games = new HashSet<>();
        public final Set<String> ach = new HashSet<>();
        public long rounds, wins, slotRounds;
        public int streakW, streakL;
        public long bestWin;
        public String bestGame = "";
        public long week = -1, weekNet;
        public int drinks, robbers, runners;
        /** 받은 등급 보상 중 가장 높은 등급 (1 = 아직 없음) */
        public int tierClaimed = 1;
        /** 0.12.0 엔드리스 챌린지: 가장 높이 깬 층 · 가장 많이 챙긴 칩 · 도전 횟수 */
        public int endlessBest;
        public long endlessCash, endlessRuns;
    }

    /** 플레이어 카지노 (사무실 블록 하나) */
    public static final class Biz {
        public UUID owner;
        public String ownerName = "?";
        public String name = "";
        public boolean open, licensed;
        /** 아직 찾아가지 않은 수입 (더러운 칩) */
        public long till;
        public long today, todayDay = -1, total;
        public long guests;
        public int rep = 30;
        public int ads, staff, vip;
        public long lastUpkeepDay = -1;
        /** 최근 계산: 게임 기계 수 · 장식 점수 · 분당 수입 */
        public transient int machines, decor;
        public transient long perMinute;
        public transient long scannedAt = -100000;
    }

    public final Map<UUID, P> players = new HashMap<>();
    /** "차원|x,y,z" → 카지노 */
    public final Map<String, Biz> biz = new LinkedHashMap<>();
    /** 사건을 저절로 일으킬지 (/casino event auto) */
    public boolean eventsAuto = true;

    public P of(UUID id, String name) {
        P p = players.computeIfAbsent(id, k -> new P());
        if (name != null) p.name = name;
        return p;
    }

    // ───────── 저장 ─────────
    private CompoundTag encode() {
        CompoundTag root = new CompoundTag();
        CompoundTag ps = new CompoundTag();
        players.forEach((k, p) -> {
            CompoundTag t = new CompoundTag();
            t.putString("n", p.name);
            t.put("g", strings(p.games));
            t.put("a", strings(p.ach));
            t.putLong("r", p.rounds);
            t.putLong("w", p.wins);
            t.putLong("sr", p.slotRounds);
            t.putInt("sw", p.streakW);
            t.putInt("sl", p.streakL);
            t.putLong("bw", p.bestWin);
            t.putString("bg", p.bestGame);
            t.putLong("wk", p.week);
            t.putLong("wn", p.weekNet);
            t.putInt("dr", p.drinks);
            t.putInt("rb", p.robbers);
            t.putInt("rn", p.runners);
            t.putInt("tc", p.tierClaimed);
            t.putInt("eb", p.endlessBest);
            t.putLong("ec", p.endlessCash);
            t.putLong("er", p.endlessRuns);
            ps.put(k.toString(), t);
        });
        root.put("players", ps);
        ListTag bl = new ListTag();
        biz.forEach((k, b) -> {
            CompoundTag t = new CompoundTag();
            t.putString("pos", k);
            t.putString("owner", b.owner == null ? "" : b.owner.toString());
            t.putString("on", b.ownerName);
            t.putString("name", b.name);
            t.putBoolean("open", b.open);
            t.putBoolean("lic", b.licensed);
            t.putLong("till", b.till);
            t.putLong("today", b.today);
            t.putLong("td", b.todayDay);
            t.putLong("total", b.total);
            t.putLong("guests", b.guests);
            t.putInt("rep", b.rep);
            t.putInt("ads", b.ads);
            t.putInt("staff", b.staff);
            t.putInt("vip", b.vip);
            t.putLong("up", b.lastUpkeepDay);
            bl.add(t);
        });
        root.put("biz", bl);
        root.putBoolean("events_auto", eventsAuto);
        return root;
    }

    private static ListTag strings(Set<String> s) {
        ListTag l = new ListTag();
        for (String x : s) l.add(StringTag.valueOf(x));
        return l;
    }

    private static void readStrings(CompoundTag t, String key, Set<String> into) {
        for (Tag x : t.getListOrEmpty(key)) x.asString().ifPresent(into::add);
    }

    private static ProgressData decode(Tag tag) {
        ProgressData d = new ProgressData();
        if (!(tag instanceof CompoundTag root)) return d;
        CompoundTag ps = root.getCompoundOrEmpty("players");
        for (String k : ps.keySet()) {
            UUID id;
            try {
                id = UUID.fromString(k);
            } catch (IllegalArgumentException e) {
                continue;
            }
            CompoundTag t = ps.getCompoundOrEmpty(k);
            P p = new P();
            p.name = t.getStringOr("n", "?");
            readStrings(t, "g", p.games);
            readStrings(t, "a", p.ach);
            p.rounds = t.getLongOr("r", 0L);
            p.wins = t.getLongOr("w", 0L);
            p.slotRounds = t.getLongOr("sr", 0L);
            p.streakW = t.getIntOr("sw", 0);
            p.streakL = t.getIntOr("sl", 0);
            p.bestWin = t.getLongOr("bw", 0L);
            p.bestGame = t.getStringOr("bg", "");
            p.week = t.getLongOr("wk", -1L);
            p.weekNet = t.getLongOr("wn", 0L);
            p.drinks = t.getIntOr("dr", 0);
            p.robbers = t.getIntOr("rb", 0);
            p.runners = t.getIntOr("rn", 0);
            p.tierClaimed = Math.max(1, t.getIntOr("tc", 1));
            p.endlessBest = t.getIntOr("eb", 0);
            p.endlessCash = t.getLongOr("ec", 0L);
            p.endlessRuns = t.getLongOr("er", 0L);
            d.players.put(id, p);
        }
        for (Tag x : root.getListOrEmpty("biz")) {
            if (!(x instanceof CompoundTag t)) continue;
            Biz b = new Biz();
            String o = t.getStringOr("owner", "");
            try {
                b.owner = o.isEmpty() ? null : UUID.fromString(o);
            } catch (IllegalArgumentException e) {
                b.owner = null;
            }
            b.ownerName = t.getStringOr("on", "?");
            b.name = t.getStringOr("name", "");
            b.open = t.getBooleanOr("open", false);
            b.licensed = t.getBooleanOr("lic", b.open);
            b.till = t.getLongOr("till", 0L);
            b.today = t.getLongOr("today", 0L);
            b.todayDay = t.getLongOr("td", -1L);
            b.total = t.getLongOr("total", 0L);
            b.guests = t.getLongOr("guests", 0L);
            b.rep = t.getIntOr("rep", 30);
            b.ads = t.getIntOr("ads", 0);
            b.staff = t.getIntOr("staff", 0);
            b.vip = t.getIntOr("vip", 0);
            b.lastUpkeepDay = t.getLongOr("up", -1L);
            d.biz.put(t.getStringOr("pos", "?"), b);
        }
        d.eventsAuto = root.getBooleanOr("events_auto", true);
        return d;
    }
}
