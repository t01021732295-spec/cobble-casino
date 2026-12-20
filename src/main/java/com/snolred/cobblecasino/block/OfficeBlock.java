package com.snolred.cobblecasino.block;

import com.snolred.cobblecasino.game.Business;
import com.snolred.cobblecasino.menu.OfficeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 카지노 사무실 (경영): 놓은 사람이 주인. 우클릭하면 사무실 화면. */
public class OfficeBlock extends ServiceBlock {
    public OfficeBlock(Properties properties) {
        super(properties, OfficeMenu::open);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl && placer instanceof ServerPlayer sp) Business.place(sl, pos, sp);
    }
}
