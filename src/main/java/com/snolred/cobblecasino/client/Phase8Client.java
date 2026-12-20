package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.registry.ModEntities;
import com.snolred.cobblecasino.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** 0.8.0 화면 · 사람 모델 등록 (바카라 · 드래곤 타이거 · 빅 휠 · 음료 · 카지노 여권 · 사장실, 딜러 로제 · 손님 · 강도 · 채무자) */
@EventBusSubscriber(modid = CobbleCasino.MODID, value = Dist.CLIENT)
public final class Phase8Client {
    private Phase8Client() {}

    @SubscribeEvent
    static void onMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.TABLE_GAME.get(), TableGameScreen::new);
        event.register(ModMenus.DRINK.get(), DrinkScreen::new);
        event.register(ModMenus.PASSPORT.get(), PassportScreen::new);
        event.register(ModMenus.OFFICE.get(), OfficeScreen::new);
        event.register(ModMenus.CRACK.get(), CrackScreen::new);
    }

    /** 0.10.0: 로제 전용 모델 (머리카락 · 드레스 상자를 덧붙인 단순한 모델) */
    public static final net.minecraft.client.model.geom.ModelLayerLocation ROSE_LAYER = new net.minecraft.client.model.geom.ModelLayerLocation(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(CobbleCasino.MODID, "rose"), "main");

    @SubscribeEvent
    static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ROSE_LAYER, NpcModels::rose);
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ROSE.get(), ctx -> new ModRenderers.Person<>(ctx, "rose_model", ROSE_LAYER));
        event.registerEntityRenderer(ModEntities.GUEST.get(), ctx -> new ModRenderers.Person<>(ctx, "guest"));
        event.registerEntityRenderer(ModEntities.ROBBER.get(), ctx -> new ModRenderers.Person<>(ctx, "robber"));
        event.registerEntityRenderer(ModEntities.RUNNER.get(), ctx -> new ModRenderers.Person<>(ctx, "runner"));
    }
}
