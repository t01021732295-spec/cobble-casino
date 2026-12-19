package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.registry.ModBlocks;
import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** 카지노 인장 구역: 인장 위치는 은행 장부에 저장하고, 쓸 때마다 블록이 아직 있는지 확인한다. */
public final class Zones {
    private Zones() {}

    private static String key(ServerLevel level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.asLong();
    }

    public static void add(ServerLevel level, BlockPos pos) {
        BankData d = BankData.get(level.getServer());
        String k = key(level, pos);
        if (!d.seals.contains(k)) {
            d.seals.add(k);
            d.setDirty();
        }
    }

    /** pos 가 카지노 구역 안인가 (수평 거리 반경, 높이는 ±반경) */
    public static boolean inside(ServerLevel level, BlockPos pos) {
        BankData d = BankData.get(level.getServer());
        if (d.seals.isEmpty()) return false;
        String dim = level.dimension().identifier() + "|";
        int r = CasinoConfig.SEAL_RADIUS.get();
        long r2 = (long) r * r;
        boolean changed = false;
        boolean found = false;
        for (Iterator<String> it = d.seals.iterator(); it.hasNext(); ) {
            String s = it.next();
            if (!s.startsWith(dim)) continue;
            BlockPos p;
            try {
                p = BlockPos.of(Long.parseLong(s.substring(dim.length())));
            } catch (NumberFormatException e) {
                it.remove();
                changed = true;
                continue;
            }
            long dx = p.getX() - pos.getX(), dz = p.getZ() - pos.getZ();
            if (dx * dx + dz * dz > r2 || Math.abs(p.getY() - pos.getY()) > r) continue;
            if (level.isLoaded(p) && !level.getBlockState(p).is(ModBlocks.CASINO_SEAL.get())) {
                it.remove();
                changed = true;
                continue;
            }
            found = true;
            break;
        }
        if (changed) d.setDirty();
        return found;
    }
}
