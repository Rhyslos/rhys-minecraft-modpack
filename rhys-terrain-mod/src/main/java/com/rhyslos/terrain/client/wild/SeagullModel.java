package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the seagull. It moves with {@link WildModel}. */
public final class SeagullModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.9F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -4.25F, 5, 5, 9)
                .texOffs(22, 31).addBox(-2, -2.1F, -4.9F, 4, 4, 1, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, 17, 0, -0.105F, 0, 0));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-0.9F, -0.65F, -0.3F, 1, 4, 7)
                .texOffs(0, 25).addBox(-0.75F, -0.35F, 6.3F, 1, 3, 4, new CubeDeformation(-0.05F))
                .texOffs(0, 32).addBox(-0.4F, -0.1F, 9.8F, 1, 2, 3, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(-2.5F, -2, -3, 0, -0.052F, 0.052F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 14).addBox(-0.1F, -0.65F, -0.3F, 1, 4, 7)
                .texOffs(0, 25).addBox(-0.25F, -0.35F, 6.3F, 1, 3, 4, new CubeDeformation(-0.05F))
                .texOffs(0, 32).addBox(-0.6F, -0.1F, 9.8F, 1, 2, 3, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(2.5F, -2, -3, 0, 0.052F, -0.052F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.5F, -0.3F, 0.25F, 3, 1, 4, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, -0.9F, 4, -0.105F, 0, 0));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(16, 14).addBox(-2, -3.6F, -2, 4, 5, 4, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 15.5F, -3, 0.384F, 0, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(16, 23).addBox(-2, -2.9F, -3.7F, 4, 4, 4)
                .texOffs(10, 31).addBox(-1, -1.25F, -7.6F, 2, 2, 4, new CubeDeformation(-0.25F))
                .texOffs(28, 7).addBox(-0.5F, -0.125F, -7.45F, 1, 1, 1, new CubeDeformation(0.025F)), PartPose.offset(0, 12, -3.5F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-0.45F, -1.4F, -0.6F, 1, 6, 1, new CubeDeformation(-0.1F))
                .texOffs(22, 36).addBox(-0.95F, 3.75F, -2.8F, 2, 1, 3, new CubeDeformation(-0.25F))
                .texOffs(10, 25).addBox(-0.5F, 3.78F, -0.2F, 1, 1, 2, new CubeDeformation(-0.3F)), PartPose.offset(-1.25F, 19.5F, 0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(28, 0).addBox(-0.55F, -1.4F, -0.6F, 1, 6, 1, new CubeDeformation(-0.1F))
                .texOffs(22, 36).addBox(-1.05F, 3.75F, -2.8F, 2, 1, 3, new CubeDeformation(-0.25F))
                .texOffs(10, 25).addBox(-0.5F, 3.78F, -0.2F, 1, 1, 2, new CubeDeformation(-0.3F)), PartPose.offset(1.25F, 19.5F, 0.5F));
        return LayerDefinition.create(mesh, 32, 64);
    }
}
