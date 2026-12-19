package com.snolred.cobblecasino.game;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * 동물 레이스 · 몹 투기장에서 실제로 월드에 나오는 출연자(동물 · 몹).
 * AI 없이 서버가 정한 대로만 움직이고, 판이 끝나면 사라진다. 서버를 껐다 켜서 남은 출연자는 불러올 때 지운다.
 */
public final class Shows {
    private Shows() {}

    public static final String TAG = "cobblecasino_show";
    /** 지금 판에 나와 있는 출연자 */
    private static final Set<UUID> LIVE = new HashSet<>();

    public static boolean isShow(Entity e) {
        return e.getPersistentData().getBooleanOr(TAG, false);
    }

    public static boolean live(Entity e) {
        return LIVE.contains(e.getUUID());
    }

    /** 출연자를 세운다 (AI 없음 · 소리 없음 · 사라지지 않음 · 중력 없음) */
    public static @Nullable Mob spawn(ServerLevel level, EntityType<?> type, double x, double y, double z, float yaw, String name) {
        Entity raw = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (!(raw instanceof Mob m)) {
            if (raw != null) raw.discard();
            return null;
        }
        m.setNoAi(true);
        m.setSilent(true);
        m.setNoGravity(true);
        m.setPersistenceRequired();
        m.getPersistentData().putBoolean(TAG, true);
        m.setCustomName(net.minecraft.network.chat.Component.literal(name));
        m.setCustomNameVisible(true);
        m.snapTo(x, y, z, yaw, 0F);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
        LIVE.add(m.getUUID());
        boolean ok = level.addFreshEntity(m);
        com.snolred.cobblecasino.CobbleCasino.LOGGER.info("SHOW_SPAWN {} {} at {} {} {} added={} removed={}", m.getClass().getSimpleName(), name,
                String.format("%.1f", x), String.format("%.1f", y), String.format("%.1f", z), ok, m.isRemoved());
        if (!ok) {
            LIVE.remove(m.getUUID());
            return null;
        }
        return m;
    }

    /** 자리 옮기기 (클라이언트가 부드럽게 이어 그린다) */
    public static void move(LivingEntity e, double x, double y, double z, float yaw) {
        e.setPos(x, y, z);
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.clearFire();
    }

    public static void remove(@Nullable Entity e) {
        if (e == null) return;
        LIVE.remove(e.getUUID());
        e.discard();
    }

    /** 블록 좌표 → 가운데 */
    public static double cx(BlockPos p) {
        return p.getX() + 0.5;
    }

    public static double cz(BlockPos p) {
        return p.getZ() + 0.5;
    }
}
