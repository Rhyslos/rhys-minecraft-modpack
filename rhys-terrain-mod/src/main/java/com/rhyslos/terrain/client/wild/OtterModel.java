package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the otter. It moves with {@link WildModel}. */
public final class OtterModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3, -5.5F, 7, 6, 11, new CubeDeformation(-0.25F)), PartPose.offset(0, 18.75F, 3));
        PartDefinition chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2.5F, -2.7F, -8, 5, 5, 9, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0, 19, -1, -0.314F, 0, 0));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 14).addBox(-3, -3.5F, -5, 6, 5, 6)
                .texOffs(0, 26).addBox(-2, -1.5F, -6.75F, 4, 3, 2, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, -1, -7, 0.314F, 0, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(60, 14).addBox(-0.6F, -1.8F, -0.5F, 1, 2, 1), PartPose.offset(-3, -2, -1));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(60, 14).addBox(-0.4F, -1.8F, -0.5F, 1, 2, 1), PartPose.offset(3, -2, -1));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-1.5F, -1.8F, -0.4F, 3, 3, 6, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0, 19, 8, -0.244F, 0, 0));
        tail.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(18, 17).addBox(-1.5F, -1.8F, -0.1F, 3, 3, 5, new CubeDeformation(-0.2F))
                .texOffs(36, 25).addBox(-1, -1.3F, 4.8F, 2, 2, 4, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(0, 0, 5.5F, 0.209F, 0, 0));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(26, 25).addBox(-0.9F, -1, -1.45F, 2, 4, 3)
                .texOffs(48, 25).addBox(-1.45F, 2, -2.75F, 3, 1, 4), PartPose.offset(-2.5F, 21, 5.75F));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(26, 25).addBox(-1.1F, -1, -1.45F, 2, 4, 3)
                .texOffs(48, 25).addBox(-1.55F, 2, -2.75F, 3, 1, 4), PartPose.offset(2.5F, 21, 5.75F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(18, 25).addBox(-1.05F, -1.5F, -1.05F, 2, 6, 2)
                .texOffs(48, 30).addBox(-1.05F, 3.5F, -2.95F, 2, 1, 4, new CubeDeformation(0.04F)), PartPose.offset(-2.25F, 19.5F, -5.25F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(18, 25).addBox(-0.95F, -1.5F, -1.05F, 2, 6, 2)
                .texOffs(48, 30).addBox(-0.95F, 3.5F, -2.95F, 2, 1, 4, new CubeDeformation(0.04F)), PartPose.offset(2.25F, 19.5F, -5.25F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
