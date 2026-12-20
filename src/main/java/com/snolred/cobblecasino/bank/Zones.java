package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * 카지노 인장 구역: 인장 위치는 은행 장부에 저장하고, 쓸 때마다 블록이 아직 있는지 확인한다.
 * 몹 스폰 검사처럼 1틱에 수백 번 불릴 수 있어서, 장부의 글자 목록을 매번 풀지 않고 풀어 둔 좌표를 캐시해서 쓴다.
 */
public final class Zones {
    private Zones() {}

    private record Seal(String key, String dim, long x, long y, long z) {}

    /** 캐시: 어느 장부의 어떤 목록 상태로 만든 것인지 */
    private static BankData cachedFor;
    private static int cachedHash;
    private static int cachedSize = -1;
    private static List<Seal> cache = List.of();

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

    private static List<Seal> seals(BankData d) {
        int size = d.seals.size();
        if (d == cachedFor && size == cachedSize && d.seals.hashCode() == cachedHash) return cache;
        List<Seal> out = new ArrayList<>(size);
        for (String s : d.seals) {
            int bar = s.lastIndexOf('|');
            if (bar < 0) continue;
            try {
                BlockPos p = BlockPos.of(Long.parseLong(s.substring(bar + 1)));
                out.add(new Seal(s, s.substring(0, bar), p.getX(), p.getY(), p.getZ()));
            } catch (NumberFormatException ignored) {
                // 잘못된 줄은 다음에 장부를 고칠 때 지운다
            }
        }
        cachedFor = d;
        cachedSize = size;
        cachedHash = d.seals.hashCode();
        cache = out;
        return out;
    }

    /** pos 가 카지노 구역 안인가 (수평 거리 반경, 높이는 ±반경) */
    public static boolean inside(ServerLevel level, BlockPos pos) {
        BankData d = BankData.get(level.getServer());
        if (d.seals.isEmpty()) return false;
        List<Seal> list = seals(d);
        String dim = null;
        int r = CasinoConfig.SEAL_RADIUS.get();
        long r2 = (long) r * r;
        for (Seal s : list) {
            long dx = s.x - pos.getX(), dz = s.z - pos.getZ();
            if (dx * dx + dz * dz > r2 || Math.abs(s.y - pos.getY()) > r) continue;
            if (dim == null) dim = level.dimension().identifier().toString();
            if (!s.dim.equals(dim)) continue;
            BlockPos p = new BlockPos((int) s.x, (int) s.y, (int) s.z);
            if (level.isLoaded(p) && !level.getBlockState(p).is(ModBlocks.CASINO_SEAL.get())) {
                d.seals.remove(s.key);
                d.setDirty();
                continue;
            }
            return true;
        }
        return false;
    }
}
