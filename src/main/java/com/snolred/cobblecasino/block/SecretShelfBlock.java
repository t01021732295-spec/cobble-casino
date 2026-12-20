package com.snolred.cobblecasino.block;

import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.game.Progress;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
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
 * 0.11.0 비밀 책장: 겉보기엔 평범한 책장. VVIP 카드를 가진 사람은 그냥 지나갈 수 있다 (VVIP 룸 안쪽 → 지하 비밀 방 계단).
 * 카드가 없으면 벽처럼 막히고, 우클릭해도 평범한 책장이라고만 나온다.
 */
public class SecretShelfBlock extends Block {
    public static final int TIER = com.snolred.cobblecasino.game.Vvip.TIER;

    public SecretShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (ctx instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player p && Perks.carriesCard(p, TIER)) return Shapes.empty();
        return Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (!Perks.carriesCard(sp, TIER)) {
            sp.sendOverlayMessage(Component.literal("📚 오래된 책이 빼곡한 평범한 책장 같아요").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }
        level.playSound(null, pos, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.8F, 0.6F);
        sp.sendOverlayMessage(Component.literal("🗝 책 한 권을 당기자 책장이 스르르… 그대로 걸어 들어가면 비밀 방이에요").withStyle(ChatFormatting.LIGHT_PURPLE));
        Progress.unlock(sp, "secret_room");
        return InteractionResult.SUCCESS;
    }
}
