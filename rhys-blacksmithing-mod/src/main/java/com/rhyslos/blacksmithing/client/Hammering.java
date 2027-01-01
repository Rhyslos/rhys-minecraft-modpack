package com.rhyslos.blacksmithing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.registry.ModParticles;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.WorkpieceEntity;
import com.rhyslos.rhylib.client.WorkCamera;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.HashMap;
import java.util.Map;

/** Swinging the hammer: hold the attack button to raise it, and let go to strike. */
@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class Hammering {
    /** How far from the glowing spot you can hit and still get everything out of it, and where it counts for nothing. In blocks. */
    private static final double PERFECT_AIM = 0.06;
    private static final double WORST_AIM = 0.32;

    private static final Swing SWING = new Swing();
    private static final Map<Integer, Swing> OTHERS = new HashMap<>();
    private static final Map<Integer, Integer> SEEN = new HashMap<>();

    private static WorkpieceEntity piece;
    private static float shake;
    /** How good the last hit was, for the build's own test. */
    public static float lastScore = -1;

    private Hammering() {
    }

    /** The metal you're looking at, if there is any. */
    public static WorkpieceEntity aimedAt() {
        return Minecraft.getInstance().hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof WorkpieceEntity found ? found : null;
    }

    /** Whether you're looking at an anvil with metal on it, just beside the metal. */
    private static boolean isOnAnvil(Player player) {
        return Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && WorkpieceEntity.at(player.level(), hit.getBlockPos()) != null;
    }

    private static boolean holdsHammer(Player player) {
        return player.getMainHandItem().is(Forging.CRUDE_HAMMERS);
    }

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null) {
            return;
        }
        WorkpieceEntity aimed = aimedAt();
        // Never dig up the anvil while there's metal on it. The hammer itself goes by whether the button is held, see onTick.
        if (!SWING.isResting() || holdsHammer(player) && (aimed != null || isOnAnvil(player))) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        shake *= 0.6F;
        // Goes up as soon as it can for as long as the button is held, so no click gets lost between two hits.
        WorkpieceEntity aimed = minecraft.screen == null && minecraft.options.keyAttack.isDown() && holdsHammer(player) && SWING.canRaise() ? aimedAt() : null;
        if (aimed != null) {
            piece = aimed;
            SWING.raise();
            PlayerActions.send(Forging.RAISE, 1);
        }
        if (SWING.isUp() && !minecraft.options.keyAttack.isDown()) {
            SWING.drop();
        }
        if (piece != null && (piece.isRemoved() || !holdsHammer(player) || minecraft.screen != null)) {
            SWING.stop();
            PlayerActions.send(Forging.RAISE, 0);
            piece = null;
        }
        if (SWING.tick() && piece != null) {
            land(player);
        }
        for (Player other : minecraft.level.players()) {
            if (other != player) {
                int now = PlayerLooks.received(other, Forging.HAMMERING);
                int before = SEEN.getOrDefault(other.getId(), now);
                SEEN.put(other.getId(), now);
                Swing swing = OTHERS.computeIfAbsent(other.getId(), id -> new Swing());
                swing.tick();
                if (now != before) {
                    if (now % 2 == 1) {
                        swing.raise();
                    } else {
                        swing.drop();
                    }
                }
            }
        }
        if (holdsHammer(player) && (aimedAt() != null || !SWING.isResting())) {
            WorkCamera.working();
        }
    }

    private static void land(LocalPlayer player) {
        float score = Forging.problem(player, piece) == null ? score(player) : 0;
        lastScore = score;
        Forging.strikeSound(player.level(), player, piece, score);
        shake = 1;
        Vec3 at = aim(player, piece, 1);
        at = at == null ? piece.position() : at;
        if (piece.canBeHit() && !piece.isTooCold()) {
            // The better the hit, the more it sparks.
            for (int i = 0; i < 4 + score * score * 36; i++) {
                double angle = player.getRandom().nextDouble() * Math.PI * 2;
                double speed = 0.05 + player.getRandom().nextDouble() * (0.08 + score * 0.16);
                player.level().addParticle(ModParticles.SPARK.get(), at.x, piece.getY() + 0.12, at.z, Math.cos(angle) * speed, 0.06 + player.getRandom().nextDouble() * 0.2, Math.sin(angle) * speed);
            }
        }
        PlayerActions.send(Forging.STRIKE, piece.getId() << 7 | Math.round(score * 100));
        piece = null;
    }

    private static float score(LocalPlayer player) {
        Vec3 aim = aim(player, piece, 1);
        Vec3 spot = WorkpieceRenderer.spot(piece);
        if (aim == null || spot == null) {
            return 0;
        }
        double off = aim.subtract(spot).horizontalDistance();
        float close = 1 - (float) Mth.clamp((off - PERFECT_AIM) / (WORST_AIM - PERFECT_AIM), 0, 1);
        // Close to the brightest moment is as good as perfect.
        float timing = Math.min(piece.glow(0) * 1.12F, 1);
        return close * (0.15F + 0.85F * timing);
    }

    /** Where on the metal the player is aiming. */
    static Vec3 aim(Player player, WorkpieceEntity piece, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        double down = eye.y - piece.getY() - 0.08;
        return look.y > -0.05 || down <= 0 ? null : eye.add(look.scale(down / -look.y));
    }

    // What it looks like

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || SWING.isResting() || player == null || !holdsHammer(player)) {
            return;
        }
        event.setCanceled(true);
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        float height = SWING.height(event.getPartialTick());
        float down = Math.max(-height, 0);
        float weight = SWING.weight(event.getPartialTick());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float up = Math.max(height, 0);
        // Up beside your head, and then down in the middle where you're aiming.
        pose.translate(-side * (0.06F * weight + 0.42F * down), up * 0.34F + down * 0.3F, -0.45F * down);
        pose.translate(side * 0.5F, -0.9F, -0.2F);
        pose.mulPose(Axis.XP.rotationDegrees(up * 14 - down * 42));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 10 * down));
        pose.translate(-side * 0.5F, 0.9F, 0.2F);

        pose.pushPose();
        pose.translate(side * 0.56F, -0.52F, -0.72F);
        minecraft.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, player.getMainHandItem(),
                right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();

        // The arm, the way the game draws an empty hand.
        pose.translate(side * 0.64F, -0.6F, -0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45));
        pose.translate(-side, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120));
        pose.mulPose(Axis.XP.rotationDegrees(200));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135));
        pose.translate(side * 5.6F, 0, 0);
        if (minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            if (right) {
                renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            }
        }
        pose.popPose();
    }

    /** The whole body, as others see it. */
    public static void pose(Player player, HumanoidModel<?> model, float partialTick) {
        Swing swing = player == Minecraft.getInstance().player ? SWING : OTHERS.get(player.getId());
        if (swing == null || swing.isResting() || !(player instanceof AbstractClientPlayer)) {
            return;
        }
        float weight = swing.weight(partialTick);
        float height = swing.height(partialTick);
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        ModelPart hammer = right ? model.rightArm : model.leftArm;
        ModelPart tongs = right ? model.leftArm : model.rightArm;
        // Straight up is about -3, and -0.8 is down on the anvil.
        hammer.xRot = Mth.lerp(weight, hammer.xRot, height > 0 ? Mth.lerp(height, -1.5F, -2.9F) : Mth.lerp(-height, -1.5F, -0.75F));
        hammer.yRot = Mth.lerp(weight, hammer.yRot, -side * 0.25F);
        hammer.zRot = Mth.lerp(weight, hammer.zRot, side * 0.12F * Math.max(height, 0));
        tongs.xRot = Mth.lerp(weight, tongs.xRot, -0.95F);
        tongs.yRot = Mth.lerp(weight, tongs.yRot, side * 0.4F);
        tongs.zRot = Mth.lerp(weight, tongs.zRot, 0);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (shake > 0.02F) {
            event.setPitch(event.getPitch() + shake * 0.7F);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        OTHERS.clear();
        SEEN.clear();
        SWING.stop();
        piece = null;
    }
}
