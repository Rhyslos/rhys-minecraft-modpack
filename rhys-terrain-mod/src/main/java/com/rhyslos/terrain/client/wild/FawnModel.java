package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the fawn. It moves with {@link WildModel}. */
public final class FawnModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.55F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -5, -9, 9, 10, 9)
                .texOffs(0, 19).addBox(-4, -4.5F, 0, 8, 9, 9), PartPose.offset(0, 5.75F, 0));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(56, 11).addBox(-1.5F, 0, -0.2F, 3, 5, 1, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0, 2, 9, 0.384F, 0, 0));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2.5F, -12, -3, 5, 14, 5), PartPose.offsetAndRotation(0, 5, -7, 0.524F, 0, 0));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 19).addBox(-3, -4, -5, 6, 6, 7)
                .texOffs(8, 37).addBox(-2, -2, -10, 4, 4, 5), PartPose.offsetAndRotation(0, -11, -1, -0.419F, 0, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(50, 43).addBox(-5, -2, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(-2.6F, -2.5F, 0.5F, 0, 0.349F, 0.419F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(50, 43).addBox(0, -2, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(2.6F, -2.5F, 0.5F, 0, -0.349F, -0.419F));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(34, 32).addBox(-1.55F, -1, -2.6F, 3, 8, 5)
                .texOffs(56, 0).addBox(-1.05F, 5.8F, -0.6F, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offset(-2.75F, 9, 7));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(34, 32).addBox(-1.45F, -1, -2.6F, 3, 8, 5)
                .texOffs(56, 0).addBox(-0.95F, 5.8F, -0.6F, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offset(2.75F, 9, 7));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(50, 32).addBox(-1.4F, -1, -1.4F, 3, 8, 3, new CubeDeformation(-0.1F))
                .texOffs(0, 37).addBox(-0.9F, 5.8F, -0.9F, 2, 8, 2, new CubeDeformation(0.2F)), PartPose.offset(-3, 10, -6.5F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(50, 32).addBox(-1.6F, -1, -1.4F, 3, 8, 3, new CubeDeformation(-0.1F))
                .texOffs(0, 37).addBox(-1.1F, 5.8F, -0.9F, 2, 8, 2, new CubeDeformation(0.2F)), PartPose.offset(3, 10, -6.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
