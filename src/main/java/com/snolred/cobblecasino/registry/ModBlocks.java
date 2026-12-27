package com.snolred.cobblecasino.registry;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.block.CasinoSealBlock;
import com.snolred.cobblecasino.block.ChipVaultBlock;
import com.snolred.cobblecasino.block.ServiceBlock;
import com.snolred.cobblecasino.block.TwoPartBlock;
import com.snolred.cobblecasino.menu.AtmMenu;
import com.snolred.cobblecasino.menu.BankMenu;
import com.snolred.cobblecasino.menu.ExchangeMenu;
import com.snolred.cobblecasino.menu.LaundryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 0단계 블록 6종 + 1단계 게임 블록 3종(곡괭이로만 캐지고 폭발에 안 부서짐) + 경품 장식 6종. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CobbleCasino.MODID);

    private static BlockBehaviour.Properties sturdy(net.minecraft.world.level.block.Block base) {
        return BlockBehaviour.Properties.ofFullCopy(base).strength(3.5F, 3_600_000.0F).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<ServiceBlock> EXCHANGE_COUNTER = BLOCKS.registerBlock("exchange_counter",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.entity.StaffEntity.wrap(false, ExchangeMenu::open)), () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> BANK_COUNTER = BLOCKS.registerBlock("bank_counter",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.entity.StaffEntity.wrap(true, BankMenu::open), false), () -> sturdy(Blocks.STONE_BRICKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> ATM = BLOCKS.registerBlock("atm",
            p -> new TwoPartBlock(p, AtmMenu::open, true), () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<ChipVaultBlock> CHIP_VAULT = BLOCKS.registerBlock("chip_vault",
            ChipVaultBlock::new, () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<ServiceBlock> LAUNDRY_COUNTER = BLOCKS.registerBlock("laundry_counter",
            p -> new ServiceBlock(p, LaundryMenu::open), () -> sturdy(Blocks.DEEPSLATE_BRICKS).noOcclusion());
    public static final DeferredBlock<CasinoSealBlock> CASINO_SEAL = BLOCKS.registerBlock("casino_seal",
            CasinoSealBlock::new, () -> sturdy(Blocks.GOLD_BLOCK).lightLevel(s -> 12));

    // ───────── 1단계: 게임 블록 ─────────
    public static final DeferredBlock<TwoPartBlock> SLOT_MACHINE = BLOCKS.registerBlock("slot_machine",
            p -> new com.snolred.cobblecasino.block.SpinTwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.SlotMenu::open), true),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 9));
    public static final DeferredBlock<com.snolred.cobblecasino.block.QuadBlock> ROULETTE_TABLE = BLOCKS.registerBlock("roulette_table",
            p -> new com.snolred.cobblecasino.block.SpinQuadBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.RouletteMenu::open),
                    net.minecraft.world.level.block.Block.box(0, 0, 0, 16, 14, 16)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> PRIZE_SHELF = BLOCKS.registerBlock("prize_shelf",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.PrizeMenu::open), false),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 7));

    // ───────── 1단계: 경품 장식 (손으로도 캐짐) ─────────
    private static BlockBehaviour.Properties deco(net.minecraft.world.level.block.Block base) {
        return BlockBehaviour.Properties.ofFullCopy(base).strength(1.5F, 6.0F);
    }

    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> NEON_SIGN = BLOCKS.registerBlock("neon_sign",
            com.snolred.cobblecasino.block.DecoBlock::new, () -> deco(Blocks.GLASS).lightLevel(s -> 15));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> CHIP_TILE = BLOCKS.registerBlock("chip_tile",
            net.minecraft.world.level.block.Block::new, () -> deco(Blocks.POLISHED_DIORITE));
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> MINI_SLOT = BLOCKS.registerBlock("mini_slot",
            com.snolred.cobblecasino.block.DecoBlock::new, () -> deco(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 7));
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> GOLD_STOOL = BLOCKS.registerBlock("gold_stool",
            p -> new com.snolred.cobblecasino.block.DecoBlock(p, net.minecraft.world.level.block.Block.box(3, 0, 3, 13, 11, 13)),
            () -> deco(Blocks.GOLD_BLOCK).noOcclusion());
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> CHANDELIER = BLOCKS.registerBlock("chandelier",
            p -> new com.snolred.cobblecasino.block.DecoBlock(p, net.minecraft.world.level.block.Block.box(2, 4, 2, 14, 16, 14)),
            () -> deco(Blocks.GOLD_BLOCK).noOcclusion().lightLevel(s -> 15));
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> RABBIT_STATUE = BLOCKS.registerBlock("rabbit_statue",
            p -> new com.snolred.cobblecasino.block.DecoBlock(p, net.minecraft.world.level.block.Block.box(3, 0, 3, 13, 16, 13)),
            () -> deco(Blocks.QUARTZ_BLOCK).noOcclusion());

    // ───────── 2단계: 테이블 · 뒷골목 · VIP ─────────
    public static final DeferredBlock<TwoPartBlock> CARD_TABLE = BLOCKS.registerBlock("card_table",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.CardTables::open), false),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> DICE_TABLE = BLOCKS.registerBlock("dice_table",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.DiceMenu::open), false),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<ServiceBlock> COIN_DUEL = BLOCKS.registerBlock("coin_duel",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.CoinDuelMenu::open)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<com.snolred.cobblecasino.block.BigBlock> VAULT_DOOR = BLOCKS.registerBlock("vault_door",
            p -> new com.snolred.cobblecasino.block.BigBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.VaultDoorMenu::open)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<ServiceBlock> JACKPOT_BOARD = BLOCKS.registerBlock("jackpot_board",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.JackpotBoard::show), () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 12));
    public static final DeferredBlock<ServiceBlock> LOAN_SHARK_DESK = BLOCKS.registerBlock("loan_shark_desk",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.menu.LoanSharkMenu::open), () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<ServiceBlock> BLACK_MARKET = BLOCKS.registerBlock("black_market",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.menu.ArmsMenu::open), () -> sturdy(Blocks.DEEPSLATE_BRICKS).noOcclusion());
    public static final DeferredBlock<com.snolred.cobblecasino.block.VipCurtainBlock> VIP_CURTAIN = BLOCKS.registerBlock("vip_curtain",
            p -> new com.snolred.cobblecasino.block.VipCurtainBlock(p, 4), () -> curtain());
    public static final DeferredBlock<com.snolred.cobblecasino.block.VipCurtainBlock> VVIP_CURTAIN = BLOCKS.registerBlock("vvip_curtain",
            p -> new com.snolred.cobblecasino.block.VipCurtainBlock(p, 7), () -> curtain());

    // ───────── 0.6.0: 남은 게임 ─────────
    public static final DeferredBlock<ServiceBlock> CRASH_LAUNCHER = BLOCKS.registerBlock("crash_launcher",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.CrashMenu::open)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 10));
    public static final DeferredBlock<ServiceBlock> RACE_GATE = BLOCKS.registerBlock("race_gate",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.RaceMenu::open)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<ServiceBlock> ARENA_CAGE = BLOCKS.registerBlock("arena_cage",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.ArenaMenu::open)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<ServiceBlock> LOTTO_MACHINE = BLOCKS.registerBlock("lotto_machine",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.LottoMenu::open)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 9));
    public static final DeferredBlock<ServiceBlock> GACHA_MACHINE = BLOCKS.registerBlock("gacha_machine",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.GachaMenu::open)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 9));
    public static final DeferredBlock<ServiceBlock> ORE_CRATE = BLOCKS.registerBlock("ore_crate",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.OreShopMenu::open)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    /** 미확인 광석: 곡괭이로 캐면 광물이 무작위로 (event.Phase4Events) */
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MYSTERY_ORE = BLOCKS.registerBlock("mystery_ore",
            net.minecraft.world.level.block.Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 6.0F).requiresCorrectToolForDrops().lightLevel(s -> 4));

    // ───────── 0.8.0: 새 테이블 게임 · 음료 · 목표 · 경영 · 장식 ─────────
    public static final DeferredBlock<TwoPartBlock> BACCARAT_TABLE = BLOCKS.registerBlock("baccarat_table",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.entity.RoseEntity.wrap(com.snolred.cobblecasino.game.TableGames.BACCARAT), false),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> DRAGON_TIGER_TABLE = BLOCKS.registerBlock("dragon_tiger_table",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.entity.RoseEntity.wrap(com.snolred.cobblecasino.game.TableGames.DRAGON_TIGER), false),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> BIG_WHEEL = BLOCKS.registerBlock("big_wheel",
            p -> new com.snolred.cobblecasino.block.SpinTwoPartBlock(p, com.snolred.cobblecasino.entity.RoseEntity.wrap(com.snolred.cobblecasino.game.TableGames.BIG_WHEEL), true),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 10));
    public static final DeferredBlock<TwoPartBlock> DRINK_MACHINE = BLOCKS.registerBlock("drink_machine",
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.menu.DrinkMenu.opener(com.snolred.cobblecasino.game.Drinks.MACHINE), true),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 10));
    public static final DeferredBlock<ServiceBlock> COFFEE_MACHINE = BLOCKS.registerBlock("coffee_machine",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.menu.DrinkMenu.opener(com.snolred.cobblecasino.game.Drinks.COFFEE)),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<ServiceBlock> BAR_COUNTER = BLOCKS.registerBlock("bar_counter",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.menu.DrinkMenu.opener(com.snolred.cobblecasino.game.Drinks.BAR)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 5));
    public static final DeferredBlock<ServiceBlock> HALL_OF_FAME = BLOCKS.registerBlock("hall_of_fame",
            p -> new ServiceBlock(p, (sp, pos) -> com.snolred.cobblecasino.menu.PassportMenu.open(sp, pos, 0)),
            () -> sturdy(Blocks.GOLD_BLOCK).noOcclusion().lightLevel(s -> 12));
    public static final DeferredBlock<com.snolred.cobblecasino.block.OfficeBlock> CASINO_OFFICE = BLOCKS.registerBlock("casino_office",
            com.snolred.cobblecasino.block.OfficeBlock::new, () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<com.snolred.cobblecasino.block.VipCurtainBlock> HIGHROLLER_CURTAIN = BLOCKS.registerBlock("highroller_curtain",
            p -> new com.snolred.cobblecasino.block.VipCurtainBlock(p, 9), () -> curtain());

    public static final DeferredBlock<com.snolred.cobblecasino.block.VelvetRopeBlock> VELVET_ROPE = BLOCKS.registerBlock("velvet_rope",
            com.snolred.cobblecasino.block.VelvetRopeBlock::new, () -> deco(Blocks.GOLD_BLOCK).noOcclusion());
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> POTTED_PALM = deco8("potted_palm", Blocks.OAK_LEAVES, 0);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> SECURITY_CAMERA = deco8("security_camera", Blocks.IRON_BLOCK, 3);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> CHIP_STACK = deco8("chip_stack", Blocks.POLISHED_DIORITE, 0);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> COCKTAIL_TABLE = deco8("cocktail_table", Blocks.DARK_OAK_PLANKS, 0);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> GRAND_PIANO = deco8("grand_piano", Blocks.DARK_OAK_PLANKS, 0);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> STAGE_LIGHT = deco8("stage_light", Blocks.IRON_BLOCK, 15);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> CHAMPAGNE_TOWER = deco8("champagne_tower", Blocks.GLASS, 6);
    public static final DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> BLACK_DIAMOND_TROPHY = deco8("black_diamond_trophy", Blocks.GOLD_BLOCK, 9);

    // ───────── 0.11.0: 큰 룰렛 · 하이로우 · 비밀 방 ─────────
    public static final DeferredBlock<ServiceBlock> GIANT_ROULETTE_HUB = BLOCKS.registerBlock("giant_roulette_hub",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.RouletteMenu::open)),
            () -> sturdy(Blocks.GOLD_BLOCK).noOcclusion().lightLevel(s -> 12));
    public static final DeferredBlock<ServiceBlock> GIANT_ROULETTE_SEAT = BLOCKS.registerBlock("giant_roulette_seat",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone(ModBlocks::openGiantFromSeat)),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<ServiceBlock> HILO_TABLE = BLOCKS.registerBlock("hilo_table",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone((sp, pos) -> com.snolred.cobblecasino.menu.StreakMenu.open(sp, pos, 0))),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion());
    public static final DeferredBlock<ServiceBlock> DOUBLE_TABLE = BLOCKS.registerBlock("double_table",
            p -> new ServiceBlock(p, com.snolred.cobblecasino.game.Games.inZone((sp, pos) -> com.snolred.cobblecasino.menu.StreakMenu.open(sp, pos, 1))),
            () -> sturdy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 8));
    public static final DeferredBlock<com.snolred.cobblecasino.block.SecretShelfBlock> SECRET_SHELF = BLOCKS.registerBlock("secret_shelf",
            com.snolred.cobblecasino.block.SecretShelfBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BOOKSHELF).strength(2.0F, 3_600_000.0F));

    // ───────── 0.12.0: 엔드리스 챌린지 기계 (세로 2칸, 도전 중엔 화면 불빛이 탑을 타고 오른다) ─────────
    public static final DeferredBlock<TwoPartBlock> ENDLESS_TOWER = BLOCKS.registerBlock("endless_tower",
            p -> new com.snolred.cobblecasino.block.SpinTwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.EndlessMenu::open), true),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 10));

    /** 큰 룰렛 의자: 가까운 가운데 기둥을 찾아 그 판을 연다 */
    private static void openGiantFromSeat(net.minecraft.server.level.ServerPlayer sp, net.minecraft.core.BlockPos seat) {
        int r = com.snolred.cobblecasino.game.GiantWheel.RING + 4;
        for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(seat.offset(-r, -2, -r), seat.offset(r, 2, r))) {
            if (sp.level().getBlockState(p).is(GIANT_ROULETTE_HUB.get())) {
                com.snolred.cobblecasino.menu.RouletteMenu.open(sp, p.immutable());
                return;
            }
        }
        sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("가까이에 큰 룰렛 기둥이 없어요"));
    }

    private static DeferredBlock<com.snolred.cobblecasino.block.DecoBlock> deco8(String id, net.minecraft.world.level.block.Block base, int light) {
        return BLOCKS.registerBlock(id, com.snolred.cobblecasino.block.DecoBlock::new, () -> deco(base).noOcclusion().lightLevel(s -> light));
    }

    private static BlockBehaviour.Properties curtain() {
        return BlockBehaviour.Properties.of().sound(net.minecraft.world.level.block.SoundType.WOOL).strength(2.0F, 3_600_000.0F).noOcclusion();
    }

    private ModBlocks() {}
}
