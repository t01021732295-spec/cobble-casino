package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.CasinoConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 환전소 환율. 자원 4종(철·금·에메랄드·다이아)만 칩으로 바뀐다.
 * 서버 전체에서 64개 팔릴 때마다 −2%, 게임 하루마다 +5% 회복, 최저 50%.
 */
public final class Rates {
    private Rates() {}

    public static final String[] KEYS = {"iron", "gold", "emerald", "diamond"};
    public static final String[] NAMES = {"철 주괴", "금 주괴", "에메랄드", "다이아몬드"};

    public static Item item(int k) {
        return switch (k) {
            case 0 -> Items.IRON_INGOT;
            case 1 -> Items.GOLD_INGOT;
            case 2 -> Items.EMERALD;
            default -> Items.DIAMOND;
        };
    }

    /** 이 아이템이 몇 번 자원인지 (-1 = 환전 불가) */
    public static int index(ItemStack s) {
        for (int k = 0; k < KEYS.length; k++) if (s.is(item(k))) return k;
        return -1;
    }

    public static int base(int k) {
        return switch (k) {
            case 0 -> CasinoConfig.RATE_IRON.get();
            case 1 -> CasinoConfig.RATE_GOLD.get();
            case 2 -> CasinoConfig.RATE_EMERALD.get();
            default -> CasinoConfig.RATE_DIAMOND.get();
        };
    }

    /** 날이 바뀌었으면 회복을 반영 */
    public static void refresh(MinecraftServer server) {
        BankData d = BankData.get(server);
        long today = GameTime.day(server);
        if (d.rateDay == today) return;
        long days = d.rateDay < 0 ? 0 : Math.max(0, today - d.rateDay);
        if (days > 0) {
            double rec = CasinoConfig.RECOVER.get() * days;
            for (String k : KEYS) d.rateMul.put(k, Math.min(1.0, mul(d, k) + rec));
        }
        d.rateDay = today;
        d.setDirty();
    }

    public static double mul(BankData d, String key) {
        return d.rateMul.getOrDefault(key, 1.0);
    }

    /** 한 개당 칩 (소수) */
    public static double price(BankData d, int k) {
        return base(k) * mul(d, KEYS[k]);
    }

    /** n개 팔렸다: 64개마다 환율을 내린다 */
    public static void sold(BankData d, int k, int n) {
        String key = KEYS[k];
        int every = CasinoConfig.DROP_EVERY.get();
        int c = d.soldCount.getOrDefault(key, 0) + n;
        double m = mul(d, key);
        while (c >= every) {
            c -= every;
            m = Math.max(CasinoConfig.MIN_RATE.get(), m - CasinoConfig.DROP_STEP.get());
        }
        d.soldCount.put(key, c);
        d.rateMul.put(key, m);
        d.setDirty();
    }
}
