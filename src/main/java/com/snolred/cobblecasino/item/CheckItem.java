package com.snolred.cobblecasino.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** 수표: 은행 계좌 잔액으로 발행. 금액 · 일련번호 · 발행자가 적혀 있고, 은행에서 지급을 멈출 수 있다. */
public class CheckItem extends Item {
    public static final String SERIAL = "cc_check_serial", AMOUNT = "cc_check_amount", ISSUER = "cc_check_issuer";

    public CheckItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(Item item, long serial, long amount, String issuerName) {
        ItemStack s = new ItemStack(item);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> {
            t.putLong(SERIAL, serial);
            t.putLong(AMOUNT, amount);
            t.putString(ISSUER, issuerName);
        });
        return s;
    }

    public static long serial(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr(SERIAL, -1L);
    }

    public static long amount(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr(AMOUNT, 0L);
    }

    public static String issuer(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(ISSUER, "?");
    }

    /** 일련번호 표시: CB-000123 */
    public static String serialText(long serial) {
        return String.format("CB-%06d", Math.max(0, serial));
    }

}
