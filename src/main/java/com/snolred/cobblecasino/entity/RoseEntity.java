package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.game.TableGames;
import com.snolred.cobblecasino.menu.TableGameMenu;
import com.snolred.cobblecasino.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 딜러 로제: 와인색 긴 머리에 검은 드레스, 트럼프 카드 머리 장식. 바카라 · 드래곤 타이거 · 빅 휠 테이블 뒤에 선다.
 * 우클릭하면 그 테이블 화면이 열린다. 다치지 않고 움직이지 않는다. 테이블이 없어지면 사라진다.
 */
public class RoseEntity extends DealerEntity {
    private static final String[] LINES = {"어서 와요. 오늘은 누가 저를 이겨 볼까요?", "카드는 거짓말을 안 해요", "칩을 거세요. 운은 대담한 사람을 좋아하거든요"};

    public RoseEntity(EntityType<? extends RoseEntity> type, Level level) {
        super(type, level);
    }

    private static int kindOf(BlockState s) {
        if (s.is(ModBlocks.BACCARAT_TABLE.get())) return TableGames.BACCARAT;
        if (s.is(ModBlocks.DRAGON_TIGER_TABLE.get())) return TableGames.DRAGON_TIGER;
        if (s.is(ModBlocks.BIG_WHEEL.get())) return TableGames.BIG_WHEEL;
        return -1;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            BlockPos t = table();
            int k = t == null ? -1 : kindOf(this.level().getBlockState(t));
            if (k >= 0) com.snolred.cobblecasino.game.Games.inZone(TableGameMenu.opener(k)).accept(sp, t);
            else sp.sendOverlayMessage(Component.literal("💋 로제: " + LINES[Math.floorMod(this.tickCount / 100, LINES.length)]).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return InteractionResult.SUCCESS;
    }

    /** 테이블 블록 동작: 웅크리고 빈손 우클릭 = 로제 부르기 / 보내기, 아니면 게임 화면 */
    public static java.util.function.BiConsumer<ServerPlayer, BlockPos> wrap(int kind) {
        java.util.function.BiConsumer<ServerPlayer, BlockPos> game = com.snolred.cobblecasino.game.Games.inZone(TableGameMenu.opener(kind));
        return (sp, pos) -> {
            if (sp.isShiftKeyDown() && sp.getMainHandItem().isEmpty()) toggle(sp, pos);
            else game.accept(sp, pos);
        };
    }

    public static void toggle(ServerPlayer sp, BlockPos pos) {
        net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) sp.level();
        for (RoseEntity e : level.getEntitiesOfClass(RoseEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(4))) {
            if (pos.equals(e.table())) {
                e.discard();
                sp.sendOverlayMessage(Component.literal("💋 로제: 잠깐 쉬다 올게요").withStyle(ChatFormatting.GRAY));
                return;
            }
        }
        spawn(level, pos);
        sp.sendOverlayMessage(Component.literal("💋 로제: 제 테이블에 오신 걸 환영해요").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** 테이블 뒤(앞면 반대쪽)에 로제를 세운다 */
    public static void spawn(net.minecraft.server.level.ServerLevel level, BlockPos table) {
        BlockState st = level.getBlockState(table);
        net.minecraft.core.Direction f = st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                ? st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) : net.minecraft.core.Direction.NORTH;
        BlockPos at = table.relative(f.getOpposite());
        RoseEntity e = com.snolred.cobblecasino.registry.ModEntities.ROSE.get().create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        float yaw = f.toYRot();
        e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(table);
        e.setCustomName(Component.literal("딜러 로제").withStyle(ChatFormatting.LIGHT_PURPLE));
        level.addFreshEntity(e);
    }

    @Override
    public void aiStep() {
        super.baseAiStep();
        if (this.level().isClientSide() || this.tickCount % 100 != 13) return;
        BlockPos t = table();
        if (t != null && this.level().isLoaded(t) && kindOf(this.level().getBlockState(t)) < 0) this.discard();
    }
}
