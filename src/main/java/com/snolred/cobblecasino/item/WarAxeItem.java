package com.snolred.cobblecasino.item;

import com.snolred.cobblecasino.bank.Zones;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 무기용 도끼: 공격력 8, 공격 속도 1.0. 우클릭으로 던지고 다시 주워 온다 (던진 사람만 주울 수 있음).
 * 던진 도끼에 맞은 상대는 방패를 5초 못 쓴다. 나무 캐기는 느리다. 카지노 구역 안에서는 쓸 수 없다.
 */
public class WarAxeItem extends Item {
    public static final String THROWN = "cc_thrown_axe";
    private static final List<ItemEntity> FLYING = new ArrayList<>();

    public WarAxeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel lv) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (Zones.inside(lv, sp.blockPosition())) {
            sp.sendOverlayMessage(Component.literal("🪓 카지노 구역 안에서는 쓸 수 없어요").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        ItemStack stack = player.getItemInHand(hand);
        ItemStack thrown = stack.copyWithCount(1);
        stack.shrink(1);
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0F);
        ItemEntity ie = new ItemEntity(lv, eye.x + look.x * 0.5, eye.y - 0.1 + look.y * 0.5, eye.z + look.z * 0.5, thrown);
        ie.setDeltaMovement(look.scale(1.5));
        ie.setPickUpDelay(15);
        ie.setTarget(sp.getUUID());
        ie.getPersistentData().putString(THROWN, sp.getUUID().toString());
        lv.addFreshEntity(ie);
        FLYING.add(ie);
        lv.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    /** 날아가는 도끼가 맞혔는지 서버 틱마다 확인 */
    public static void tick() {
        for (var it = FLYING.iterator(); it.hasNext(); ) {
            ItemEntity ie = it.next();
            if (!ie.isAlive() || ie.onGround() || ie.getAge() > 60 || !(ie.level() instanceof ServerLevel lv)) {
                it.remove();
                continue;
            }
            UUID owner;
            try {
                owner = UUID.fromString(ie.getPersistentData().getStringOr(THROWN, ""));
            } catch (IllegalArgumentException e) {
                it.remove();
                continue;
            }
            ServerPlayer thrower = lv.getServer().getPlayerList().getPlayer(owner);
            for (Entity e : lv.getEntities(ie, ie.getBoundingBox().inflate(0.45), x -> x instanceof LivingEntity && x.isAlive() && !x.getUUID().equals(owner))) {
                LivingEntity t = (LivingEntity) e;
                if (t instanceof Player victim) {
                    for (InteractionHand h : InteractionHand.values()) {
                        ItemStack sh = victim.getItemInHand(h);
                        if (sh.is(Items.SHIELD)) victim.getCooldowns().addCooldown(sh, 100);
                    }
                    if (victim.isBlocking()) victim.stopUsingItem();
                }
                t.hurtServer(lv, thrower != null ? lv.damageSources().playerAttack(thrower) : lv.damageSources().generic(), 8.0F);
                lv.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.TRIDENT_HIT.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
                ie.setDeltaMovement(ie.getDeltaMovement().scale(-0.1));
                it.remove();
                break;
            }
        }
    }
}
