package com.snolred.cobblecasino.registry;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.entity.CollectorEntity;
import com.snolred.cobblecasino.entity.DealerEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 2단계 NPC: 딜러(카드 테이블 블랙잭 진행), 수금꾼(사채 연체자를 쫓는 몹) */
public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CobbleCasino.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<DealerEntity>> DEALER = ENTITIES.registerEntityType("dealer",
            DealerEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<CollectorEntity>> COLLECTOR = ENTITIES.registerEntityType("collector",
            CollectorEntity::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.StaffEntity>> BANKER = ENTITIES.registerEntityType("banker",
            com.snolred.cobblecasino.entity.StaffEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.StaffEntity>> EXCHANGER = ENTITIES.registerEntityType("exchanger",
            com.snolred.cobblecasino.entity.StaffEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(DEALER.get(), DealerEntity.createAttributes().build());
        event.put(COLLECTOR.get(), CollectorEntity.createAttributes().build());
        event.put(BANKER.get(), DealerEntity.createAttributes().build());
        event.put(EXCHANGER.get(), DealerEntity.createAttributes().build());
    }

    private ModEntities() {}
}
