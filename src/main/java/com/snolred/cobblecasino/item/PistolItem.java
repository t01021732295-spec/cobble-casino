package com.snolred.cobblecasino.item;

import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.registry.ModItems;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 권총: 발당 7, 6발 탄창, 재장전 2초 (웅크리고 우클릭 또는 탄창이 비었을 때), 사거리 40칸, 머리에 맞으면 1.5배.
 * 총소리에 주변 몹이 몰려온다. 탄환은 철 + 화약으로 만든다. 카지노 구역 안에서는 쓸 수 없다.
 */
public class PistolItem extends Item {
    public static final String AMMO = "cc_ammo";
    public static final int MAG = 6;

    public PistolItem(Properties properties) {
        super(properties);
    }

    public static int ammo(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(AMMO, 0);
    }

    private static void setAmmo(ItemStack s, int n) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt(AMMO, n));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel lv) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (Zones.inside(lv, sp.blockPosition())) {
            sp.sendOverlayMessage(Component.literal("🔫 카지노 구역 안에서는 쓸 수 없어요").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        int ammo = ammo(stack);
        if (sp.isShiftKeyDown() || ammo <= 0) {
            reload(sp, stack, ammo);
            return InteractionResult.SUCCESS;
        }
        setAmmo(stack, ammo - 1);
        sp.getCooldowns().addCooldown(stack, 6);
        shoot(lv, sp, 7.0F);
        return InteractionResult.SUCCESS;
    }

    private static void reload(ServerPlayer sp, ItemStack gun, int ammo) {
        int need = MAG - ammo;
        if (need <= 0) {
            sp.sendOverlayMessage(Component.literal("🔫 탄창이 가득 찼어요 (" + MAG + "/" + MAG + ")"));
            return;
        }
        var inv = sp.getInventory();
        int got = 0;
        for (int i = 0; i < inv.getContainerSize() && got < need; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ModItems.BULLET.get())) continue;
            int k = Math.min(need - got, s.getCount());
            s.shrink(k);
            got += k;
        }
        if (got <= 0) {
            sp.sendOverlayMessage(Component.literal("🔫 탄환이 없어요 (철 주괴 + 화약으로 만들 수 있어요)").withStyle(ChatFormatting.RED));
            return;
        }
        setAmmo(gun, ammo + got);
        sp.getCooldowns().addCooldown(gun, 40);
        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.8F, 1.6F);
        sp.sendOverlayMessage(Component.literal("🔫 재장전 " + (ammo + got) + "/" + MAG));
    }

    /** 눈에서 40칸 직선으로 쏜다 */
    public static void shoot(ServerLevel lv, ServerPlayer sp, float damage) {
        Vec3 eye = sp.getEyePosition();
        Vec3 end = eye.add(sp.getViewVector(1.0F).scale(40));
        BlockHitResult bh = lv.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        if (bh.getType() != HitResult.Type.MISS) end = bh.getLocation();
        AABB box = new AABB(eye, end).inflate(1.0);
        LivingEntity best = null;
        Vec3 hitAt = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : lv.getEntities(sp, box, e -> e instanceof LivingEntity && e.isAlive() && e.isPickable())) {
            Optional<Vec3> h = e.getBoundingBox().inflate(0.2).clip(eye, end);
            if (h.isPresent()) {
                double d = eye.distanceToSqr(h.get());
                if (d < bd) {
                    bd = d;
                    best = (LivingEntity) e;
                    hitAt = h.get();
                }
            }
        }
        lv.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 3.0F, 0.6F);
        Vec3 stop = hitAt != null ? hitAt : end;
        Vec3 step = stop.subtract(eye).scale(1.0 / 20);
        for (int i = 2; i < 20; i++) {
            Vec3 q = eye.add(step.scale(i));
            lv.sendParticles(ParticleTypes.SMOKE, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        if (best != null) {
            boolean head = hitAt.y >= best.getEyeY() - 0.25;
            best.hurtServer(lv, lv.damageSources().playerAttack(sp), head ? damage * 1.5F : damage);
            lv.sendParticles(ParticleTypes.CRIT, hitAt.x, hitAt.y, hitAt.z, head ? 14 : 6, 0.1, 0.1, 0.1, 0.3);
            if (head) sp.sendOverlayMessage(Component.literal("🎯 헤드샷!").withStyle(ChatFormatting.GOLD));
        } else {
            lv.sendParticles(ParticleTypes.SMOKE, stop.x, stop.y, stop.z, 4, 0.05, 0.05, 0.05, 0.02);
        }
        // 총소리에 주변 몹이 몰려온다
        for (Monster m : lv.getEntitiesOfClass(Monster.class, sp.getBoundingBox().inflate(24), m -> m.getTarget() == null)) m.setTarget(sp);
    }
}
