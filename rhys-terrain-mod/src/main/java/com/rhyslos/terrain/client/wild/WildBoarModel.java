package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the wild boar. It moves with {@link WildModel}. */
public final class WildBoarModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.5F, -6, -9.25F, 11, 12, 10)
                .texOffs(0, 22).addBox(-5, -4, 0.25F, 10, 10, 9, new CubeDeformation(0.04F)), PartPose.offset(0, 11.75F, 0.25F));
        root.addOrReplaceChild("mane", CubeListBuilder.create()
                .texOffs(30, 41).addBox(-1.5F, -2.7F, -1, 3, 3, 12)
                .texOffs(42, 21).addBox(-1, -0.6F, 10.5F, 2, 2, 6), PartPose.offsetAndRotation(0, 7, -9, 0.105F, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-4, -4.25F, -7, 8, 9, 7)
                .texOffs(42, 11).addBox(-2, 0.1F, -12.9F, 4, 4, 6, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0, 12, -8, 0.244F, 0, 0));
        head.addOrReplaceChild("right_tusk", CubeListBuilder.create()
                .texOffs(60, 7).addBox(-0.7F, -2.6F, -0.5F, 1, 3, 1), PartPose.offsetAndRotation(-2.3F, 3.4F, -10.5F, 0, 0, -0.384F));
        head.addOrReplaceChild("left_tusk", CubeListBuilder.create().mirror()
                .texOffs(60, 7).addBox(-0.3F, -2.6F, -0.5F, 1, 3, 1), PartPose.offsetAndRotation(2.3F, 3.4F, -10.5F, 0, 0, 0.384F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(50, 36).addBox(-1.8F, -3.9F, -0.5F, 3, 4, 1), PartPose.offsetAndRotation(-2.8F, -3.5F, -1.5F, -0.14F, 0, -0.384F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(50, 36).addBox(-1.2F, -3.9F, -0.5F, 3, 4, 1), PartPose.offsetAndRotation(2.8F, -3.5F, -1.5F, -0.14F, 0, 0.384F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-0.5F, -0.75F, -0.2F, 1, 6, 1)
                .texOffs(38, 37).addBox(-1, 4.5F, -0.7F, 2, 2, 2, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 9.5F, 9.4F, 0.244F, 0, 0));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(42, 0).addBox(-1.95F, -1, -2.6F, 4, 6, 5, new CubeDeformation(-0.2F))
                .texOffs(50, 29).addBox(-1.4F, 4.15F, -1.5F, 3, 4, 3, new CubeDeformation(-0.15F)), PartPose.offset(-3.25F, 16, 7));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(42, 0).addBox(-2.05F, -1, -2.6F, 4, 6, 5, new CubeDeformation(-0.2F))
                .texOffs(50, 29).addBox(-1.6F, 4.15F, -1.5F, 3, 4, 3, new CubeDeformation(-0.15F)), PartPose.offset(3.25F, 16, 7));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(38, 29).addBox(-1.55F, -1, -1.45F, 3, 5, 3, new CubeDeformation(0.2F))
                .texOffs(30, 56).addBox(-1.5F, 3.15F, -1.35F, 3, 4, 3, new CubeDeformation(-0.15F)), PartPose.offset(-3.25F, 17, -5.75F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(38, 29).addBox(-1.45F, -1, -1.45F, 3, 5, 3, new CubeDeformation(0.2F))
                .texOffs(30, 56).addBox(-1.5F, 3.15F, -1.35F, 3, 4, 3, new CubeDeformation(-0.15F)), PartPose.offset(3.25F, 17, -5.75F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
