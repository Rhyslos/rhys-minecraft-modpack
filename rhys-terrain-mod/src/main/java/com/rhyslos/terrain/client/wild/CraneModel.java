package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the crane. It moves with {@link WildModel}. */
public final class CraneModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.9F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -3.75F, -6.5F, 8, 7, 12, new CubeDeformation(-0.25F))
                .texOffs(24, 19).addBox(-2.5F, -2.8F, -7.7F, 5, 5, 2, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 6, 0, -0.14F, 0, 0));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-0.8F, -1.2F, -1, 1, 5, 10)
                .texOffs(18, 26).addBox(-0.55F, -0.8F, 9, 1, 4, 3, new CubeDeformation(-0.05F)), PartPose.offsetAndRotation(-3.5F, -2, -4, 0, -0.035F, 0.035F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(40, 0).addBox(-0.2F, -1.2F, -1, 1, 5, 10)
                .texOffs(18, 26).addBox(-0.45F, -0.8F, 9, 1, 4, 3, new CubeDeformation(-0.05F)), PartPose.offsetAndRotation(3.5F, -2, -4, 0, 0.035F, -0.035F));
        body.addOrReplaceChild("plume", CubeListBuilder.create()
                .texOffs(4, 19).addBox(-3, -1.6F, 0.25F, 6, 3, 4, new CubeDeformation(0.2F))
                .texOffs(50, 26).addBox(0.4F, -0.3F, 4.2F, 2, 2, 3, new CubeDeformation(0.1F))
                .texOffs(26, 26).addBox(-2.4F, -0.3F, 3.9F, 2, 2, 4, new CubeDeformation(0.1F))
                .texOffs(26, 32).addBox(-1, -1.4F, 4.2F, 2, 2, 2), PartPose.offsetAndRotation(0, -2, 4, -0.384F, 0, 0));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(40, 15).addBox(-1.5F, -7, -1.5F, 3, 8, 3), PartPose.offsetAndRotation(0, 5, -6, 0.489F, 0, 0));
        PartDefinition neck2 = neck.addOrReplaceChild("neck_2", CubeListBuilder.create()
                .texOffs(52, 15).addBox(-1, -8.75F, -1, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0, -6.5F, 0, -0.524F, 0, 0));
        neck2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(4, 26).addBox(-1.5F, -2.6F, -2.3F, 3, 3, 4, new CubeDeformation(0.1F))
                .texOffs(38, 26).addBox(-0.5F, -1.1F, -7.75F, 1, 1, 5, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, -8.5F, 0, 0.035F, 0, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(60, 15).addBox(-0.65F, -0.75F, -0.5F, 1, 8, 1, new CubeDeformation(0.05F))
                .texOffs(60, 24).addBox(-0.7F, 6.8F, -0.5F, 1, 1, 1, new CubeDeformation(0.2F))
                .texOffs(0, 19).addBox(-0.65F, 7.05F, -0.5F, 1, 8, 1, new CubeDeformation(-0.05F))
                .texOffs(50, 31).addBox(-1.1F, 14.2F, -3.15F, 2, 1, 3, new CubeDeformation(-0.2F))
                .texOffs(34, 32).addBox(-0.65F, 14.23F, 0.05F, 1, 1, 2, new CubeDeformation(-0.25F)), PartPose.offset(-1.5F, 9, 0.75F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(60, 15).addBox(-0.35F, -0.75F, -0.5F, 1, 8, 1, new CubeDeformation(0.05F))
                .texOffs(60, 24).addBox(-0.3F, 6.8F, -0.5F, 1, 1, 1, new CubeDeformation(0.2F))
                .texOffs(0, 19).addBox(-0.35F, 7.05F, -0.5F, 1, 8, 1, new CubeDeformation(-0.05F))
                .texOffs(50, 31).addBox(-0.9F, 14.2F, -3.15F, 2, 1, 3, new CubeDeformation(-0.2F))
                .texOffs(34, 32).addBox(-0.35F, 14.23F, 0.05F, 1, 1, 2, new CubeDeformation(-0.25F)), PartPose.offset(1.5F, 9, 0.75F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
