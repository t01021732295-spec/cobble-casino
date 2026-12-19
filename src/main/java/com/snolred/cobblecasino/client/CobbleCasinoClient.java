package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.item.ChipItem;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(value = CobbleCasino.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = CobbleCasino.MODID, value = Dist.CLIENT)
public class CobbleCasinoClient {
    public CobbleCasinoClient() {}

    @SubscribeEvent
    static void onMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.EXCHANGE.get(), ExchangeScreen::new);
        event.register(ModMenus.BANK.get(), BankScreen::new);
        event.register(ModMenus.ATM.get(), AtmScreen::new);
        event.register(ModMenus.VAULT.get(), VaultScreen::new);
        event.register(ModMenus.LAUNDRY.get(), LaundryScreen::new);
        event.register(ModMenus.SLOT.get(), SlotScreen::new);
        event.register(ModMenus.ROULETTE.get(), RouletteScreen::new);
        event.register(ModMenus.PRIZE.get(), PrizeScreen::new);
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack s = event.getItemStack();
        List<Component> tip = event.getToolTip();
        if (s.getItem() instanceof ChipItem c) {
            long total = c.value * s.getCount();
            tip.add(1, Component.literal("1개 = " + String.format("%,d", c.value) + "칩" + (s.getCount() > 1 ? " · 이 묶음 " + String.format("%,d", total) + "칩" : ""))
                    .withStyle(ChatFormatting.GOLD));
            if (c.dirty) {
                tip.add(2, Component.literal("더러운 칩: 다시 베팅만 가능. 세탁소에 맡기면 깨끗해져요").withStyle(ChatFormatting.DARK_RED));
            }
        } else if (s.getItem() instanceof CheckItem) {
            tip.add(1, Component.literal(String.format("%,d", CheckItem.amount(s)) + "칩 · " + CheckItem.serialText(CheckItem.serial(s))).withStyle(ChatFormatting.GOLD));
            tip.add(2, Component.literal("발행: " + CheckItem.issuer(s) + " · 은행 창구나 ATM에 넣으면 입금").withStyle(ChatFormatting.GRAY));
        } else if (s.getItem() instanceof BankCardItem card) {
            String no = BankCardItem.number(s);
            tip.add(1, Component.literal(Tiers.CARD[card.tier - 1]).withStyle(ChatFormatting.GREEN));
            tip.add(2, Component.literal(no.isEmpty() ? "발급되지 않은 카드" : BankCardItem.pretty(no)).withStyle(ChatFormatting.WHITE));
            if (!no.isEmpty()) tip.add(3, Component.literal("주인: " + BankCardItem.ownerName(s) + " · 주인만 ATM에서 쓸 수 있어요").withStyle(ChatFormatting.GRAY));
        }
    }
}
