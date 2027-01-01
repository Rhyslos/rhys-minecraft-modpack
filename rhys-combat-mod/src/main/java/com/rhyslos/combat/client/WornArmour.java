package com.rhyslos.combat.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.combat.CombatClientConfig;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.armour.ArmourRecipe;
import com.rhyslos.combat.armour.Kind;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.client.ArmourShapes.Colours;
import com.rhyslos.combat.client.ArmourShapes.Shape;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.network.PlayerLooks;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;
import java.util.Objects;

/** Draws armour piece by piece on anyone who wears it, on armour stands, on your own arm and in menus. */
public final class WornArmour {
    private static final ResourceLocation PIECES = ResourceLocation.fromNamespaceAndPath(RhyMods.BLACKSMITHING, "pieces");
    private static final ResourceLocation LINING = ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "lining");
    private static final ResourceLocation LINING_KIND = ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "lining_kind");
    private static final ResourceLocation BACKPACK = ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "backpack");
    private static final int SHEEPSKIN = 0xFFF6ECD6;
    private static final int FUR = 0xFF8A6342;

    private WornArmour() {
    }

    private static boolean isOn() {
        return CombatClientConfig.NEW_ARMOUR.get();
    }

    /** What's on this part of the body, also when it's only hanging on an armour stand. */
    static List<Part> parts(ItemStack stack) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(PIECES);
        if (type != null && stack.get(type) instanceof ItemContainerContents pieces) {
            return pieces.nonEmptyStream().map(Armour::piece).filter(Objects::nonNull).toList();
        }
        return Armour.parts(stack);
    }

    private static boolean draws(LivingEntity wearer, EquipmentSlot slot) {
        return isOn() && !wearer.isBaby() && !parts(wearer.getItemBySlot(slot)).isEmpty();
    }

    /** The outer layer of a skin would stick out through armour that's close to the body. */
    public static boolean hides(LivingEntity wearer, EquipmentSlot slot, Piece... pieces) {
        return draws(wearer, slot) && parts(wearer.getItemBySlot(slot)).stream().anyMatch(part -> pieces.length == 0 || List.of(pieces).contains(part.piece()));
    }

    private static Colours colours(Part part, ItemStack armour, LivingEntity wearer) {
        ItemStack chest = wearer == null ? ItemStack.EMPTY : wearer.getItemBySlot(EquipmentSlot.CHEST);
        return new Colours(part.metal().colour, 0xFF000000 | chest.getOrDefault(ModComponents.CAPE, ArmourRecipe.PLAIN_CAPE), lining(armour));
    }

    /** The colour of the warm lining, or 0 without one. */
    private static int lining(ItemStack armour) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(LINING);
        if (type == null || !armour.has(type)) {
            return 0;
        }
        DataComponentType<?> kind = BuiltInRegistries.DATA_COMPONENT_TYPE.get(LINING_KIND);
        return kind != null && "sheep".equals(armour.get(kind)) ? SHEEPSKIN : FUR;
    }

    private static Shape shape(Part part) {
        Shape shape = ArmourShapes.get(part.piece().getSerializedName(), part.shape());
        return shape != null ? shape : ArmourShapes.get(part.piece().getSerializedName(), part.piece().basicShape(part.kind()));
    }

    /** @return false when it should be drawn the way Minecraft does it */
    public static boolean draw(PoseStack pose, MultiBufferSource buffers, LivingEntity wearer, EquipmentSlot slot, int light, HumanoidModel<?> model, float partialTick) {
        if (slot == EquipmentSlot.LEGS && !wearer.isBaby()) {
            ArcheryClient.drawWorn(pose, buffers, wearer, model, light);
        }
        ItemStack armour = wearer.getItemBySlot(slot);
        boolean known = draws(wearer, slot);
        if (known) {
            for (Part part : parts(armour)) {
                if (part.piece() == Piece.VISOR || part.piece().armour.getSlot() != slot) {
                    continue;
                }
                boolean slim = wearer instanceof AbstractClientPlayer player && player.getSkin().model() == PlayerSkin.Model.SLIM;
                switch (part.piece()) {
                    case HELMET -> on(pose, buffers, model.head, 0, -4, true, part, armour, wearer, light);
                    case BREASTPLATE -> on(pose, buffers, model.body, 0, 6, true, part, armour, wearer, light);
                    case PAULDRONS, GAUNTLETS -> {
                        on(pose, buffers, model.leftArm, slim ? 0.5F : 1, 4, true, part, armour, wearer, light);
                        on(pose, buffers, model.rightArm, slim ? -0.5F : -1, 4, false, part, armour, wearer, light);
                    }
                    default -> {
                        on(pose, buffers, model.leftLeg, 0, 6, true, part, armour, wearer, light);
                        on(pose, buffers, model.rightLeg, 0, 6, false, part, armour, wearer, light);
                    }
                }
            }
        }
        if (slot == EquipmentSlot.CHEST && armour.has(ModComponents.CAPE) && !wearer.isBaby()) {
            cape(pose, buffers, wearer, armour, model, light, partialTick);
        }
        return known;
    }

    /** Draws one piece, and its lining, on a part of the body. The numbers are from where that part turns to the middle of it. */
    private static void on(PoseStack pose, MultiBufferSource buffers, ModelPart limb, float middleX, float middleY, boolean left, Part part, ItemStack armour, LivingEntity wearer, int light) {
        pose.pushPose();
        limb.translateAndRotate(pose);
        Bend bend = Bend.of(limb);
        if (bend == null) {
            pose.translate(middleX / 16, middleY / 16, 0);
        }
        if (!left) {
            // A hair bigger, so the two legs don't flicker where they touch.
            pose.scale(1.004F, 1.004F, 1.004F);
        }
        Colours colours = colours(part, armour, wearer);
        shape(shape(part), left, pose, buffers, armour, light, colours, bend, middleX / 16, middleY / 16);
        if (colours.lining() != 0 && part.kind() != Kind.LEATHER) {
            shape(ArmourShapes.get("lining", part.piece().getSerializedName()), left, pose, buffers, armour, light, colours, bend, middleX / 16, middleY / 16);
        }
        pose.popPose();
    }

    private static void shape(Shape shape, boolean left, PoseStack pose, MultiBufferSource buffers, ItemStack armour, int light, Colours colours, Bend bend, float middleX, float middleY) {
        if (shape != null) {
            shape.draw(left, pose.last(), ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(shape.texture()), armour.hasFoil()), light, colours, bend, middleX, middleY);
        }
    }

    // The cape

    private static void cape(PoseStack pose, MultiBufferSource buffers, LivingEntity wearer, ItemStack armour, HumanoidModel<?> model, int light, float partialTick) {
        Colours colours = new Colours(-1, 0xFF000000 | armour.getOrDefault(ModComponents.CAPE, ArmourRecipe.PLAIN_CAPE), 0);
        pose.pushPose();
        model.body.translateAndRotate(pose);
        pose.translate(0, 6 / 16F, 0);
        cloth("collar", pose, buffers, light, colours);
        if (isOn() && parts(armour).stream().anyMatch(part -> part.shape().equals("one_shoulder"))) {
            cloth("one_shoulder", pose, buffers, light, colours);
        }
        pose.translate(0, -5 / 16F, 3.1F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(swing(wearer, partialTick)));
        cloth("cape", pose, buffers, light, colours);
        pose.popPose();
    }

    private static void cloth(String name, PoseStack pose, MultiBufferSource buffers, int light, Colours colours) {
        Shape shape = ArmourShapes.get("cape", name);
        if (shape != null) {
            shape.draw(true, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(shape.texture())), light, colours);
        }
    }

    /** How far out the cape swings. It follows a little after the player. */
    private static float swing(LivingEntity wearer, float partialTick) {
        float swing = 6 + Math.min(wearer.walkAnimation.speed(partialTick), 1) * 12;
        if (wearer instanceof AbstractClientPlayer player) {
            double behindX = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX());
            double behindY = Mth.lerp(partialTick, player.yCloakO, player.yCloak) - Mth.lerp(partialTick, player.yo, player.getY());
            double behindZ = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
            float facing = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
            double back = behindX * Mth.sin(facing) - behindZ * Mth.cos(facing);
            swing = 6 + (float) Mth.clamp(back * 50, 0, 75) + (float) Mth.clamp(behindY * 10, -4, 32);
        }
        if (wearer.isCrouching()) {
            swing += 12;
        }
        if (wearer.isPassenger()) {
            swing = Math.max(swing, 40);
        }
        // A backpack holds it down.
        return wearer instanceof Player player && PlayerLooks.received(player, BACKPACK) != 0 ? Math.min(swing, 5) : Math.min(swing, 100);
    }

    // Other places

    /** Your own arm in first person. */
    public static void drawArm(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart arm, boolean left, int light) {
        if (!draws(player, EquipmentSlot.CHEST)) {
            return;
        }
        ItemStack armour = player.getItemBySlot(EquipmentSlot.CHEST);
        float middle = player.getSkin().model() == PlayerSkin.Model.SLIM ? 0.5F : 1;
        for (Part part : parts(armour)) {
            if (part.piece() == Piece.PAULDRONS || part.piece() == Piece.GAUNTLETS) {
                on(pose, buffers, arm, left ? middle : -middle, 4, left, part, armour, player, light);
            }
        }
    }

    /** Turns slowly around in a menu. */
    static boolean drawInMenu(GuiGraphics graphics, ItemStack stack, int middleX, int middleY, int size) {
        Part part = Armour.piece(stack);
        if (part == null && stack.getItem() instanceof ArmorItem && Armour.parts(stack).size() == 1) {
            part = Armour.parts(stack).getFirst();
        }
        Shape shape = part == null || part.piece() == Piece.VISOR || !isOn() ? null : shape(part);
        if (shape == null) {
            return false;
        }
        float[] bounds = shape.bounds();
        float across = Math.max(Math.max(bounds[3] - bounds[0], bounds[4] - bounds[1]), bounds[5] - bounds[2]);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(middleX, middleY, 150);
        pose.scale(size / across, size / across, size / across);
        pose.mulPose(Axis.XP.rotationDegrees(-12));
        pose.mulPose(Axis.YP.rotationDegrees(180 + (Util.getMillis() / 25) % 360));
        pose.translate(-(bounds[0] + bounds[3]) / 2, -(bounds[1] + bounds[4]) / 2, -(bounds[2] + bounds[5]) / 2);
        Lighting.setupForEntityInInventory();
        shape.draw(true, pose.last(), graphics.bufferSource().getBuffer(RenderType.entityCutoutNoCull(shape.texture())), LightTexture.FULL_BRIGHT, colours(part, stack, null));
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        return true;
    }
}
