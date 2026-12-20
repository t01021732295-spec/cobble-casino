package com.snolred.cobblecasino.entity;

import com.snolred.cobblecasino.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 카지노 강도 (강도 습격 사건). 복면에 빠따를 들고 근처 플레이어를 노린다.
 * 사건이 끝나면 지워지고, 아무것도 떨어뜨리지 않는다. 마을 주민 · 철 골렘은 건드리지 않는다.
 */
public class RobberEntity extends Vindicator {
    public RobberEntity(EntityType<? extends Vindicator> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Vindicator.createAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.removeAllGoals(g -> true);
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void setup() {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(this.random.nextInt(3) == 0 ? ModItems.NAILED_BAT.get() : ModItems.BAT.get()));
        for (EquipmentSlot s : EquipmentSlot.values()) this.setDropChance(s, 0.0F);
        this.setCustomName(Component.literal("카지노 강도").withStyle(ChatFormatting.RED));
        this.setCustomNameVisible(true);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean recentlyHit) {
    }
}
