package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * 주간 복권: 1~30 중 숫자 5개를 고른 표 한 장 100칩. 판매액의 절반이 당첨금 풀에 쌓이고 나머지는 사라진다.
 * 매주 일요일 0시(서버 컴퓨터 시각, 경품 재고와 같은 때)에 추첨한다. 관리자는 /casino lotto draw 로 바로 추첨할 수 있다.
 * 5개 다 맞음 풀의 60%, 4개 25%, 3개 15%를 그 등수 당첨자끼리 나눈다. 당첨자가 없는 등수의 몫은 다음 주로 넘어간다.
 * 당첨금은 복권 판매기에서 찾아가고, 전부 더러운 칩으로 나온다.
 */
public final class Lotto {
    private Lotto() {}

    public static final int MAX_NUM = 30, PICK = 5, PRICE = 100, PER_WEEK = 20;
    public static final double POOL_SHARE = 0.5;
    public static final double[] TIER_SHARE = {0.60, 0.25, 0.15};

    public static CasinoState state(MinecraftServer server) {
        CasinoState cs = CasinoState.get(server);
        if (cs.lottoWeek < 0) {
            cs.lottoWeek = Prizes.weekKey();
            cs.setDirty();
        }
        return cs;
    }

    public static int myTickets(CasinoState cs, UUID u) {
        int n = 0;
        for (CasinoState.Ticket t : cs.tickets) if (t.owner().equals(u)) n++;
        return n;
    }

    /** 숫자 5개가 맞게 골라졌나 (정렬해서 돌려줌) */
    public static int @Nullable [] valid(int[] nums) {
        if (nums == null || nums.length != PICK) return null;
        int[] s = nums.clone();
        Arrays.sort(s);
        for (int i = 0; i < PICK; i++) {
            if (s[i] < 1 || s[i] > MAX_NUM) return null;
            if (i > 0 && s[i] == s[i - 1]) return null;
        }
        return s;
    }

    public static int[] quickPick(RandomSource r) {
        int[] all = new int[MAX_NUM];
        for (int i = 0; i < MAX_NUM; i++) all[i] = i + 1;
        for (int i = 0; i < PICK; i++) {
            int j = i + r.nextInt(MAX_NUM - i);
            int t = all[i];
            all[i] = all[j];
            all[j] = t;
        }
        int[] out = Arrays.copyOf(all, PICK);
        Arrays.sort(out);
        return out;
    }

    public static @Nullable String buy(ServerPlayer sp, int[] nums) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = state(server);
        int[] s = valid(nums);
        if (s == null) return "숫자를 서로 다르게 5개 골라 주세요";
        if (myTickets(cs, sp.getUUID()) >= PER_WEEK) return "한 주에 " + PER_WEEK + "장까지 살 수 있어요";
        if (Wager.take(sp, PRICE) == null) return "칩이 모자라요 (한 장 " + PRICE + "칩)";
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        Wager.spend(sp, "주간 복권", PRICE, "번호 " + Arrays.toString(s));
        cs.lottoPool += Math.round(PRICE * POOL_SHARE);
        cs.tickets.add(new CasinoState.Ticket(sp.getUUID(), sp.getName().getString(), s));
        cs.setDirty();
        d.setDirty();
        return null;
    }

    public static long claim(ServerPlayer sp) {
        CasinoState cs = state(sp.level().getServer());
        Long w = cs.lottoWin.remove(sp.getUUID());
        if (w == null || w <= 0) return 0;
        Chips.give(sp, w, true);
        cs.setDirty();
        return w;
    }

    /** 주가 바뀌었으면 지난 주 표로 추첨 */
    public static void tick(MinecraftServer server) {
        CasinoState cs = state(server);
        long wk = Prizes.weekKey();
        if (wk != cs.lottoWeek) {
            draw(server);
            cs.lottoWeek = wk;
            cs.setDirty();
        }
    }

    public static String draw(MinecraftServer server) {
        CasinoState cs = state(server);
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        int[] win = quickPick(RandomSource.create());
        long pool = cs.lottoPool;
        Map<Integer, java.util.List<CasinoState.Ticket>> byTier = new HashMap<>();
        for (CasinoState.Ticket t : cs.tickets) {
            int hit = 0;
            for (int n : t.nums()) if (Arrays.binarySearch(win, n) >= 0) hit++;
            int tier = 5 - hit; // 0 = 5개, 1 = 4개, 2 = 3개
            if (tier <= 2) byTier.computeIfAbsent(tier, k -> new java.util.ArrayList<>()).add(t);
        }
        long paid = 0;
        StringBuilder sb = new StringBuilder();
        for (int tier = 0; tier < 3; tier++) {
            var list = byTier.get(tier);
            long share = (long) Math.floor(pool * TIER_SHARE[tier]);
            if (list == null || list.isEmpty()) continue;
            long each = share / list.size();
            for (CasinoState.Ticket t : list) {
                cs.lottoWin.merge(t.owner(), each, Long::sum);
                d.mint(day, each);
                d.record(day, t.name(), "주간 복권 당첨", 0, each, (5 - tier) + "개 맞음");
            }
            paid += each * list.size();
            sb.append(5 - tier).append("개 ").append(list.size()).append("명 · 한 장 ").append(fmt(each)).append("칩  ");
        }
        int sold = cs.tickets.size();
        cs.lottoPool = pool - paid;
        cs.tickets.clear();
        cs.lastDraw = win;
        cs.drawId++;
        cs.lastDrawText = sold == 0 ? "판매된 표가 없었어요" : sb.length() == 0 ? "1~3등 당첨자가 없어 " + fmt(cs.lottoPool) + "칩이 다음 주로 넘어가요"
                : sb.toString().trim();
        cs.setDirty();
        d.setDirty();
        String nums = Arrays.toString(win);
        server.getPlayerList().broadcastSystemMessage(Component.literal("🎟 주간 복권 " + cs.drawId + "회 추첨: " + nums + " · " + cs.lastDrawText)
                .withStyle(ChatFormatting.GOLD), false);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.8F, 1.2F);
            Long w = cs.lottoWin.get(p.getUUID());
            if (w != null && w > 0) p.sendSystemMessage(Component.literal("🎉 복권 당첨금 " + fmt(w) + "칩이 기다려요. 복권 판매기에서 찾아가세요")
                    .withStyle(ChatFormatting.GREEN));
        }
        return "추첨 " + nums + " · " + cs.lastDrawText;
    }

    static String fmt(long n) {
        return String.format("%,d", n);
    }
}
