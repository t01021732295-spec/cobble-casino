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

/** 0단계 블록 6종. 모두 곡괭이로만 캐지고 폭발에 안 부서진다. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CobbleCasino.MODID);

    private static BlockBehaviour.Properties sturdy(net.minecraft.world.level.block.Block base) {
        return BlockBehaviour.Properties.ofFullCopy(base).strength(3.5F, 3_600_000.0F).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<ServiceBlock> EXCHANGE_COUNTER = BLOCKS.registerBlock("exchange_counter",
            p -> new ServiceBlock(p, ExchangeMenu::open), () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> BANK_COUNTER = BLOCKS.registerBlock("bank_counter",
            p -> new TwoPartBlock(p, BankMenu::open, false), () -> sturdy(Blocks.STONE_BRICKS).noOcclusion());
    public static final DeferredBlock<TwoPartBlock> ATM = BLOCKS.registerBlock("atm",
            p -> new TwoPartBlock(p, AtmMenu::open, true), () -> sturdy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 6));
    public static final DeferredBlock<ChipVaultBlock> CHIP_VAULT = BLOCKS.registerBlock("chip_vault",
            ChipVaultBlock::new, () -> sturdy(Blocks.IRON_BLOCK).noOcclusion());
    public static final DeferredBlock<ServiceBlock> LAUNDRY_COUNTER = BLOCKS.registerBlock("laundry_counter",
            p -> new ServiceBlock(p, LaundryMenu::open), () -> sturdy(Blocks.DEEPSLATE_BRICKS).noOcclusion());
    public static final DeferredBlock<CasinoSealBlock> CASINO_SEAL = BLOCKS.registerBlock("casino_seal",
            CasinoSealBlock::new, () -> sturdy(Blocks.GOLD_BLOCK).lightLevel(s -> 12));

    private ModBlocks() {}
}
