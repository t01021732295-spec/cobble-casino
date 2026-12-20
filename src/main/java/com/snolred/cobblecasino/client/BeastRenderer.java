package com.snolred.cobblecasino.client;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.entity.ArenaBeastEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** 투기장 몹 그리기: 종류마다 모델 층 · 텍스처가 따로 */
public class BeastRenderer extends MobRenderer<ArenaBeastEntity, LivingEntityRenderState, BeastModel> {
    private final Identifier tex;

    public BeastRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String id, String[] parts, float shadow) {
        super(ctx, new BeastModel(ctx.bakeLayer(layer), parts), shadow);
        this.tex = Identifier.fromNamespaceAndPath(CobbleCasino.MODID, "textures/entity/beast/" + id + ".png");
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState s) {
        return tex;
    }
}
