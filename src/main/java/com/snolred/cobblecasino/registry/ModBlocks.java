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
            p -> new TwoPartBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.SlotMenu::open), true),
            () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 9));
    public static final DeferredBlock<com.snolred.cobblecasino.block.QuadBlock> ROULETTE_TABLE = BLOCKS.registerBlock("roulette_table",
            p -> new com.snolred.cobblecasino.block.QuadBlock(p, com.snolred.cobblecasino.game.Games.inZone(com.snolred.cobblecasino.menu.RouletteMenu::open),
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

    private static BlockBehaviour.Properties curtain() {
        return BlockBehaviour.Properties.of().sound(net.minecraft.world.level.block.SoundType.WOOL).strength(2.0F, 3_600_000.0F).noOcclusion();
    }

    private ModBlocks() {}
}
