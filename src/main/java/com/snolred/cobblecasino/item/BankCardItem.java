package com.snolred.cobblecasino.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * 코블 은행 카드. 카드마다 서버에서 하나뿐인 16자리 번호가 있고, 주인만 ATM에서 쓸 수 있다.
 * 등급(1 그린 ~ 10 블랙 다이아몬드)마다 아이템이 따로 있다.
 */
public class BankCardItem extends Item {
    public static final String NUMBER = "cc_card_no", OWNER = "cc_card_owner", OWNER_NAME = "cc_card_name";
    public final int tier;

    public BankCardItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    public static ItemStack create(Item item, String number, java.util.UUID owner, String ownerName) {
        ItemStack s = new ItemStack(item);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> {
            t.putString(NUMBER, number);
            t.putString(OWNER, owner.toString());
            t.putString(OWNER_NAME, ownerName);
        });
        return s;
    }

    public static String number(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(NUMBER, "");
    }

    public static String ownerName(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(OWNER_NAME, "?");
    }

    public static java.util.UUID owner(ItemStack s) {
        String v = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(OWNER, "");
        try {
            return java.util.UUID.fromString(v);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 라임 카드(2등급)부터: 카드를 들고 우클릭하면 어디서든 잔액 확인 */
    @Override
    public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                                                     net.minecraft.world.InteractionHand hand) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer sp)) return net.minecraft.world.InteractionResult.SUCCESS;
        ItemStack s = player.getItemInHand(hand);
        if (tier < 2) {
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("💳 잔액 확인은 라임 카드부터 돼요. ATM이나 /bank balance 를 쓰세요"));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (!sp.getUUID().equals(owner(s))) {
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("💳 내 카드가 아니에요"));
            return net.minecraft.world.InteractionResult.FAIL;
        }
        var d = com.snolred.cobblecasino.bank.BankData.get(sp.level().getServer());
        d.account(sp.getUUID()).ifPresent(a -> sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("💳 " + a.no + " · 잔액 "
                + String.format("%,d", a.balance) + "칩 · " + com.snolred.cobblecasino.bank.Tiers.NAME[a.tier() - 1])
                .withStyle(net.minecraft.ChatFormatting.GREEN)));
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    /** 1234 5678 9012 3456 */
    public static String pretty(String no) {
        if (no.length() != 16) return no;
        return no.substring(0, 4) + " " + no.substring(4, 8) + " " + no.substring(8, 12) + " " + no.substring(12);
    }
}
