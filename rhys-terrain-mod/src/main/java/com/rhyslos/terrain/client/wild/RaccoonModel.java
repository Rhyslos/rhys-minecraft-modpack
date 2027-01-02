package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the raccoon. It moves with {@link WildModel}. */
public final class RaccoonModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-3.5F, -3.25F, -5.5F, 7, 7, 5)
                .texOffs(0, 0).addBox(-4.5F, -3.95F, -1.25F, 9, 8, 7, new CubeDeformation(-0.25F)), PartPose.offset(0, 16.5F, 0.5F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-4.5F, -4.4F, -5.25F, 9, 7, 6, new CubeDeformation(-0.25F))
                .texOffs(14, 55).addBox(-1.5F, -0.65F, -7.75F, 3, 3, 3, new CubeDeformation(-0.15F)), PartPose.offset(0, 15.25F, -5));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(26, 28).addBox(-1.1F, -2.6F, -0.6F, 2, 3, 1), PartPose.offsetAndRotation(-2.8F, -3.75F, -2, 0, 0, -0.209F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(26, 28).addBox(-0.9F, -2.6F, -0.6F, 2, 3, 1), PartPose.offsetAndRotation(2.8F, -3.75F, -2, 0, 0, 0.209F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-2, -2, -0.4F, 4, 4, 3)
                .texOffs(0, 28).addBox(-2.5F, -2.5F, 2, 5, 5, 8, new CubeDeformation(-0.2F))
                .texOffs(0, 60).addBox(-1.5F, -1.5F, 10, 3, 3, 2), PartPose.offsetAndRotation(0, 16, 6, 0.454F, 0, 0));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(24, 41).addBox(-1, -1.2F, -1, 2, 5, 2, new CubeDeformation(0.2F))
                .texOffs(26, 32).addBox(-0.95F, 3, -2.3F, 2, 1, 1), PartPose.offset(-2.5F, 20, 4));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(24, 41).addBox(-1, -1.2F, -1, 2, 5, 2, new CubeDeformation(0.2F))
                .texOffs(26, 32).addBox(-1.05F, 3, -2.3F, 2, 1, 1), PartPose.offset(2.5F, 20, 4));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(24, 48).addBox(-1.1F, -1.1F, -1.1F, 2, 5, 2, new CubeDeformation(0.1F))
                .texOffs(26, 34).addBox(-1.05F, 3, -2.3F, 2, 1, 1), PartPose.offset(-2, 20, -3.25F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(24, 48).addBox(-0.9F, -1.1F, -1.1F, 2, 5, 2, new CubeDeformation(0.1F))
                .texOffs(26, 34).addBox(-0.95F, 3, -2.3F, 2, 1, 1), PartPose.offset(2, 20, -3.25F));
        return LayerDefinition.create(mesh, 32, 128);
    }
}
