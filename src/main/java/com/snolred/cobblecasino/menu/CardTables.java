package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.block.TwoPartBlock;
import com.snolred.cobblecasino.entity.DealerEntity;
import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModEntities;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * 카드 테이블 (2×1): 딜러 NPC가 붙어 있으면 블랙잭, 없으면 플레이어끼리 텍사스 홀덤.
 * 딜러 부르기는 계좌에서 500칩(설정), VIP 카드(6등급)부터 무료 (전용 딜러 호출).
 */
public final class CardTables {
    private CardTables() {}

    public static void open(ServerPlayer sp, BlockPos pos) {
        boolean dealer = dealer((ServerLevel) sp.level(), pos) != null;
        if (sp.isShiftKeyDown()) {
            if (dealer) HouseMenu.open(sp, pos, "블랙잭");
            else sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("🃏 홀덤은 플레이어끼리 겨뤄서 하우스가 없어요. 딜러를 부르면 블랙잭 하우스를 열 수 있어요")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            return;
        }
        if (dealer) BlackjackMenu.open(sp, pos);
        else PokerMenu.open(sp, pos);
    }

    public static @Nullable DealerEntity dealer(ServerLevel level, BlockPos pos) {
        List<DealerEntity> list = level.getEntities(ModEntities.DEALER.get(), new AABB(pos).inflate(4), e -> pos.equals(e.table()));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 딜러가 설 자리: 테이블 두 칸의 가운데 뒤쪽 */
    private static double[] spot(BlockState state, BlockPos main) {
        Direction f = state.getValue(TwoPartBlock.FACING);
        Direction side = f.getCounterClockWise();
        BlockPos back = main.relative(f.getOpposite());
        return new double[]{back.getX() + 0.5 + side.getStepX() * 0.5, back.getY(), back.getZ() + 0.5 + side.getStepZ() * 0.5, f.toYRot()};
    }

    /** 결과 문장 (실패면 앞에 !) */
    public static String callDealer(ServerPlayer sp, BlockPos pos) {
        ServerLevel level = (ServerLevel) sp.level();
        BlockState st = level.getBlockState(pos);
        if (!st.is(ModBlocks.CARD_TABLE.get())) return "!카드 테이블이 아니에요";
        if (dealer(level, pos) != null) return "!이미 딜러가 있어요";
        if (PokerMenu.busy(level, pos)) return "!홀덤 판이 진행 중이에요. 판이 끝난 뒤에 불러 주세요";
        double[] s = spot(st, pos);
        BlockPos at = BlockPos.containing(s[0], s[1], s[2]);
        if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
            return "!테이블 뒤에 딜러가 설 자리(2칸)가 없어요";
        }
        boolean free = Perks.has(sp, 6) && Perks.left(sp, Perks.DEALER, 3) > 0;
        long fee = free ? 0 : CasinoConfig.DEALER_FEE.get();
        BankData d = BankData.get(level.getServer());
        Optional<BankData.Account> oa = d.account(sp.getUUID());
        if (fee > 0) {
            if (oa.isEmpty() || oa.get().balance < fee) return "!딜러 부르기는 계좌에서 " + String.format("%,d", fee) + "칩이에요. 잔액이 모자라요";
            long day = com.snolred.cobblecasino.bank.GameTime.day(level.getServer());
            d.change(oa.get(), -fee, day, "딜러 호출", "");
            d.burn(day, fee);
        } else if (free) {
            Perks.use(sp, Perks.DEALER);
        }
        DealerEntity e = ModEntities.DEALER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return "!딜러를 부르지 못했어요";
        e.snapTo(s[0], s[1], s[2], (float) s[3] + 180F, 0F);
        e.setYHeadRot((float) s[3] + 180F);
        e.bind(pos);
        e.setCustomName(net.minecraft.network.chat.Component.literal("딜러").withStyle(net.minecraft.ChatFormatting.GOLD));
        level.addFreshEntity(e);
        level.playSound(null, pos, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
        return free ? "VIP 전용 딜러가 왔어요. 이제 이 테이블은 블랙잭이에요" : "딜러가 왔어요 (" + String.format("%,d", fee) + "칩). 이제 이 테이블은 블랙잭이에요";
    }

    public static String dismissDealer(ServerPlayer sp, BlockPos pos) {
        ServerLevel level = (ServerLevel) sp.level();
        DealerEntity e = dealer(level, pos);
        if (e == null) return "!딜러가 없어요";
        for (ServerPlayer o : level.getServer().getPlayerList().getPlayers()) {
            if (o.containerMenu instanceof BlackjackMenu m && pos.equals(m.tablePos()) && m.inHand()) return "!아직 판을 하는 사람이 있어요";
        }
        e.discard();
        return "딜러가 돌아갔어요. 이제 이 테이블은 홀덤이에요";
    }
}
