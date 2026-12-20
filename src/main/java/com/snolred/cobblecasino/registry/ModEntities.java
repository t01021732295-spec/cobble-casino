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

    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.RoseEntity>> ROSE = ENTITIES.registerEntityType("rose",
            com.snolred.cobblecasino.entity.RoseEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.GuestEntity>> GUEST = ENTITIES.registerEntityType("guest",
            com.snolred.cobblecasino.entity.GuestEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.RobberEntity>> ROBBER = ENTITIES.registerEntityType("robber",
            com.snolred.cobblecasino.entity.RobberEntity::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.RunnerEntity>> RUNNER = ENTITIES.registerEntityType("runner",
            com.snolred.cobblecasino.entity.RunnerEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.PierretteEntity>> PIERRETTE = ENTITIES.registerEntityType("pierrette",
            com.snolred.cobblecasino.entity.PierretteEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.GamblerEntity>> GAMBLER = ENTITIES.registerEntityType("gambler",
            com.snolred.cobblecasino.entity.GamblerEntity::new, MobCategory.MISC, b -> b.sized(0.6F, 1.95F).clientTrackingRange(8));

    /** 0.11.0 몹 투기장 전용 몹 10종 (game/Beasts.ALL 순서) */
    public static final java.util.List<DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.ArenaBeastEntity>>> BEASTS = beasts();

    private static java.util.List<DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.ArenaBeastEntity>>> beasts() {
        var out = new java.util.ArrayList<DeferredHolder<EntityType<?>, EntityType<com.snolred.cobblecasino.entity.ArenaBeastEntity>>>();
        for (var info : com.snolred.cobblecasino.game.Beasts.ALL) {
            out.add(ENTITIES.registerEntityType("arena_" + info.id(), com.snolred.cobblecasino.entity.ArenaBeastEntity::new, MobCategory.MISC,
                    b -> b.sized(info.width(), info.height()).clientTrackingRange(8)));
        }
        return java.util.List.copyOf(out);
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(PIERRETTE.get(), DealerEntity.createAttributes().build());
        event.put(GAMBLER.get(), DealerEntity.createAttributes().build());
        for (var h : BEASTS) event.put(h.get(), com.snolred.cobblecasino.entity.ArenaBeastEntity.createAttributes().build());
        event.put(ROSE.get(), DealerEntity.createAttributes().build());
        event.put(GUEST.get(), DealerEntity.createAttributes().build());
        event.put(ROBBER.get(), com.snolred.cobblecasino.entity.RobberEntity.createAttributes().build());
        event.put(RUNNER.get(), com.snolred.cobblecasino.entity.RunnerEntity.createAttributes().build());
        event.put(DEALER.get(), DealerEntity.createAttributes().build());
        event.put(COLLECTOR.get(), CollectorEntity.createAttributes().build());
        event.put(BANKER.get(), DealerEntity.createAttributes().build());
        event.put(EXCHANGER.get(), DealerEntity.createAttributes().build());
    }

    private ModEntities() {}
}
