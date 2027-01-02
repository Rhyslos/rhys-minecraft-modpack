package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the beaver. It moves with {@link WildModel}. */
public final class BeaverModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-5, -3.5F, -7.75F, 10, 8, 7)
                .texOffs(0, 0).addBox(-5.5F, -5, -1.75F, 11, 10, 8)
                .texOffs(38, 9).addBox(-4, -2, 5.75F, 8, 6, 2), PartPose.offset(0, 17.5F, 1.75F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 18).addBox(-4, -4.75F, -6.25F, 8, 7, 7, new CubeDeformation(-0.25F))
                .texOffs(48, 32).addBox(-2.5F, -1.75F, -8, 5, 4, 2)
                .texOffs(58, 9).addBox(-1, 1.35F, -7.95F, 2, 2, 1, new CubeDeformation(-0.15F)), PartPose.offset(0, 17, -6));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(58, 12).addBox(-1.1F, -1.75F, -0.5F, 2, 2, 1), PartPose.offset(-3.5F, -4, -1.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(58, 12).addBox(-0.9F, -1.75F, -0.5F, 2, 2, 1), PartPose.offset(3.5F, -4, -1.5F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-2, -1, 0, 4, 2, 2)
                .texOffs(0, 33).addBox(-4, -0.4F, 1.5F, 8, 1, 9, new CubeDeformation(0.2F))
                .texOffs(12, 43).addBox(-3, -0.4F, 10.75F, 6, 1, 1, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, 21, 9, -0.052F, 0, 0));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-2, 2.25F, -3.5F, 4, 2, 7, new CubeDeformation(-0.25F))
                .texOffs(34, 32).addBox(-1.25F, -1, -2, 3, 4, 4, new CubeDeformation(0.04F)), PartPose.offset(-4.75F, 20, 5));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(38, 0).addBox(-2, 2.25F, -3.5F, 4, 2, 7, new CubeDeformation(-0.25F))
                .texOffs(34, 32).addBox(-1.75F, -1, -2, 3, 4, 4, new CubeDeformation(0.04F)), PartPose.offset(4.75F, 20, 5));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(48, 38).addBox(-1.5F, 2, -2, 3, 1, 4)
                .texOffs(34, 40).addBox(-0.95F, -1, -0.25F, 2, 3, 2), PartPose.offset(-3.25F, 21, -5.25F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(48, 38).addBox(-1.5F, 2, -2, 3, 1, 4)
                .texOffs(34, 40).addBox(-1.05F, -1, -0.25F, 2, 3, 2), PartPose.offset(3.25F, 21, -5.25F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
