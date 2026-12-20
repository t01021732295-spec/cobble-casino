package com.snolred.cobblecasino.block;

import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.game.Perks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * VIP 라운지 커튼 (골드 카드부터) · VVIP룸 커튼 (VVIP 카드부터).
 * 문 앞에서 카드를 확인해 들여보낸다: 가방에 내 이름이 새겨진 그 등급 이상 카드가 있으면 커튼을 지나갈 수 있고, 없으면 벽처럼 막힌다.
 * VIP 라운지 커튼을 우클릭하면 바텐더가 하루 1번 공짜 음료(신속 I, 30초)를 건넨다.
 */
public class VipCurtainBlock extends Block {
    private final int minTier;

    public VipCurtainBlock(Properties properties, int minTier) {
        super(properties);
        this.minTier = minTier;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (ctx instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player p && Perks.carriesCard(p, minTier)) return Shapes.empty();
        return Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (!Perks.carriesCard(sp, minTier)) {
            sp.sendOverlayMessage(Component.literal("🚪 " + Tiers.CARD[minTier - 1] + " 이상을 가진 분만 들어갈 수 있어요").withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }
        if (minTier == com.snolred.cobblecasino.game.Vvip.TIER) {
            // VVIP 룸 커튼: 컨시어지가 하루 1번 웰컴 칩을 건넨다
            com.snolred.cobblecasino.game.Vvip.concierge(sp, pos);
            return InteractionResult.SUCCESS;
        }
        if (Perks.has(sp, 4) && Perks.left(sp, Perks.DRINK, 1) > 0) {
            Perks.use(sp, Perks.DRINK);
            sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
            level.playSound(null, pos, SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            sp.sendOverlayMessage(Component.literal("🍸 바텐더가 공짜 음료를 건넸어요 (신속 I, 30초)").withStyle(ChatFormatting.GOLD));
        } else {
            sp.sendOverlayMessage(Component.literal("🍸 어서 오세요. 카드를 가진 채 커튼을 지나가면 돼요").withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }
}
