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

    // ───────── 1단계: 게임 블록 ─────────
    public static final DeferredItem<BlockItem> SLOT_MACHINE = ITEMS.registerSimpleBlockItem("slot_machine", ModBlocks.SLOT_MACHINE);
    public static final DeferredItem<BlockItem> ROULETTE_TABLE = ITEMS.registerSimpleBlockItem("roulette_table", ModBlocks.ROULETTE_TABLE);
    public static final DeferredItem<BlockItem> PRIZE_SHELF = ITEMS.registerSimpleBlockItem("prize_shelf", ModBlocks.PRIZE_SHELF);

    // ───────── 1단계: 경품 ─────────
    public static final DeferredItem<BlockItem> NEON_SIGN = ITEMS.registerSimpleBlockItem("neon_sign", ModBlocks.NEON_SIGN);
    public static final DeferredItem<BlockItem> CHIP_TILE = ITEMS.registerSimpleBlockItem("chip_tile", ModBlocks.CHIP_TILE);
    public static final DeferredItem<BlockItem> MINI_SLOT = ITEMS.registerSimpleBlockItem("mini_slot", ModBlocks.MINI_SLOT);
    public static final DeferredItem<BlockItem> GOLD_STOOL = ITEMS.registerSimpleBlockItem("gold_stool", ModBlocks.GOLD_STOOL);
    public static final DeferredItem<BlockItem> CHANDELIER = ITEMS.registerSimpleBlockItem("chandelier", ModBlocks.CHANDELIER);
    public static final DeferredItem<BlockItem> RABBIT_STATUE = ITEMS.registerSimpleBlockItem("rabbit_statue", ModBlocks.RABBIT_STATUE,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<com.snolred.cobblecasino.item.CasinoMapItem> CASINO_MAP = ITEMS.registerItem("casino_map",
            p -> new com.snolred.cobblecasino.item.CasinoMapItem(p.stacksTo(1)));
    /** 0.13.0 엔드리스 챌린지 기록지 */
    public static final DeferredItem<com.snolred.cobblecasino.item.ChallengeSheetItem> CHALLENGE_SHEET = ITEMS.registerItem("challenge_sheet",
            p -> new com.snolred.cobblecasino.item.ChallengeSheetItem(p.stacksTo(1)));
    /** 들고 있으면 행운 I (낚시 보물 확률이 조금 오름). 효과는 event.PrizeEffects */
    public static final DeferredItem<net.minecraft.world.item.Item> LUCKY_RABBIT_FOOT = ITEMS.registerSimpleItem("lucky_rabbit_foot",
            p -> p.stacksTo(1).rarity(Rarity.RARE));

    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> COSMETIC_REPAIR =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, CobbleCasino.id("cosmetic_repair"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> CASINO_ASSET =
            net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, CobbleCasino.id("casino"));
    /** 꾸미기 장비: 방어력 1, 부서지지 않음 */
    public static final net.minecraft.world.item.equipment.ArmorMaterial COSMETIC = new net.minecraft.world.item.equipment.ArmorMaterial(100,
            cosmeticDefense(), 15, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GOLD, 0.0F, 0.0F, COSMETIC_REPAIR, CASINO_ASSET);

    private static java.util.EnumMap<net.minecraft.world.item.equipment.ArmorType, Integer> cosmeticDefense() {
        java.util.EnumMap<net.minecraft.world.item.equipment.ArmorType, Integer> m = new java.util.EnumMap<>(net.minecraft.world.item.equipment.ArmorType.class);
        for (var t : net.minecraft.world.item.equipment.ArmorType.values()) m.put(t, 1);
        return m;
    }

    /** 입으면 분홍 네온 불꽃이 따라다님 */
    public static final DeferredItem<net.minecraft.world.item.Item> NEON_JACKET = ITEMS.registerItem("neon_jacket",
            p -> new net.minecraft.world.item.Item(p.humanoidArmor(COSMETIC, net.minecraft.world.item.equipment.ArmorType.CHESTPLATE)
                    .rarity(Rarity.EPIC).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE)));
    public static final DeferredItem<net.minecraft.world.item.Item> GOLD_PARTY_HAT = ITEMS.registerItem("gold_party_hat",
            p -> new net.minecraft.world.item.Item(p.humanoidArmor(COSMETIC, net.minecraft.world.item.equipment.ArmorType.HELMET)
                    .rarity(Rarity.RARE).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE)));

    // ───────── 2단계: 블록 ─────────
    public static final DeferredItem<BlockItem> CARD_TABLE = ITEMS.registerSimpleBlockItem("card_table", ModBlocks.CARD_TABLE);
    public static final DeferredItem<BlockItem> DICE_TABLE = ITEMS.registerSimpleBlockItem("dice_table", ModBlocks.DICE_TABLE);
    public static final DeferredItem<BlockItem> JACKPOT_BOARD = ITEMS.registerSimpleBlockItem("jackpot_board", ModBlocks.JACKPOT_BOARD);
    public static final DeferredItem<BlockItem> COIN_DUEL = ITEMS.registerSimpleBlockItem("coin_duel", ModBlocks.COIN_DUEL);
    public static final DeferredItem<BlockItem> VAULT_DOOR = ITEMS.registerSimpleBlockItem("vault_door", ModBlocks.VAULT_DOOR, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<BlockItem> LOAN_SHARK_DESK = ITEMS.registerSimpleBlockItem("loan_shark_desk", ModBlocks.LOAN_SHARK_DESK);
    public static final DeferredItem<BlockItem> BLACK_MARKET = ITEMS.registerSimpleBlockItem("black_market", ModBlocks.BLACK_MARKET);
    public static final DeferredItem<BlockItem> VIP_CURTAIN = ITEMS.registerSimpleBlockItem("vip_curtain", ModBlocks.VIP_CURTAIN, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> VVIP_CURTAIN = ITEMS.registerSimpleBlockItem("vvip_curtain", ModBlocks.VVIP_CURTAIN, p -> p.rarity(Rarity.RARE));

    // ───────── 0.6.0: 남은 게임 ─────────
    public static final DeferredItem<BlockItem> CRASH_LAUNCHER = ITEMS.registerSimpleBlockItem("crash_launcher", ModBlocks.CRASH_LAUNCHER);
    public static final DeferredItem<BlockItem> RACE_GATE = ITEMS.registerSimpleBlockItem("race_gate", ModBlocks.RACE_GATE);
    public static final DeferredItem<BlockItem> ARENA_CAGE = ITEMS.registerSimpleBlockItem("arena_cage", ModBlocks.ARENA_CAGE);
    public static final DeferredItem<BlockItem> LOTTO_MACHINE = ITEMS.registerSimpleBlockItem("lotto_machine", ModBlocks.LOTTO_MACHINE);
    public static final DeferredItem<BlockItem> GACHA_MACHINE = ITEMS.registerSimpleBlockItem("gacha_machine", ModBlocks.GACHA_MACHINE);
    public static final DeferredItem<BlockItem> ORE_CRATE = ITEMS.registerSimpleBlockItem("ore_crate", ModBlocks.ORE_CRATE);
    public static final DeferredItem<BlockItem> MYSTERY_ORE = ITEMS.registerSimpleBlockItem("mystery_ore", ModBlocks.MYSTERY_ORE, p -> p.rarity(Rarity.UNCOMMON));

    // ───────── 2단계: 뒷골목 무기 ─────────
    public static final net.minecraft.world.item.ToolMaterial BAT_MATERIAL = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL, 400, 2.0F, 0.0F, 15, net.minecraft.tags.ItemTags.PLANKS);
    public static final net.minecraft.world.item.ToolMaterial WAR_MATERIAL = new net.minecraft.world.item.ToolMaterial(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL, 600, 2.0F, 0.0F, 14, COSMETIC_REPAIR);
    /** 빠따: 공격력 5, 공격 속도 1.2 (넉백 II · 홈런은 event.WeaponEvents) */
    public static final DeferredItem<net.minecraft.world.item.Item> BAT = ITEMS.registerItem("bat",
            p -> new net.minecraft.world.item.Item(p.sword(BAT_MATERIAL, 4.0F, -2.8F)));
    public static final DeferredItem<net.minecraft.world.item.Item> NAILED_BAT = ITEMS.registerItem("nailed_bat",
            p -> new net.minecraft.world.item.Item(p.sword(BAT_MATERIAL, 5.0F, -2.8F).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<com.snolred.cobblecasino.item.WarAxeItem> WAR_AXE = ITEMS.registerItem("war_axe",
            p -> new com.snolred.cobblecasino.item.WarAxeItem(p.axe(WAR_MATERIAL, 7.0F, -3.0F).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<com.snolred.cobblecasino.item.PistolItem> PISTOL = ITEMS.registerItem("pistol",
            p -> new com.snolred.cobblecasino.item.PistolItem(p.stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<net.minecraft.world.item.Item> BULLET = ITEMS.registerSimpleItem("bullet", p -> p.stacksTo(64));

    // ───────── 0.8.0 ─────────
    public static final DeferredItem<BlockItem> BACCARAT_TABLE = ITEMS.registerSimpleBlockItem("baccarat_table", ModBlocks.BACCARAT_TABLE);
    public static final DeferredItem<BlockItem> DRAGON_TIGER_TABLE = ITEMS.registerSimpleBlockItem("dragon_tiger_table", ModBlocks.DRAGON_TIGER_TABLE);
    public static final DeferredItem<BlockItem> BIG_WHEEL = ITEMS.registerSimpleBlockItem("big_wheel", ModBlocks.BIG_WHEEL);
    public static final DeferredItem<BlockItem> DRINK_MACHINE = ITEMS.registerSimpleBlockItem("drink_machine", ModBlocks.DRINK_MACHINE);
    public static final DeferredItem<BlockItem> COFFEE_MACHINE = ITEMS.registerSimpleBlockItem("coffee_machine", ModBlocks.COFFEE_MACHINE);
    public static final DeferredItem<BlockItem> BAR_COUNTER = ITEMS.registerSimpleBlockItem("bar_counter", ModBlocks.BAR_COUNTER);
    public static final DeferredItem<BlockItem> GIANT_ROULETTE_HUB = ITEMS.registerSimpleBlockItem("giant_roulette_hub", ModBlocks.GIANT_ROULETTE_HUB);
    public static final DeferredItem<BlockItem> GIANT_ROULETTE_SEAT = ITEMS.registerSimpleBlockItem("giant_roulette_seat", ModBlocks.GIANT_ROULETTE_SEAT);
    public static final DeferredItem<BlockItem> HILO_TABLE = ITEMS.registerSimpleBlockItem("hilo_table", ModBlocks.HILO_TABLE);
    public static final DeferredItem<BlockItem> ENDLESS_TOWER = ITEMS.registerSimpleBlockItem("endless_tower", ModBlocks.ENDLESS_TOWER);
    public static final DeferredItem<BlockItem> DOUBLE_TABLE = ITEMS.registerSimpleBlockItem("double_table", ModBlocks.DOUBLE_TABLE);
    public static final DeferredItem<BlockItem> SECRET_SHELF = ITEMS.registerSimpleBlockItem("secret_shelf", ModBlocks.SECRET_SHELF);
    public static final DeferredItem<BlockItem> HALL_OF_FAME = ITEMS.registerSimpleBlockItem("hall_of_fame", ModBlocks.HALL_OF_FAME);
    public static final DeferredItem<BlockItem> CASINO_OFFICE = ITEMS.registerSimpleBlockItem("casino_office", ModBlocks.CASINO_OFFICE, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> HIGHROLLER_CURTAIN = ITEMS.registerSimpleBlockItem("highroller_curtain", ModBlocks.HIGHROLLER_CURTAIN, p -> p.rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> VELVET_ROPE = ITEMS.registerSimpleBlockItem("velvet_rope", ModBlocks.VELVET_ROPE);
    public static final DeferredItem<BlockItem> POTTED_PALM = ITEMS.registerSimpleBlockItem("potted_palm", ModBlocks.POTTED_PALM);
    public static final DeferredItem<BlockItem> SECURITY_CAMERA = ITEMS.registerSimpleBlockItem("security_camera", ModBlocks.SECURITY_CAMERA);
    public static final DeferredItem<BlockItem> CHIP_STACK = ITEMS.registerSimpleBlockItem("chip_stack", ModBlocks.CHIP_STACK);
    public static final DeferredItem<BlockItem> COCKTAIL_TABLE = ITEMS.registerSimpleBlockItem("cocktail_table", ModBlocks.COCKTAIL_TABLE);
    public static final DeferredItem<BlockItem> GRAND_PIANO = ITEMS.registerSimpleBlockItem("grand_piano", ModBlocks.GRAND_PIANO);
    public static final DeferredItem<BlockItem> STAGE_LIGHT = ITEMS.registerSimpleBlockItem("stage_light", ModBlocks.STAGE_LIGHT);
    public static final DeferredItem<BlockItem> CHAMPAGNE_TOWER = ITEMS.registerSimpleBlockItem("champagne_tower", ModBlocks.CHAMPAGNE_TOWER);
    public static final DeferredItem<BlockItem> BLACK_DIAMOND_TROPHY = ITEMS.registerSimpleBlockItem("black_diamond_trophy", ModBlocks.BLACK_DIAMOND_TROPHY,
            p -> p.rarity(Rarity.EPIC));

    /** 음료 13종 (game.Drinks) */
    public static final java.util.Map<String, DeferredItem<net.minecraft.world.item.Item>> DRINKS = new java.util.LinkedHashMap<>();

    static {
        for (com.snolred.cobblecasino.game.Drinks.Drink d : com.snolred.cobblecasino.game.Drinks.ALL) {
            DRINKS.put(d.id(), ITEMS.registerItem(d.id(), p -> {
                var c = net.minecraft.world.item.component.Consumables.defaultDrink();
                for (var fx : d.fx()) c.onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(fx.make()));
                var props = p.stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible().build(),
                        c.build());
                if (d.minTier() >= 7) props = props.rarity(Rarity.EPIC);
                else if (d.minTier() >= 4) props = props.rarity(Rarity.RARE);
                else if (d.shop() == com.snolred.cobblecasino.game.Drinks.BAR) props = props.rarity(Rarity.UNCOMMON);
                if (d.glass()) props = props.usingConvertsTo(net.minecraft.world.item.Items.GLASS_BOTTLE);
                return new net.minecraft.world.item.Item(props);
            }));
        }
    }

    /** 딜러 로제 초상 (게임 화면 전용, 크리에이티브 탭에는 안 나옴) */
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_IDLE = ITEMS.registerSimpleItem("rose_idle", p -> p.stacksTo(1));
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_HAPPY = ITEMS.registerSimpleItem("rose_happy", p -> p.stacksTo(1));
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_DEAL = ITEMS.registerSimpleItem("rose_deal", p -> p.stacksTo(1));
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_SMUG = ITEMS.registerSimpleItem("rose_smug", p -> p.stacksTo(1));
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_SULK = ITEMS.registerSimpleItem("rose_sulk", p -> p.stacksTo(1));
    public static final DeferredItem<net.minecraft.world.item.Item> ROSE_SHOCK = ITEMS.registerSimpleItem("rose_shock", p -> p.stacksTo(1));

    public static boolean hidden(net.minecraft.world.item.Item it) {
        return it == ROSE_IDLE.get() || it == ROSE_HAPPY.get() || it == ROSE_DEAL.get() || it == ROSE_SMUG.get() || it == ROSE_SULK.get() || it == ROSE_SHOCK.get();
    }

    public static BankCardItem card(int tier) {
        return CARDS.get(Tiers.clamp(tier) - 1).get();
    }

    private ModItems() {}
}
