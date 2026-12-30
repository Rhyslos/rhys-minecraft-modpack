package com.rhyslos.villagers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

public class VillagerRenderer extends MobRenderer<RhyVillager, VillagerModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Villagers.id("villager"), "main");
    private static final ResourceLocation GRAND_MASTER = Villagers.id("textures/entity/villager/grand_master_overlay.png");
    private static final ResourceLocation MARKER = Villagers.id("textures/gui/sprites/quest_marker.png");
    private static final Map<Job, ResourceLocation> TEXTURES = new EnumMap<>(Job.class);

    static {
        for (Job job : Job.values()) {
            TEXTURES.put(job, Villagers.id("textures/entity/villager/" + (job == Job.NONE ? "jobless" : job.id()) + ".png"));
        }
    }

    public VillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel(context.bakeLayer(LAYER)), 0.5F);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        addLayer(new GrandMasterLayer(this));
    }

    public static LayerDefinition layer() {
        return IllagerModel.createBodyLayer();
    }

    @Override
    public ResourceLocation getTextureLocation(RhyVillager villager) {
        return TEXTURES.get(villager.job());
    }

    @Override
    protected void scale(RhyVillager villager, PoseStack pose, float partialTick) {
        float size = villager.isBaby() ? 0.5F : 0.9375F;
        pose.scale(size, size, size);
    }

    @Override
    public void render(RhyVillager villager, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(villager, yaw, partialTick, pose, buffers, light);
        if (villager.needsHelp() && !villager.isSleeping() && !(Minecraft.getInstance().screen instanceof DialogueScreen)) {
            pose.pushPose();
            pose.translate(0, villager.getBbHeight() + 0.75 + Math.sin((villager.tickCount + partialTick) * 0.1) * 0.05, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(MARKER));
            PoseStack.Pose last = pose.last();
            float half = 0.3F;
            corner(buffer, last, -half, -half, 0, 1);
            corner(buffer, last, half, -half, 1, 1);
            corner(buffer, last, half, half, 1, 0);
            corner(buffer, last, -half, half, 0, 0);
            pose.popPose();
        }
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    @Override
    protected void renderNameTag(RhyVillager villager, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        super.renderNameTag(villager, VillagerNames.withJob(villager), pose, buffers, light, partialTick);
    }

    private static class GrandMasterLayer extends RenderLayer<RhyVillager, VillagerModel> {
        GrandMasterLayer(RenderLayerParent<RhyVillager, VillagerModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, RhyVillager villager, float walk, float speed, float partialTick, float age, float headYaw, float headPitch) {
            if (villager.tier() == 4 && !villager.isInvisible()) {
                renderColoredCutoutModel(getParentModel(), GRAND_MASTER, pose, buffers, light, villager, -1);
            }
        }
    }
}
