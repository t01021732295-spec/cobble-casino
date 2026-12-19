package com.snolred.cobblecasino.block;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.Zones;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 카지노 인장: 반경 32칸을 카지노 구역으로 만든다. 구역 안은 PvP·몹 스폰이 막히고, ATM 이 작동한다. */
public class CasinoSealBlock extends Block {
    public CasinoSealBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl) {
            Zones.add(sl, pos);
            if (placer instanceof Player p) {
                p.sendSystemMessage(Component.literal("✦ 카지노 구역이 생겼어요 (반경 " + CasinoConfig.SEAL_RADIUS.get()
                        + "칸): PvP와 몹 스폰이 막히고 ATM이 작동해요").withStyle(ChatFormatting.GOLD));
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            Zones.add(sl, pos);
            player.sendSystemMessage(Component.literal("✦ 카지노 인장 · 반경 " + CasinoConfig.SEAL_RADIUS.get() + "칸 카지노 구역").withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.SUCCESS;
    }
}
