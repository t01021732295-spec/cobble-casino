package com.snolred.cobblecasino.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** 몹 투기장 전용 몹 (경기 연출용, 스스로 움직이지 않는다). 종류마다 엔티티 종류가 따로 있다. */
public class ArenaBeastEntity extends PathfinderMob {
    public ArenaBeastEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }
}
