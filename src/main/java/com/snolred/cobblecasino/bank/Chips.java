package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.item.ChipItem;
import com.snolred.cobblecasino.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 칩 세기 · 주기 · 거슬러 주기 */
public final class Chips {
    private Chips() {}

    public static final long[] VALUES = {1, 5, 25, 100, 500, 1000};
    public static final String[] NAMES = {"흰 칩", "빨간 칩", "초록 칩", "검은 칩", "보라 칩", "금 칩"};

    public static boolean isChip(ItemStack s) {
        return s.getItem() instanceof ChipItem;
    }

    public static boolean isClean(ItemStack s) {
        return s.getItem() instanceof ChipItem c && !c.dirty;
    }

    public static boolean isDirty(ItemStack s) {
        return s.getItem() instanceof ChipItem c && c.dirty;
    }

    public static boolean isCheck(ItemStack s) {
        return s.getItem() instanceof CheckItem;
    }

    /** 칩 한 묶음의 값 (칩이 아니면 0) */
    public static long value(ItemStack s) {
        return s.getItem() instanceof ChipItem c ? c.value * s.getCount() : 0L;
    }

    public static long cleanIn(Container c) {
        long v = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (isClean(c.getItem(i))) v += value(c.getItem(i));
        return v;
    }

    public static long dirtyIn(Container c) {
        long v = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (isDirty(c.getItem(i))) v += value(c.getItem(i));
        return v;
    }

    public static long cleanOn(Player p) {
        return cleanIn(p.getInventory());
    }

    public static long dirtyOn(Player p) {
        return dirtyIn(p.getInventory());
    }

    public static Item item(int tier, boolean dirty) {
        return (dirty ? ModItems.DIRTY_CHIPS : ModItems.CHIPS).get(tier).get();
    }

    /** 큰 단위부터 섞어서: [금, 보라, 검은, 초록, 빨간, 흰] 개수 (인덱스 = 칩 단계) */
    public static long[] breakdown(long amount) {
        long[] n = new long[VALUES.length];
        long left = Math.max(0, amount);
        for (int t = VALUES.length - 1; t >= 0; t--) {
            n[t] = left / VALUES[t];
            left -= n[t] * VALUES[t];
        }
        return n;
    }

    public static String describe(long amount) {
        long[] n = breakdown(amount);
        StringBuilder sb = new StringBuilder();
        for (int t = VALUES.length - 1; t >= 0; t--) {
            if (n[t] == 0) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(NAMES[t]).append(' ').append(n[t]).append('개');
        }
        return sb.length() == 0 ? "없음" : sb.toString();
    }

    /** 칩을 가방에 넣어 준다 (자리가 없으면 발밑에) */
    public static void give(Player p, long amount, boolean dirty) {
        long[] n = breakdown(amount);
        for (int t = VALUES.length - 1; t >= 0; t--) {
            long left = n[t];
            Item item = item(t, dirty);
            while (left > 0) {
                int c = (int) Math.min(left, item.getDefaultMaxStackSize());
                left -= c;
                giveStack(p, new ItemStack(item, c));
            }
        }
        if (p instanceof ServerPlayer sp) sp.inventoryMenu.broadcastChanges();
    }

    public static void giveStack(Player p, ItemStack s) {
        if (!p.getInventory().add(s) && !s.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), s);
        }
    }

    /** 가방에서 깨끗한(또는 더러운) 칩으로 amount 만큼 가져간다. 큰 칩을 깨면 거스름돈을 돌려준다. 모자라면 아무것도 안 하고 false */
    public static boolean take(Player p, long amount, boolean dirty) {
        if (amount <= 0) return true;
        var inv = p.getInventory();
        long have = dirty ? dirtyOn(p) : cleanOn(p);
        if (have < amount) return false;
        long taken = 0;
        // 작은 칩부터 쓰고, 그래도 모자라면 큰 칩을 깬다
        for (int t = 0; t < VALUES.length && taken < amount; t++) {
            for (int i = 0; i < inv.getContainerSize() && taken < amount; i++) {
                ItemStack s = inv.getItem(i);
                if (!(s.getItem() instanceof ChipItem c) || c.dirty != dirty || c.tier != t) continue;
                long need = amount - taken;
                long use = Math.min(s.getCount(), (need + c.value - 1) / c.value);
                s.shrink((int) use);
                taken += use * c.value;
            }
        }
        inv.setChanged();
        if (taken > amount) give(p, taken - amount, dirty);
        return true;
    }

    /** 칸 묶음 안의 칩을 큰 단위로 정리 (수표·기타는 그대로) */
    public static void tidy(Container c) {
        long clean = 0, dirty = 0;
        java.util.List<ItemStack> others = new java.util.ArrayList<>();
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) continue;
            if (isClean(s)) clean += value(s);
            else if (isDirty(s)) dirty += value(s);
            else others.add(s.copy());
            c.setItem(i, ItemStack.EMPTY);
        }
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (boolean d : new boolean[]{false, true}) {
            long[] n = breakdown(d ? dirty : clean);
            for (int t = VALUES.length - 1; t >= 0; t--) {
                long left = n[t];
                Item item = item(t, d);
                while (left > 0) {
                    int k = (int) Math.min(left, item.getDefaultMaxStackSize());
                    left -= k;
                    out.add(new ItemStack(item, k));
                }
            }
        }
        out.addAll(others);
        int slot = 0;
        for (ItemStack s : out) {
            if (slot >= c.getContainerSize()) break;
            c.setItem(slot++, s);
        }
        c.setChanged();
    }
}
