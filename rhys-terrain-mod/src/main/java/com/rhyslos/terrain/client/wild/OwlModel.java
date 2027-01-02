package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the owl. It moves with {@link WildModel}. */
public final class OwlModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.85F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-3.5F, -4.5F, -3, 7, 9, 6), PartPose.offset(0, 17.5F, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -4.5F, -6.95F, 9, 7, 8, new CubeDeformation(-0.25F))
                .texOffs(60, 0).addBox(-0.5F, -0.8F, -7.3F, 1, 2, 1, new CubeDeformation(-0.05F)), PartPose.offset(0, 11.25F, 2.75F));
        head.addOrReplaceChild("right_tuft", CubeListBuilder.create()
                .texOffs(54, 15).addBox(-1.05F, -2.7F, -0.5F, 2, 3, 1, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(-3, -4.05F, -5.35F, -0.175F, 0, -0.349F));
        head.addOrReplaceChild("left_tuft", CubeListBuilder.create().mirror()
                .texOffs(54, 15).addBox(-0.95F, -2.7F, -0.5F, 2, 3, 1, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(3, -4.05F, -5.35F, -0.175F, 0, 0.349F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-1.05F, 0, -2.1F, 1, 8, 5, new CubeDeformation(0.15F))
                .texOffs(46, 15).addBox(-1, 7.6F, 0.6F, 1, 2, 3), PartPose.offsetAndRotation(-3.5F, 13, 0, -0.07F, 0, 0.07F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 15).addBox(0.05F, 0, -2.1F, 1, 8, 5, new CubeDeformation(0.15F))
                .texOffs(46, 15).addBox(0, 7.6F, 0.6F, 1, 2, 3), PartPose.offsetAndRotation(3.5F, 13, 0, -0.07F, 0, -0.07F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(12, 15).addBox(-2.5F, -0.9F, -0.7F, 5, 5, 1, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, 20, 3, 0.419F, 0, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(36, 15).addBox(-1.05F, -1.25F, -1.4F, 2, 2, 3, new CubeDeformation(-0.2F))
                .texOffs(24, 15).addBox(-1.05F, 0.3F, -2.7F, 2, 1, 4, new CubeDeformation(-0.05F)), PartPose.offset(-1.75F, 22.75F, -0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(36, 15).addBox(-0.95F, -1.25F, -1.4F, 2, 2, 3, new CubeDeformation(-0.2F))
                .texOffs(24, 15).addBox(-0.95F, 0.3F, -2.7F, 2, 1, 4, new CubeDeformation(-0.05F)), PartPose.offset(1.75F, 22.75F, -0.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
