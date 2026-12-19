package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * VIP 등급 혜택 (2단계). 혜택은 편의와 꾸미기에 머물러 야생 진행을 앞지르지 않는다.
 * 은행 대출이 연체되면 혜택이 멈춘다 (한 판 최대 베팅은 그대로).
 * 하루 1번짜리 혜택(무료 스핀 · 공짜 음료 · 무료 금고 도전 · 딜러 무료 호출)은 칩이 새로 생기는 구멍이라 경제 로그로 지켜본다.
 */
public final class Perks {
    private Perks() {}

    public static final String FREE_SPIN = "free_spin", DRINK = "drink", VAULT = "vault_free", DEALER = "dealer_free";

    public static int tier(MinecraftServer server, UUID p) {
        return BankData.get(server).tierOf(p);
    }

    /** 은행 대출 연체 중이면 VIP 혜택이 멈춘다 */
    public static boolean suspended(MinecraftServer server, UUID p) {
        CasinoState.Loan l = CasinoState.get(server).loans.get(p);
        return l != null && GameTime.day(server) > l.dueDay;
    }

    /** 혜택용 등급 (연체 중이면 1) */
    public static int perkTier(MinecraftServer server, UUID p) {
        return suspended(server, p) ? 1 : tier(server, p);
    }

    public static boolean has(ServerPlayer p, int minTier) {
        return perkTier(p.level().getServer(), p.getUUID()) >= minTier;
    }

    /** 오늘 남은 하루 혜택 횟수 */
    public static int left(ServerPlayer p, String key, int perDay) {
        var server = p.level().getServer();
        return Math.max(0, perDay - CasinoState.get(server).usedToday(p.getUUID(), key, GameTime.day(server)));
    }

    public static void use(ServerPlayer p, String key) {
        var server = p.level().getServer();
        CasinoState.get(server).use(p.getUUID(), key, GameTime.day(server));
    }

    public static int freeSpinsLeft(ServerPlayer p) {
        return has(p, 6) ? left(p, FREE_SPIN, CasinoConfig.VIP_FREE_SPINS.get()) : 0;
    }

    /** 세탁소 수수료: 다이아 VVIP(8등급)부터 15% */
    public static double laundryFee(ServerPlayer p) {
        double base = CasinoConfig.LAUNDRY_FEE.get();
        return has(p, 8) ? Math.min(base, 0.15) : base;
    }

    /** 세탁 시간: 다이아 VVIP 카드는 절반 */
    public static long laundryTicks(ServerPlayer p) {
        long t = CasinoConfig.LAUNDRY_TICKS.get();
        return has(p, 8) ? t / 2 : t;
    }

    /**
     * 손님 측(클라이언트 · 서버 둘 다)에서 쓰는 판정: 가방에 내 이름이 새겨진 minTier 이상 카드가 있나.
     * VIP 라운지 커튼이 이걸로 통과 여부를 정해서, 서버와 화면이 같은 답을 낸다.
     */
    public static boolean carriesCard(Player p, int minTier) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof BankCardItem c && c.tier >= minTier && p.getUUID().equals(BankCardItem.owner(s))) return true;
        }
        return false;
    }

    // ───────── 하루에 한 번 (서버 시계) ─────────
    public static void daily(MinecraftServer server, long day) {
        BankData d = BankData.get(server);
        CasinoState cs = CasinoState.get(server);
        // 등급 유지: 오래 베팅이 없으면 한 단계 내려간다
        int decay = CasinoConfig.TIER_DECAY_DAYS.get();
        if (decay > 0) {
            for (BankData.Account a : d.accounts.values()) {
                int t = a.tier();
                if (t <= 1) continue;
                long last = cs.lastBetDay.getOrDefault(a.owner, a.openedDay);
                if (day - last < decay) continue;
                a.totalBet = Tiers.NEED[t - 2];
                cs.lastBetDay.put(a.owner, day);
                d.setDirty();
                ServerPlayer p = server.getPlayerList().getPlayer(a.owner);
                if (p != null) {
                    p.sendSystemMessage(Component.literal("🎰 게임 " + decay + "일 동안 베팅이 없어 등급이 " + Tiers.NAME[t - 2] + "(으)로 내려갔어요")
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }
        // 주간 돌려받기: 게임 7일마다, 그 주 순손실의 일부를 계좌로
        if (cs.weekStartDay < 0) cs.weekStartDay = day;
        if (day - cs.weekStartDay >= 7) {
            cs.weekStartDay = day;
            for (var e : cs.weekLoss.entrySet()) {
                long loss = e.getValue();
                if (loss <= 0) continue;
                BankData.Account a = d.accounts.get(e.getKey());
                if (a == null) continue;
                int t = perkTier(server, a.owner);
                double rate = Tiers.CASHBACK[t - 1];
                long back = (long) Math.floor(loss * rate);
                if (back <= 0) continue;
                d.change(a, back, day, "VIP 돌려받기", Tiers.NAME[t - 1] + " " + (rate * 100) + "%");
                d.mint(day, back);
                ServerPlayer p = server.getPlayerList().getPlayer(a.owner);
                if (p != null) {
                    p.sendSystemMessage(Component.literal("💳 " + Tiers.NAME[t - 1] + " 돌려받기: 지난주 순손실 " + GameTime.fmt(loss) + "칩의 "
                            + (rate * 100) + "%, " + GameTime.fmt(back) + "칩이 계좌에 들어왔어요").withStyle(ChatFormatting.GOLD));
                }
            }
            cs.weekLoss.clear();
        }
        cs.setDirty();
    }
}
