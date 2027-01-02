package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the stag. It moves with {@link WildModel}. */
public final class StagModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 1F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -5, -9, 9, 10, 9)
                .texOffs(0, 19).addBox(-4, -4.5F, 0, 8, 9, 9), PartPose.offset(0, 5.75F, 0));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(56, 11).addBox(-1.5F, 0, -0.2F, 3, 5, 1, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0, 2, 9, 0.384F, 0, 0));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2.5F, -12, -3, 5, 14, 5)
                .texOffs(34, 19).addBox(-3.5F, -5, -4, 7, 8, 7), PartPose.offsetAndRotation(0, 5, -7, 0.524F, 0, 0));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 34).addBox(-3, -4, -5, 6, 6, 7)
                .texOffs(44, 47).addBox(-2, -2, -10, 4, 4, 5), PartPose.offsetAndRotation(0, -11, -1, -0.419F, 0, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(44, 56).addBox(-5, -2, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(-2.6F, -2.5F, 0.5F, 0, 0.349F, 0.14F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(44, 56).addBox(0, -2, -0.5F, 5, 3, 1), PartPose.offsetAndRotation(2.6F, -2.5F, 0.5F, 0, -0.349F, -0.14F));
        PartDefinition rightAntler = head.addOrReplaceChild("right_antler", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-1.15F, -8, -0.95F, 2, 9, 2, new CubeDeformation(-0.25F)), PartPose.offsetAndRotation(-1.6F, -4, -2, -0.209F, 0, -0.593F));
        rightAntler.addOrReplaceChild("right_antler_2", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-0.5F, -0.5F, -5.75F, 1, 1, 6), PartPose.offsetAndRotation(-0.1F, -1.5F, 0, -0.663F, 0.14F, 0));
        rightAntler.addOrReplaceChild("right_antler_3", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-0.5F, -0.5F, -4.75F, 1, 1, 5), PartPose.offsetAndRotation(-0.1F, -5, 0, -0.559F, 0.436F, 0));
        PartDefinition rightAntler4 = rightAntler.addOrReplaceChild("right_antler_4", CubeListBuilder.create()
                .texOffs(60, 34).addBox(-0.55F, -8, -0.45F, 1, 8, 1, new CubeDeformation(0.15F)), PartPose.offsetAndRotation(-0.1F, -7, 0, 0.244F, 0, 0.733F));
        rightAntler4.addOrReplaceChild("right_antler_5", CubeListBuilder.create()
                .texOffs(28, 37).addBox(-0.5F, -5, -0.5F, 1, 5, 1), PartPose.offsetAndRotation(0, -3, 0, 0, 0, -0.908F));
        rightAntler4.addOrReplaceChild("right_antler_6", CubeListBuilder.create()
                .texOffs(14, 54).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -7, 0, 0.524F, 0, -0.524F));
        rightAntler4.addOrReplaceChild("right_antler_7", CubeListBuilder.create()
                .texOffs(18, 54).addBox(-0.5F, -3.75F, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -7, 0, -0.349F, 0, 0.384F));
        PartDefinition leftAntler = head.addOrReplaceChild("left_antler", CubeListBuilder.create().mirror()
                .texOffs(56, 0).addBox(-0.85F, -8, -0.95F, 2, 9, 2, new CubeDeformation(-0.25F)), PartPose.offsetAndRotation(1.6F, -4, -2, -0.209F, 0, 0.593F));
        leftAntler.addOrReplaceChild("left_antler_2", CubeListBuilder.create().mirror()
                .texOffs(0, 50).addBox(-0.5F, -0.5F, -5.75F, 1, 1, 6), PartPose.offsetAndRotation(0.1F, -1.5F, 0, -0.663F, -0.14F, 0));
        leftAntler.addOrReplaceChild("left_antler_3", CubeListBuilder.create().mirror()
                .texOffs(16, 48).addBox(-0.5F, -0.5F, -4.75F, 1, 1, 5), PartPose.offsetAndRotation(0.1F, -5, 0, -0.559F, -0.436F, 0));
        PartDefinition leftAntler4 = leftAntler.addOrReplaceChild("left_antler_4", CubeListBuilder.create().mirror()
                .texOffs(60, 34).addBox(-0.45F, -8, -0.45F, 1, 8, 1, new CubeDeformation(0.15F)), PartPose.offsetAndRotation(0.1F, -7, 0, 0.244F, 0, -0.733F));
        leftAntler4.addOrReplaceChild("left_antler_5", CubeListBuilder.create().mirror()
                .texOffs(28, 37).addBox(-0.5F, -5, -0.5F, 1, 5, 1), PartPose.offsetAndRotation(0, -3, 0, 0, 0, 0.908F));
        leftAntler4.addOrReplaceChild("left_antler_6", CubeListBuilder.create().mirror()
                .texOffs(14, 54).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -7, 0, 0.524F, 0, 0.524F));
        leftAntler4.addOrReplaceChild("left_antler_7", CubeListBuilder.create().mirror()
                .texOffs(18, 54).addBox(-0.5F, -3.75F, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -7, 0, -0.349F, 0, -0.384F));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.55F, -1, -2.6F, 3, 8, 5)
                .texOffs(28, 47).addBox(-1.05F, 5.8F, -0.6F, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offset(-2.75F, 9, 7));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(0, 37).addBox(-1.45F, -1, -2.6F, 3, 8, 5)
                .texOffs(28, 47).addBox(-0.95F, 5.8F, -0.6F, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offset(2.75F, 9, 7));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(16, 37).addBox(-1.4F, -1, -1.4F, 3, 8, 3, new CubeDeformation(-0.1F))
                .texOffs(36, 47).addBox(-0.9F, 5.8F, -0.9F, 2, 8, 2, new CubeDeformation(0.2F)), PartPose.offset(-3, 10, -6.5F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(16, 37).addBox(-1.6F, -1, -1.4F, 3, 8, 3, new CubeDeformation(-0.1F))
                .texOffs(36, 47).addBox(-1.1F, 5.8F, -0.9F, 2, 8, 2, new CubeDeformation(0.2F)), PartPose.offset(3, 10, -6.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
