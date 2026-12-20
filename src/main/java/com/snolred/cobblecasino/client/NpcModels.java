package com.snolred.cobblecasino.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** tools/npc_models.py 가 만든 딜러 NPC 모델. 직접 고치지 말 것. */
public final class NpcModels {
    private NpcModels() {}

    public static LayerDefinition rose() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5F, 2F, 0F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5F, 2F, 0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12F, 0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12F, 0F));
        head.addOrReplaceChild("face", CubeListBuilder.create().texOffs(20, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, CubeDeformation.NONE), PartPose.ZERO);
        hat.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(52, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.5F)), PartPose.ZERO);
        head.addOrReplaceChild("hair_long", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -6F, 4.2F, 9F, 16F, 1F, CubeDeformation.NONE), PartPose.ZERO);
        head.addOrReplaceChild("lock_r", CubeListBuilder.create().texOffs(46, 17).addBox(-5.2F, -5F, -3.2F, 1F, 12F, 2F, CubeDeformation.NONE), PartPose.ZERO);
        head.addOrReplaceChild("lock_l", CubeListBuilder.create().texOffs(52, 17).addBox(4.2F, -5F, -3.2F, 1F, 12F, 2F, CubeDeformation.NONE), PartPose.ZERO);
        head.addOrReplaceChild("card", CubeListBuilder.create().texOffs(104, 17).addBox(-1.0F, -1.5F, -0.5F, 2F, 3F, 1F, CubeDeformation.NONE), PartPose.offsetAndRotation(3.6F, -6.7F, -4.4F, 0F, 0F, 0.3F));
        body.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(84, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        body.addOrReplaceChild("bust", CubeListBuilder.create().texOffs(86, 17).addBox(-3.5F, 2.5F, -3.2F, 7F, 3F, 2F, CubeDeformation.NONE), PartPose.ZERO);
        body.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(58, 17).addBox(-4.5F, 10F, -2.5F, 9F, 9F, 5F, CubeDeformation.NONE), PartPose.ZERO);
        right_arm.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(108, 0).addBox(-2F, -2F, -2F, 3F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        left_arm.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(0, 17).addBox(-1F, -2F, -2F, 3F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        right_leg.addOrReplaceChild("leg", CubeListBuilder.create().texOffs(14, 17).addBox(-2F, 0F, -2F, 4F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        left_leg.addOrReplaceChild("leg", CubeListBuilder.create().texOffs(30, 17).addBox(-2F, 0F, -2F, 4F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    public static LayerDefinition pierrette() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0F, 0F, 0F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5F, 2F, 0F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5F, 2F, 0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12F, 0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12F, 0F));
        head.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, CubeDeformation.NONE), PartPose.ZERO);
        hat.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(32, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.5F)), PartPose.ZERO);
        head.addOrReplaceChild("bob_r", CubeListBuilder.create().texOffs(32, 16).addBox(-5.0F, -5F, -3.5F, 1F, 6F, 7F, CubeDeformation.NONE), PartPose.ZERO);
        head.addOrReplaceChild("bob_l", CubeListBuilder.create().texOffs(48, 16).addBox(4.0F, -5F, -3.5F, 1F, 6F, 7F, CubeDeformation.NONE), PartPose.ZERO);
        head.addOrReplaceChild("tophat_brim", CubeListBuilder.create().texOffs(108, 16).addBox(-2.5F, -0.5F, -2.5F, 5F, 1F, 5F, CubeDeformation.NONE), PartPose.offsetAndRotation(3F, -8.5F, 0F, 0F, 0F, 0.25F));
        head.addOrReplaceChild("tophat", CubeListBuilder.create().texOffs(96, 16).addBox(-1.5F, -4.5F, -1.5F, 3F, 4F, 3F, CubeDeformation.NONE), PartPose.offsetAndRotation(3F, -8.5F, 0F, 0F, 0F, 0.25F));
        body.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(64, 0).addBox(-4F, 0F, -2F, 8F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        body.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(64, 16).addBox(-5F, -0.5F, -3F, 10F, 2F, 6F, CubeDeformation.NONE), PartPose.ZERO);
        right_arm.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(88, 0).addBox(-2F, -2F, -2F, 3F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        left_arm.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(102, 0).addBox(-1F, -2F, -2F, 3F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        right_leg.addOrReplaceChild("leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, 0F, -2F, 4F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        left_leg.addOrReplaceChild("leg", CubeListBuilder.create().texOffs(16, 16).addBox(-2F, 0F, -2F, 4F, 12F, 4F, CubeDeformation.NONE), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}
