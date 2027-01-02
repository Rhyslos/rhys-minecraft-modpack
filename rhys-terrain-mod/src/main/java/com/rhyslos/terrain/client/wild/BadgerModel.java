package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the badger. It moves with {@link WildModel}. */
public final class BadgerModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-4.5F, -3.5F, -6.75F, 9, 7, 7)
                .texOffs(0, 0).addBox(-5.5F, -4.6F, -1, 11, 9, 8, new CubeDeformation(-0.25F)), PartPose.offset(0, 17.5F, 1.75F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-3, -3, -6.25F, 6, 6, 7)
                .texOffs(32, 21).addBox(-1.5F, -0.2F, -10, 3, 3, 4, new CubeDeformation(0.24F)), PartPose.offsetAndRotation(0, 17, -5, 0.105F, 0, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(54, 13).addBox(-1.1F, -1.75F, -0.5F, 2, 2, 1), PartPose.offset(-3, -2.5F, -1.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(54, 13).addBox(-0.9F, -1.75F, -0.5F, 2, 2, 1), PartPose.offset(3, -2.5F, -1.5F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(38, 13).addBox(-1.5F, -1.4F, -0.25F, 3, 3, 5, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 16, 8, -0.524F, 0, 0));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(46, 21).addBox(-1.45F, -1, -1.55F, 3, 4, 3)
                .texOffs(54, 16).addBox(-1.45F, 2, -2.75F, 3, 1, 1), PartPose.offset(-3.25F, 21, 5.75F));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(46, 21).addBox(-1.55F, -1, -1.55F, 3, 4, 3)
                .texOffs(54, 16).addBox(-1.55F, 2, -2.75F, 3, 1, 1), PartPose.offset(3.25F, 21, 5.75F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(32, 28).addBox(-1.5F, -1, -1.4F, 3, 4, 3, new CubeDeformation(0.04F))
                .texOffs(54, 18).addBox(-1.5F, 2, -2.45F, 3, 1, 1), PartPose.offset(-3, 21, -3));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(32, 28).addBox(-1.5F, -1, -1.4F, 3, 4, 3, new CubeDeformation(0.04F))
                .texOffs(54, 18).addBox(-1.5F, 2, -2.45F, 3, 1, 1), PartPose.offset(3, 21, -3));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
