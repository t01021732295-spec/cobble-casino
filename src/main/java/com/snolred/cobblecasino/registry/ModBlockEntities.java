package com.snolred.cobblecasino.registry;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.block.ChipVaultBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CobbleCasino.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChipVaultBlockEntity>> CHIP_VAULT =
            BLOCK_ENTITIES.register("chip_vault", () -> new BlockEntityType<>(ChipVaultBlockEntity::new, ModBlocks.CHIP_VAULT.get()));

    private ModBlockEntities() {}
}
