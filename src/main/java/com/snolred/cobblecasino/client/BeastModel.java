package com.snolred.cobblecasino.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** 투기장 몹 공통 모델: 부위 이름으로 움직임을 정한다 (tools/beast_models.py 설명 참고) */
public class BeastModel extends EntityModel<LivingEntityRenderState> {
    private record P(ModelPart part, String name, int index) {}

    private final List<P> parts = new ArrayList<>();
    private final boolean floating;

    public BeastModel(ModelPart root, String[] names) {
        super(root);
        int legs = 0, tails = 0, arms = 0;
        for (String n : names) {
            int i = n.startsWith("leg") ? legs++ : n.startsWith("tail") ? tails++ : n.startsWith("arm") ? arms++ : 0;
            parts.add(new P(root.getChild(n), n, i));
        }
        this.floating = parts.stream().anyMatch(q -> q.name().startsWith("float"));
    }

    @Override
    public void setupAnim(LivingEntityRenderState s) {
        super.setupAnim(s);
        float t = s.ageInTicks;
        for (P p : parts) {
            ModelPart m = p.part();
            String n = p.name();
            if (n.equals("body")) {
                m.y += Mth.sin(t * 0.15F) * 0.4F;
            } else if (n.startsWith("float")) {
                m.y += Mth.sin(t * 0.12F) * 1.2F;
            } else if (n.equals("head")) {
                m.yRot += Mth.sin(t * 0.05F) * 0.25F;
                m.xRot += Mth.sin(t * 0.09F) * 0.08F;
            } else if (n.startsWith("leg")) {
                m.xRot += Mth.sin(t * 0.25F + (p.index() % 2) * Mth.PI) * 0.18F;
            } else if (n.equals("wing_l")) {
                m.zRot += 0.2F + Mth.sin(t * 0.6F) * 0.6F;
            } else if (n.equals("wing_r")) {
                m.zRot -= 0.2F + Mth.sin(t * 0.6F) * 0.6F;
            } else if (n.startsWith("tail")) {
                m.yRot += Mth.sin(t * 0.2F - p.index() * 0.7F) * 0.35F;
                m.x += Mth.sin(t * 0.2F - p.index() * 0.7F) * p.index() * 0.6F;
            } else if (n.startsWith("spin")) {
                m.yRot += t * 0.15F;
            } else if (n.equals("jaw")) {
                m.xRot -= (Mth.sin(t * 0.3F) + 1F) * 0.18F;
            } else if (n.startsWith("arm")) {
                m.xRot += Mth.sin(t * 0.1F + p.index()) * 0.2F;
            }
            // 떠다니는 몹은 머리 · 팔 · 날개도 몸과 같이 오르내린다
            if (floating && !n.startsWith("float")) m.y += Mth.sin(t * 0.12F) * 1.2F;
        }
    }
}
