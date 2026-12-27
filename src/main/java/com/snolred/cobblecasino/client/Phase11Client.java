package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.game.Beasts;
import com.snolred.cobblecasino.registry.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 0.11.0 몹 투기장 전용 몹 10종 모델 · 그리기 등록 */
@EventBusSubscriber(modid = CobbleCasino.MODID, value = Dist.CLIENT)
public final class Phase11Client {
    private Phase11Client() {}

    static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CobbleCasino.MODID, "arena_" + id), "main");
    }

    public static final ModelLayerLocation PIERRETTE_LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(CobbleCasino.MODID, "pierrette"), "main");

    @SubscribeEvent
    static void onScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(com.snolred.cobblecasino.registry.ModMenus.STREAK.get(), StreakScreen::new);
        event.register(com.snolred.cobblecasino.registry.ModMenus.ENDLESS.get(), EndlessScreen::new);
        event.register(com.snolred.cobblecasino.registry.ModMenus.CHALLENGE.get(), ChallengeScreen::new);
    }

    @SubscribeEvent
    static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PIERRETTE_LAYER, NpcModels::pierrette);
        for (var info : Beasts.ALL) event.registerLayerDefinition(layer(info.id()), () -> BeastModels.of(info.id()));
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PIERRETTE.get(), ctx -> new ModRenderers.Person<>(ctx, "pierrette_model", PIERRETTE_LAYER));
        event.registerEntityRenderer(ModEntities.GAMBLER.get(), ctx -> new ModRenderers.Person<>(ctx, "guest"));
        for (int i = 0; i < Beasts.ALL.size(); i++) {
            var info = Beasts.ALL.get(i);
            event.registerEntityRenderer(ModEntities.BEASTS.get(i).get(),
                    ctx -> new BeastRenderer(ctx, layer(info.id()), info.id(), BeastModels.parts(info.id()), Math.min(0.7F, info.width() * 0.5F)));
        }
    }
}
