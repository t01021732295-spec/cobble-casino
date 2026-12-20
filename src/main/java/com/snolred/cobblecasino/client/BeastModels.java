package com.snolred.cobblecasino.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** tools/beast_models.py 가 만든 몹 투기장 전용 몹 모델. 직접 고치지 말 것. */
public final class BeastModels {
    private BeastModels() {}

    public static LayerDefinition of(String id) {
        return switch (id) {
            case "chip_slime" -> chip_slime();
            case "dice_golem" -> dice_golem();
            case "card_soldier" -> card_soldier();
            case "slot_mimic" -> slot_mimic();
            case "roulette_spider" -> roulette_spider();
            case "neon_bat" -> neon_bat();
            case "vault_turtle" -> vault_turtle();
            case "jackpot_goblin" -> jackpot_goblin();
            case "coin_serpent" -> coin_serpent();
            case "bankrupt_ghost" -> bankrupt_ghost();
            default -> throw new IllegalArgumentException(id);
        };
    }

    /** 부위 이름 (움직임용) */
    public static String[] parts(String id) {
        return switch (id) {
            case "chip_slime" -> new String[]{"body", "spin_top"};
            case "dice_golem" -> new String[]{"body", "arm_r", "arm_l", "leg0", "leg1"};
            case "card_soldier" -> new String[]{"head", "body", "arm_r", "arm_l", "leg0", "leg1"};
            case "slot_mimic" -> new String[]{"body", "jaw", "arm_r", "leg0", "leg1", "leg2", "leg3"};
            case "roulette_spider" -> new String[]{"spin_wheel", "body", "head", "leg0", "leg1", "leg2", "leg3", "leg4", "leg5", "leg6", "leg7"};
            case "neon_bat" -> new String[]{"float_body", "head", "wing_r", "wing_l"};
            case "vault_turtle" -> new String[]{"body", "head", "leg0", "leg1", "leg2", "leg3", "tail0"};
            case "jackpot_goblin" -> new String[]{"head", "body", "arm_r", "arm_l", "leg0", "leg1"};
            case "coin_serpent" -> new String[]{"head", "tail0", "tail1", "tail2", "tail3", "tail4"};
            case "bankrupt_ghost" -> new String[]{"float_body", "head", "arm_r", "arm_l"};
            default -> new String[0];
        };
    }

    public static LayerDefinition chip_slime() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5F, -8F, -5F, 10F, 8F, 10F), PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("spin_top", CubeListBuilder.create().texOffs(0, 18).addBox(-4F, -1F, -4F, 8F, 2F, 8F), PartPose.offsetAndRotation(0F, 14.5F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition dice_golem() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5F, -10F, -5F, 10F, 10F, 10F), PartPose.offsetAndRotation(0F, 18F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 0).addBox(-2F, 0F, -1.5F, 2F, 9F, 3F), PartPose.offsetAndRotation(-6F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(50, 0).addBox(0F, 0F, -1.5F, 2F, 9F, 3F), PartPose.offsetAndRotation(6F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(0, 20).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F), PartPose.offsetAndRotation(-2.5F, 18F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(12, 20).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F), PartPose.offsetAndRotation(2.5F, 18F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition card_soldier() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 15).addBox(-2.5F, -5F, -2.5F, 5F, 5F, 5F).texOffs(28, 15).addBox(-3F, -6F, -3F, 6F, 2F, 6F), PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(30, 0).addBox(-4F, 0F, -0.5F, 8F, 12F, 1F), PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(20, 15).addBox(-1F, 0F, -0.5F, 1F, 8F, 1F).texOffs(0, 0).addBox(-1F, 6F, -7F, 1F, 1F, 14F).texOffs(0, 25).addBox(-1.5F, 5.5F, -9F, 2F, 2F, 2F), PartPose.offsetAndRotation(-4.5F, 7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(24, 15).addBox(0F, 0F, -0.5F, 1F, 8F, 1F), PartPose.offsetAndRotation(4.5F, 7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(52, 15).addBox(-0.5F, 0F, -0.5F, 1F, 6F, 1F), PartPose.offsetAndRotation(-2F, 18F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(56, 15).addBox(-0.5F, 0F, -0.5F, 1F, 6F, 1F), PartPose.offsetAndRotation(2F, 18F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition slot_mimic() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5F, -8F, -4F, 10F, 8F, 8F).texOffs(16, 31).addBox(-4F, -7.9F, -4.2F, 8F, 1F, 1F), PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 16).addBox(-5F, -7F, -8F, 10F, 7F, 8F), PartPose.offsetAndRotation(0F, 16F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(36, 16).addBox(-1F, -6F, -0.5F, 1F, 6F, 1F).texOffs(40, 16).addBox(-1.5F, -8F, -1F, 2F, 2F, 2F), PartPose.offsetAndRotation(-5F, 12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(48, 16).addBox(-1F, 0F, -1F, 2F, 1F, 2F), PartPose.offsetAndRotation(-3.5F, 23F, -2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(56, 16).addBox(-1F, 0F, -1F, 2F, 1F, 2F), PartPose.offsetAndRotation(3.5F, 23F, -2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 31).addBox(-1F, 0F, -1F, 2F, 1F, 2F), PartPose.offsetAndRotation(-3.5F, 23F, 2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(8, 31).addBox(-1F, 0F, -1F, 2F, 1F, 2F), PartPose.offsetAndRotation(3.5F, 23F, 2.5F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition roulette_spider() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("spin_wheel", CubeListBuilder.create().texOffs(0, 0).addBox(-6F, -2F, -6F, 12F, 2F, 12F).texOffs(48, 14).addBox(-1F, -3.5F, -1F, 2F, 2F, 2F), PartPose.offsetAndRotation(0F, 15F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 14).addBox(-4F, -2F, -4F, 8F, 3F, 8F), PartPose.offsetAndRotation(0F, 17F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 14).addBox(-2.5F, -2F, -3F, 5F, 3F, 3F), PartPose.offsetAndRotation(0F, 17F, -4F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(0, 25).addBox(-9F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(-4F, 17F, -3F, 0F, -0.5F, 0.6F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(20, 25).addBox(-9F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(-4F, 17F, -1F, 0F, -0.16999999999999998F, 0.6F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(40, 25).addBox(-9F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(-4F, 17F, 1F, 0F, 0.16000000000000003F, 0.6F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 27).addBox(-9F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(-4F, 17F, 3F, 0F, 0.49F, 0.6F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(20, 27).addBox(0F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(4F, 17F, -3F, 0F, 0.5F, -0.6F));
        root.addOrReplaceChild("leg5", CubeListBuilder.create().texOffs(40, 27).addBox(0F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(4F, 17F, -1F, 0F, 0.16999999999999998F, -0.6F));
        root.addOrReplaceChild("leg6", CubeListBuilder.create().texOffs(0, 29).addBox(0F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(4F, 17F, 1F, 0F, -0.16000000000000003F, -0.6F));
        root.addOrReplaceChild("leg7", CubeListBuilder.create().texOffs(20, 29).addBox(0F, -0.5F, -0.5F, 9F, 1F, 1F), PartPose.offsetAndRotation(4F, 17F, 3F, 0F, -0.49F, -0.6F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition neon_bat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("float_body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -3F, -2F, 5F, 6F, 4F), PartPose.offsetAndRotation(0F, 12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(18, 0).addBox(-2F, -4F, -2F, 4F, 4F, 4F).texOffs(30, 10).addBox(-2F, -6F, -0.5F, 1F, 2F, 1F).texOffs(34, 10).addBox(1F, -6F, -0.5F, 1F, 2F, 1F), PartPose.offsetAndRotation(0F, 9F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(34, 0).addBox(-9F, 0F, -3F, 9F, 1F, 6F), PartPose.offsetAndRotation(-2.5F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 10).addBox(0F, 0F, -3F, 9F, 1F, 6F), PartPose.offsetAndRotation(2.5F, 10F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition vault_turtle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6F, -7F, -7F, 12F, 7F, 14F), PartPose.offsetAndRotation(0F, 20F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 21).addBox(-2F, -2F, -4F, 4F, 4F, 4F), PartPose.offsetAndRotation(0F, 18F, -7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(16, 21).addBox(-1.5F, 0F, -1.5F, 3F, 4F, 3F), PartPose.offsetAndRotation(-5F, 20F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(28, 21).addBox(-1.5F, 0F, -1.5F, 3F, 4F, 3F), PartPose.offsetAndRotation(5F, 20F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(40, 21).addBox(-1.5F, 0F, -1.5F, 3F, 4F, 3F), PartPose.offsetAndRotation(-5F, 20F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(52, 21).addBox(-1.5F, 0F, -1.5F, 3F, 4F, 3F), PartPose.offsetAndRotation(5F, 20F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail0", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -1F, 0F, 2F, 2F, 3F), PartPose.offsetAndRotation(0F, 18F, 7F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition jackpot_goblin() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -6F, -3F, 6F, 6F, 6F).texOffs(12, 21).addBox(-5F, -5F, -0.5F, 2F, 2F, 1F).texOffs(18, 21).addBox(3F, -5F, -0.5F, 2F, 2F, 1F).texOffs(0, 12).addBox(-3.5F, -7F, -3.5F, 7F, 2F, 7F), PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 0).addBox(-3F, 0F, -1.5F, 6F, 7F, 3F).texOffs(42, 0).addBox(-3F, 0F, 1.5F, 5F, 6F, 4F), PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(44, 12).addBox(-1F, 0F, -1F, 2F, 6F, 2F), PartPose.offsetAndRotation(-4F, 11F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(52, 12).addBox(-1F, 0F, -1F, 2F, 6F, 2F).texOffs(0, 21).addBox(-1.5F, 5F, -1.5F, 3F, 1F, 3F), PartPose.offsetAndRotation(4F, 11F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(28, 12).addBox(-1F, 0F, -1F, 2F, 7F, 2F), PartPose.offsetAndRotation(-1.5F, 17F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(36, 12).addBox(-1F, 0F, -1F, 2F, 7F, 2F), PartPose.offsetAndRotation(1.5F, 17F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition coin_serpent() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.5F, -2F, 7F, 7F, 3F).texOffs(38, 10).addBox(-1F, 2.5F, -3F, 1F, 2F, 1F).texOffs(42, 10).addBox(0F, 2.5F, -3F, 1F, 2F, 1F), PartPose.offsetAndRotation(0F, 18F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail0", CubeListBuilder.create().texOffs(20, 0).addBox(-3.0F, -3.0F, -1F, 6F, 6F, 2F), PartPose.offsetAndRotation(0F, 20.5F, -3F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(36, 0).addBox(-3.0F, -3.0F, -1F, 6F, 6F, 2F), PartPose.offsetAndRotation(0F, 20.5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(0, 10).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 2F), PartPose.offsetAndRotation(0F, 21.0F, 3F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(14, 10).addBox(-2.0F, -2.0F, -1F, 4F, 4F, 2F), PartPose.offsetAndRotation(0F, 21.5F, 6F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(26, 10).addBox(-2.0F, -2.0F, -1F, 4F, 4F, 2F), PartPose.offsetAndRotation(0F, 21.5F, 9F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition bankrupt_ghost() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("float_body", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, 0F, -3F, 8F, 11F, 6F), PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(28, 0).addBox(-3.5F, -7F, -3.5F, 7F, 7F, 7F), PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(56, 0).addBox(-2F, 0F, -1F, 2F, 7F, 2F), PartPose.offsetAndRotation(-4.5F, 11F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(0, 17).addBox(0F, 0F, -1F, 2F, 7F, 2F), PartPose.offsetAndRotation(4.5F, 11F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
