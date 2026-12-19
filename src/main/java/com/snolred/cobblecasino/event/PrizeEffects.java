package com.snolred.cobblecasino.event;

import com.snolred.cobblecasino.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 경품 효과: 행운의 토끼발(들고 있으면 행운 I), 네온 재킷(입으면 네온 불꽃) */
public final class PrizeEffects {
    private PrizeEffects() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
        if (p.tickCount % 20 == 3 && (p.getMainHandItem().is(ModItems.LUCKY_RABBIT_FOOT.get()) || p.getOffhandItem().is(ModItems.LUCKY_RABBIT_FOOT.get()))) {
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 60, 0, true, false, true));
        }
        if (p.tickCount % 4 == 0 && !p.isInvisible() && p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.NEON_JACKET.get())) {
            double yaw = Math.toRadians(p.getYRot());
            double bx = p.getX() + Math.sin(yaw) * 0.35, bz = p.getZ() - Math.cos(yaw) * 0.35;
            level.sendParticles(ParticleTypes.END_ROD, bx, p.getY() + 1.1, bz, 1, 0.12, 0.25, 0.12, 0.005);
            if (p.getRandom().nextInt(3) == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, p.getY() + 0.9, bz, 1, 0.15, 0.2, 0.15, 0.0);
        }
    }
}
