package com.snolred.cobblecasino.registry;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.item.ChipItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CobbleCasino.MODID);

    public static final String[] CHIP_IDS = {"white_chip", "red_chip", "green_chip", "black_chip", "purple_chip", "gold_chip"};

    /** 깨끗한 칩 6종 (인덱스 = 단계, 0 흰 1 ~ 5 금 1,000) */
    public static final List<DeferredItem<ChipItem>> CHIPS = new ArrayList<>();
    /** 더러운 칩 6종 */
    public static final List<DeferredItem<ChipItem>> DIRTY_CHIPS = new ArrayList<>();
    /** 은행 카드 10종 (인덱스 = 등급 - 1) */
    public static final List<DeferredItem<BankCardItem>> CARDS = new ArrayList<>();

    static {
        for (int t = 0; t < CHIP_IDS.length; t++) {
            final int tier = t;
            Rarity r = t >= 5 ? Rarity.RARE : t >= 3 ? Rarity.UNCOMMON : Rarity.COMMON;
            CHIPS.add(ITEMS.registerItem(CHIP_IDS[t], p -> new ChipItem(p.stacksTo(64).rarity(r), tier, Chips.VALUES[tier], false)));
        }
        for (int t = 0; t < CHIP_IDS.length; t++) {
            final int tier = t;
            DIRTY_CHIPS.add(ITEMS.registerItem("dirty_" + CHIP_IDS[t], p -> new ChipItem(p.stacksTo(64), tier, Chips.VALUES[tier], true)));
        }
    }

    public static final DeferredItem<CheckItem> CHECK = ITEMS.registerItem("check", p -> new CheckItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));

    static {
        for (int t = 1; t <= 10; t++) {
            final int tier = t;
            Rarity r = t >= 9 ? Rarity.EPIC : t >= 6 ? Rarity.RARE : t >= 3 ? Rarity.UNCOMMON : Rarity.COMMON;
            CARDS.add(ITEMS.registerItem(Tiers.ID[t - 1] + "_card", p -> new BankCardItem(p.stacksTo(1).rarity(r).fireResistant(), tier)));
        }
    }

    public static final DeferredItem<BlockItem> EXCHANGE_COUNTER = ITEMS.registerSimpleBlockItem("exchange_counter", ModBlocks.EXCHANGE_COUNTER);
    public static final DeferredItem<BlockItem> BANK_COUNTER = ITEMS.registerSimpleBlockItem("bank_counter", ModBlocks.BANK_COUNTER);
    public static final DeferredItem<BlockItem> ATM = ITEMS.registerSimpleBlockItem("atm", ModBlocks.ATM);
    public static final DeferredItem<BlockItem> CHIP_VAULT = ITEMS.registerSimpleBlockItem("chip_vault", ModBlocks.CHIP_VAULT);
    public static final DeferredItem<BlockItem> LAUNDRY_COUNTER = ITEMS.registerSimpleBlockItem("laundry_counter", ModBlocks.LAUNDRY_COUNTER);
    public static final DeferredItem<BlockItem> CASINO_SEAL = ITEMS.registerSimpleBlockItem("casino_seal", ModBlocks.CASINO_SEAL);

    public static BankCardItem card(int tier) {
        return CARDS.get(Tiers.clamp(tier) - 1).get();
    }

    private ModItems() {}
}
