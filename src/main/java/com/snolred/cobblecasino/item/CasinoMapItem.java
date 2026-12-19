package com.snolred.cobblecasino.item;

import com.snolred.cobblecasino.bank.BankData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 카지노 지도: 우클릭하면 같은 차원에서 가장 가까운 카지노 인장의 방향과 거리를 알려 준다 */
public class CasinoMapItem extends Item {
    private static final String[] DIRS = {"남쪽", "남서쪽", "서쪽", "북서쪽", "북쪽", "북동쪽", "동쪽", "남동쪽"};

    public CasinoMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            BankData d = BankData.get(sl.getServer());
            String dim = sl.dimension().identifier() + "|";
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (String s : d.seals) {
                if (!s.startsWith(dim)) continue;
                try {
                    BlockPos p = BlockPos.of(Long.parseLong(s.substring(dim.length())));
                    double dd = p.distSqr(sp.blockPosition());
                    if (dd < bestD) {
                        bestD = dd;
                        best = p;
                    }
                } catch (NumberFormatException ignored) {
                    // 손상된 좌표는 건너뜀
                }
            }
            if (best == null) {
                sp.sendOverlayMessage(Component.literal("🗺 이 차원에는 카지노가 없어요").withStyle(ChatFormatting.GRAY));
            } else {
                int dx = best.getX() - sp.getBlockX(), dz = best.getZ() - sp.getBlockZ();
                long dist = Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
                String dir = dist < 3 ? "바로 여기" : DIRS[(int) Math.floorMod(Math.round(Math.atan2(-dx, dz) / (Math.PI / 4)), 8)];
                sp.sendOverlayMessage(Component.literal("🗺 가장 가까운 카지노: " + dir + " " + dist + "칸 (" + best.getX() + ", " + best.getY() + ", "
                        + best.getZ() + ")").withStyle(ChatFormatting.GOLD));
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
        }
        return InteractionResult.SUCCESS;
    }
}
