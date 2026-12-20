package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.registry.ModEntities;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 딜러 · 수금꾼: 사람 모델 + 전용 옷 텍스처 (64x64 플레이어 스킨 배치) */
@EventBusSubscriber(modid = CobbleCasino.MODID, value = Dist.CLIENT)
public final class ModRenderers {
    private ModRenderers() {}

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DEALER.get(), ctx -> new Person<>(ctx, "dealer"));
        event.registerEntityRenderer(ModEntities.COLLECTOR.get(), ctx -> new Person<>(ctx, "collector"));
        event.registerEntityRenderer(ModEntities.BANKER.get(), ctx -> new Person<>(ctx, "banker"));
        event.registerEntityRenderer(ModEntities.EXCHANGER.get(), ctx -> new Person<>(ctx, "exchanger"));
    }

    public static class Person<T extends Mob> extends HumanoidMobRenderer<T, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
        private final Identifier tex;

        public Person(EntityRendererProvider.Context ctx, String name) {
            this(ctx, name, ModelLayers.PLAYER);
        }

        /** 전용 모델 층을 쓰는 사람 (예: 로제) */
        public Person(EntityRendererProvider.Context ctx, String name, net.minecraft.client.model.geom.ModelLayerLocation layer) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(layer)), 0.5F);
            this.tex = Identifier.fromNamespaceAndPath(CobbleCasino.MODID, "textures/entity/" + name + ".png");
        }

        @Override
        public HumanoidRenderState createRenderState() {
            return new HumanoidRenderState();
        }

        @Override
        public Identifier getTextureLocation(HumanoidRenderState s) {
            return tex;
        }
    }
}
