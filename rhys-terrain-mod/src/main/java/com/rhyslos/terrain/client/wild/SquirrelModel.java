package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the squirrel. It moves with {@link WildModel}. */
public final class SquirrelModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.8F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -7.75F, -3, 5, 8, 5), PartPose.offsetAndRotation(0, 23, 1, 0.14F, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-3, -3.5F, -4.25F, 6, 5, 5, new CubeDeformation(-0.25F))
                .texOffs(18, 35).addBox(-2, -1.45F, -5.65F, 4, 3, 2, new CubeDeformation(-0.25F)), PartPose.offset(0, 15.25F, -1));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-0.5F, -1.8F, -0.6F, 1, 2, 1)
                .texOffs(4, 43).addBox(-0.5F, -3.5F, -0.6F, 1, 2, 1, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(-1.8F, -3.25F, -1, -0.105F, 0, -0.175F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(0, 43).addBox(-0.5F, -1.8F, -0.6F, 1, 2, 1)
                .texOffs(4, 43).addBox(-0.5F, -3.5F, -0.6F, 1, 2, 1, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(1.8F, -3.25F, -1, -0.105F, 0, 0.175F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(20, 8).addBox(-1.5F, -3.7F, 0, 3, 4, 3)
                .texOffs(0, 13).addBox(-2.5F, -10.25F, 0, 5, 8, 4, new CubeDeformation(0.04F)), PartPose.offsetAndRotation(0, 22.5F, 3, -0.244F, 0, 0));
        tail.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-2.5F, -4, -1.6F, 5, 4, 4)
                .texOffs(18, 40).addBox(-2, -4.4F, 2.4F, 4, 3, 2), PartPose.offsetAndRotation(0, -9.5F, 2, -0.314F, 0, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(20, 0).addBox(-1, -1.2F, -2, 2, 4, 4)
                .texOffs(18, 15).addBox(-0.85F, 2, -4.1F, 2, 1, 5), PartPose.offset(-2.5F, 21, 0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(20, 0).addBox(-1, -1.2F, -2, 2, 4, 4)
                .texOffs(18, 15).addBox(-1.15F, 2, -4.1F, 2, 1, 5), PartPose.offset(2.5F, 21, 0.5F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(22, 25).addBox(-0.45F, -0.15F, -2.8F, 1, 1, 3, new CubeDeformation(0.15F)), PartPose.offsetAndRotation(-2, 18, -2, -0.419F, 0, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(22, 25).addBox(-0.55F, -0.15F, -2.8F, 1, 1, 3, new CubeDeformation(0.15F)), PartPose.offsetAndRotation(2, 18, -2, -0.419F, 0, 0));
        root.addOrReplaceChild("nut", CubeListBuilder.create()
                .texOffs(22, 29).addBox(-1, -0.55F, -0.95F, 2, 2, 2, new CubeDeformation(-0.1F))
                .texOffs(18, 21).addBox(-1.5F, -1.25F, -1.45F, 3, 1, 3, new CubeDeformation(-0.1F)), PartPose.offset(0, 19.25F, -5.25F));
        return LayerDefinition.create(mesh, 32, 64);
    }
}
