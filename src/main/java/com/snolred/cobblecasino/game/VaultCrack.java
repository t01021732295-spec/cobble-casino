package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.block.ChipVaultBlockEntity;
import com.snolred.cobblecasino.item.CheckItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * 금고 비밀번호 맞히기 (0.11.0).
 * 남의 칩 금고(또는 카지노 사장 금고)를 우클릭 → 500칩을 내고 서로 다른 숫자 4개 비밀번호를 6번 안에 맞힌다.
 * 힌트는 숫자야구: 스트라이크(숫자 · 자리 맞음) · 볼(숫자만 맞음).
 * - 플레이어 금고: 맞히면 금고 칩의 30% (최대 5만, 수표는 못 가져감)를 그대로 꺼내 온다. 틀리면 낸 500칩은 그 금고로 들어간다(주인 몫)
 * - 사장 금고: 맞히면 1만 칩(더러운 칩), 틀리면 500칩은 하우스 몫
 * 맞힌 뒤에는 비밀번호가 새로 바뀌고 주인에게 알림이 간다. 같은 금고는 한 사람이 3분에 한 번만 시도할 수 있다.
 */
public final class VaultCrack {
    private VaultCrack() {}

    public static final long COST = 500;
    public static final int TRIES = 6;
    public static final double SHARE = 0.30;
    public static final long MAX_STEAL = 50_000, HOUSE_PRIZE = 10_000, MIN_VALUE = 1_000;
    public static final long COOLDOWN_TICKS = 20L * 60 * 3;

    private static final Map<String, Long> LAST = new HashMap<>();

    public static String key(ServerPlayer sp, ChipVaultBlockEntity be) {
        return sp.getUUID() + "@" + be.getBlockPos().asLong();
    }

    /** 남은 대기 시간(초), 0이면 바로 가능 */
    public static int cooldown(ServerPlayer sp, ChipVaultBlockEntity be) {
        Long at = LAST.get(key(sp, be));
        if (at == null) return 0;
        long left = COOLDOWN_TICKS - (sp.level().getGameTime() - at);
        return left <= 0 ? 0 : (int) ((left + 19) / 20);
    }

    public static void used(ServerPlayer sp, ChipVaultBlockEntity be) {
        LAST.put(key(sp, be), sp.level().getGameTime());
    }

    public static long value(ChipVaultBlockEntity be) {
        Container c = be.items();
        return Chips.cleanIn(c) + Chips.dirtyIn(c);
    }

    /** 맞힐 때 가져갈 칩 */
    public static long prize(ChipVaultBlockEntity be) {
        if (be.house()) return HOUSE_PRIZE;
        return Math.min(MAX_STEAL, Math.round(value(be) * SHARE));
    }

    /** 숫자야구 판정: [스트라이크, 볼] */
    public static int[] judge(String code, String guess) {
        int s = 0, b = 0;
        for (int i = 0; i < 4; i++) {
            char c = guess.charAt(i);
            if (code.charAt(i) == c) s++;
            else if (code.indexOf(c) >= 0) b++;
        }
        return new int[]{s, b};
    }

    public static boolean validCode(String g) {
        if (g == null || g.length() != 4) return false;
        for (int i = 0; i < 4; i++) {
            char c = g.charAt(i);
            if (c < '0' || c > '9' || g.indexOf(c) != i) return false;
        }
        return true;
    }

    /** 금고에서 칩을 amount 만큼(넘칠 수 있음, 칩 한 개 단위) 꺼내 플레이어에게 준다. 실제로 꺼낸 양 */
    public static long steal(ServerPlayer sp, ChipVaultBlockEntity be, long amount) {
        Container c = be.items();
        long got = 0;
        // 큰 칩부터
        for (int tier = Chips.VALUES.length - 1; tier >= 0 && got < amount; tier--) {
            for (int i = 0; i < c.getContainerSize() && got < amount; i++) {
                ItemStack s = c.getItem(i);
                if (s.isEmpty() || s.getItem() instanceof CheckItem || !Chips.isChip(s)) continue;
                long v = Chips.value(s) / Math.max(1, s.getCount());
                if (v != Chips.VALUES[tier]) continue;
                int need = (int) Math.min(s.getCount(), Math.max(1, (amount - got + v - 1) / v));
                ItemStack taken = s.split(need);
                got += v * taken.getCount();
                Chips.giveStack(sp, taken);
            }
        }
        c.setChanged();
        be.setChanged();
        return got;
    }

    /** 실패한 500칩: 플레이어 금고면 그 금고 안으로 (더러운 칩) */
    public static void fee(ChipVaultBlockEntity be, long amount) {
        Container c = be.items();
        long[] n = Chips.breakdown(amount);
        for (int t = Chips.VALUES.length - 1; t >= 0; t--) {
            long left = n[t];
            while (left > 0) {
                int k = (int) Math.min(left, 64);
                ItemStack add = new ItemStack(Chips.item(t, true), k);
                left -= k;
                for (int i = 0; i < c.getContainerSize() && !add.isEmpty(); i++) {
                    ItemStack s = c.getItem(i);
                    if (s.isEmpty()) {
                        c.setItem(i, add);
                        add = ItemStack.EMPTY;
                    } else if (ItemStack.isSameItemSameComponents(s, add) && s.getCount() < s.getMaxStackSize()) {
                        int m = Math.min(add.getCount(), s.getMaxStackSize() - s.getCount());
                        s.grow(m);
                        add.shrink(m);
                    }
                }
            }
        }
        c.setChanged();
        be.setChanged();
    }

    public static void notifyOwner(ServerPlayer thief, ChipVaultBlockEntity be, long stolen) {
        if (be.owner() == null) return;
        ServerPlayer o = thief.level().getServer().getPlayerList().getPlayer(be.owner());
        if (o != null) {
            o.sendSystemMessage(Component.literal("🚨 " + thief.getName().getString() + " 님이 내 칩 금고 비밀번호를 맞히고 " + String.format("%,d", stolen)
                    + "칩을 털어 갔어요! 비밀번호는 새로 바뀌었어요 (금고를 열면 확인 · 변경)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
    }
}
