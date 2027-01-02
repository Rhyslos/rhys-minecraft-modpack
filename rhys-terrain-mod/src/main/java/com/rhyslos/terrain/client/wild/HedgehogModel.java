package com.rhyslos.terrain.client.wild;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the hedgehog. It moves with {@link WildModel}. */
public final class HedgehogModel {
    /** How big the renderer should draw it. */
    public static final float SCALE = 0.85F;

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -2.7F, -4.4F, 8, 5, 9, new CubeDeformation(0.1F))
                .texOffs(34, 0).addBox(-3.5F, 2, -4, 7, 1, 8), PartPose.offset(0, 20, 0.5F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 9).addBox(-2.5F, -2.9F, -2.6F, 5, 4, 3)
                .texOffs(50, 9).addBox(-1.5F, -1.6F, -4.35F, 3, 3, 2, new CubeDeformation(-0.15F))
                .texOffs(60, 13).addBox(-0.5F, -1.1F, -5, 1, 1, 1), PartPose.offset(0, 21.5F, -4));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-1.1F, -1.8F, -0.6F, 2, 2, 1, new CubeDeformation(-0.1F)), PartPose.offset(-2.5F, -2, -0.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(0, 14).addBox(-0.9F, -1.8F, -0.6F, 2, 2, 1, new CubeDeformation(-0.1F)), PartPose.offset(2.5F, -2, -0.5F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(6, 14).addBox(-0.55F, -0.7F, -1.1F, 1, 1, 2, new CubeDeformation(0.2F)), PartPose.offset(-2.25F, 23.5F, -2.5F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().mirror()
                .texOffs(6, 14).addBox(-0.45F, -0.7F, -1.1F, 1, 1, 2, new CubeDeformation(0.2F)), PartPose.offset(2.25F, 23.5F, -2.5F));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(12, 14).addBox(-0.55F, -0.7F, -0.9F, 1, 1, 2, new CubeDeformation(0.2F)), PartPose.offset(-2.25F, 23.5F, 3));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().mirror()
                .texOffs(12, 14).addBox(-0.45F, -0.7F, -0.9F, 1, 1, 2, new CubeDeformation(0.2F)), PartPose.offset(2.25F, 23.5F, 3));
        root.addOrReplaceChild("quills", CubeListBuilder.create()
                .texOffs(60, 9).addBox(1.978F, -2.065F, -5.136F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.312F, -3.114F, -4.042F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.978F, -4.429F, -3.289F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.312F, -5.478F, -2.195F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.978F, -6.793F, -1.442F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.312F, -7.842F, -0.348F, 1, 3, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.908F, 0, 0.314F));
        root.addOrReplaceChild("quills_2", CubeListBuilder.create()
                .texOffs(60, 9).addBox(0.97F, -1.65F, -4.605F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.278F, -2.765F, -3.595F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.97F, -4.014F, -2.758F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.278F, -5.129F, -1.748F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.97F, -6.378F, -0.911F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.278F, -7.493F, 0.099F, 1, 3, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.908F, 0, 0.157F));
        root.addOrReplaceChild("quills_3", CubeListBuilder.create()
                .texOffs(60, 9).addBox(-0.15F, -1.487F, -4.396F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.85F, -2.669F, -3.472F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.15F, -3.851F, -2.549F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.85F, -5.033F, -1.625F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.15F, -6.215F, -0.702F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.85F, -7.397F, 0.222F, 1, 3, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.908F, 0, 0));
        root.addOrReplaceChild("quills_4", CubeListBuilder.create()
                .texOffs(60, 9).addBox(-1.278F, -1.583F, -4.519F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.97F, -2.832F, -3.681F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.278F, -3.947F, -2.672F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.97F, -5.196F, -1.834F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.278F, -6.311F, -0.825F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.97F, -7.56F, 0.013F, 1, 3, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.908F, 0, -0.157F));
        root.addOrReplaceChild("quills_5", CubeListBuilder.create()
                .texOffs(60, 9).addBox(-2.312F, -1.932F, -4.965F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.978F, -3.247F, -4.212F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.312F, -4.296F, -3.118F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.978F, -5.611F, -2.365F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.312F, -6.66F, -1.271F, 1, 3, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.978F, -7.975F, -0.518F, 1, 3, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.908F, 0, -0.314F));
        root.addOrReplaceChild("quills_6", CubeListBuilder.create()
                .texOffs(60, 9).addBox(-3.468F, -1.987F, -4.657F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -2.44F, -5.037F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -2.893F, -5.418F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.468F, -2.951F, -3.508F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -3.404F, -3.888F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -3.858F, -4.269F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.468F, -3.915F, -2.359F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -4.368F, -2.739F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -4.822F, -3.119F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.468F, -4.879F, -1.21F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -5.333F, -1.59F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -5.786F, -1.97F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.468F, -5.843F, -0.061F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -6.297F, -0.441F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -6.75F, -0.821F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.468F, -6.808F, 1.089F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2.255F, -7.261F, 0.708F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-1.041F, -7.714F, 0.328F, 1, 2, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.698F, 0, -1.117F));
        root.addOrReplaceChild("quills_7", CubeListBuilder.create()
                .texOffs(60, 9).addBox(2.468F, -1.987F, -4.657F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -2.44F, -5.037F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -2.893F, -5.418F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.468F, -2.951F, -3.508F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -3.404F, -3.888F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -3.858F, -4.269F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.468F, -3.915F, -2.359F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -4.368F, -2.739F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -4.822F, -3.119F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.468F, -4.879F, -1.21F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -5.333F, -1.59F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -5.786F, -1.97F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.468F, -5.843F, -0.061F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -6.297F, -0.441F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -6.75F, -0.821F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.468F, -6.808F, 1.089F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1.255F, -7.261F, 0.708F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(0.041F, -7.714F, 0.328F, 1, 2, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -0.698F, 0, 1.117F));
        root.addOrReplaceChild("quills_8", CubeListBuilder.create()
                .texOffs(60, 9).addBox(2.5F, -6.116F, 1.994F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.5F, -6.442F, 0.684F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(2.5F, -6.769F, -0.626F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1, -6.116F, 1.994F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1, -6.442F, 0.684F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(1, -6.769F, -0.626F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.5F, -6.116F, 1.994F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.5F, -6.442F, 0.684F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-0.5F, -6.769F, -0.626F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2, -6.116F, 1.994F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2, -6.442F, 0.684F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-2, -6.769F, -0.626F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.5F, -6.116F, 1.994F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.5F, -6.442F, 0.684F, 1, 2, 1, new CubeDeformation(-0.15F))
                .texOffs(60, 9).addBox(-3.5F, -6.769F, -0.626F, 1, 2, 1, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(0, 20, 0, -1.326F, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
