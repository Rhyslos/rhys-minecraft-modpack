package com.rhyslos.survival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.Bags;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The backpack on a player's back. */
public class BackpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "backpack"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "textures/entity/backpack.png");

    private final ModelPart backpack;

    public BackpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer, EntityModelSet models) {
        super(renderer);
        backpack = models.bakeLayer(MODEL);
    }

    public static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("bag", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, 1, 3, 8, 10, 4)
                .texOffs(24, 0).addBox(-3, 5, 7, 6, 5, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick,
                       float age, float headYaw, float headPitch) {
        if (player.isInvisible() || PlayerLooks.received(player, Bags.LOOK) == 0) {
            return;
        }
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        backpack.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
