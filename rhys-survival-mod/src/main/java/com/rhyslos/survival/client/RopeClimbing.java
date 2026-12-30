package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.grapple.GrapplingHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Swinging and climbing. A player's own game decides how they move, so this happens here. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class RopeClimbing {
    private static final float CLIMB_SPEED = 0.12F;

    private static int hookId = -1;
    /** Changed right away here, and then sent to the server. */
    private static float length;

    private RopeClimbing() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused() || player.isPassenger() || player.getAbilities().flying || player.isSpectator()) {
            return;
        }
        boolean attached = false;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof GrapplingHook hook) {
                if (hook.state() == GrapplingHook.State.ATTACHED && hook.ownerId() == player.getId()) {
                    attached = true;
                    swing(minecraft, player, hook);
                } else if (hook.state() == GrapplingHook.State.HANGING && hook.isByRope(player, 0.8) && !player.onGround()) {
                    climb(minecraft, player);
                } else if (hook.state() == GrapplingHook.State.HANGING && hook.isByRope(player, 0.8) && minecraft.options.keyJump.isDown()) {
                    climb(minecraft, player);
                }
            }
        }
        if (!attached) {
            hookId = -1;
        }
    }

    /** Hanging in your own rope: jump pulls you up, and sneaking lets out rope. */
    private static void swing(Minecraft minecraft, LocalPlayer player, GrapplingHook hook) {
        if (hookId != hook.getId()) {
            hookId = hook.getId();
            length = hook.length();
        }
        Vec3 fromHook = GrapplingHook.ropeEnd(player).subtract(hook.position());
        double distance = fromHook.length();
        if (player.onGround()) {
            // On the ground the rope follows along until there's no more of it.
            if (distance > length) {
                length = (float) distance + 0.1F;
                PlayerActions.send(GrapplingHook.REEL, Math.round(length * 100));
            }
            if (distance <= hook.length() + 1) {
                return;
            }
        }
        boolean up = minecraft.options.keyJump.isDown() && !player.onGround();
        boolean down = minecraft.options.keyShift.isDown() && !player.onGround();
        if (up != down) {
            length = Math.max(length + (up ? -CLIMB_SPEED : CLIMB_SPEED * 1.5F), 1);
            PlayerActions.send(GrapplingHook.REEL, Math.round(length * 100));
        } else {
            // The server knows how much rope there really is.
            length = Math.min(length, Math.max(hook.length(), 1) + 0.2F);
        }

        Vec3 movement = player.getDeltaMovement();
        if (up && player.horizontalCollision && distance < 2.8) {
            // Pull yourself over the edge.
            player.setDeltaMovement(movement.x, 0.3, movement.z);
            player.resetFallDistance();
            return;
        }
        if (distance <= length) {
            return;
        }
        Vec3 outwards = fromHook.scale(1 / distance);
        double speedOut = movement.dot(outwards);
        if (speedOut > 0) {
            movement = movement.subtract(outwards.scale(speedOut));
        }
        movement = movement.subtract(outwards.scale(Math.min((distance - length) * 0.4, 0.5)));
        if (!player.onGround() && !up) {
            // Air slows players down a lot, and a swing should keep going.
            movement = new Vec3(movement.x * 1.08, movement.y, movement.z * 1.08);
        }
        player.setDeltaMovement(movement);
        player.resetFallDistance();
    }

    /** A rope someone left works like a ladder. */
    private static void climb(Minecraft minecraft, LocalPlayer player) {
        Vec3 movement = player.getDeltaMovement();
        boolean up = minecraft.options.keyJump.isDown() || player.horizontalCollision && player.input.forwardImpulse > 0;
        double vertical = up ? 0.2 : minecraft.options.keyShift.isDown() ? 0.08 : Math.max(movement.y, -0.15);
        player.setDeltaMovement(Math.clamp(movement.x, -0.15, 0.15), vertical, Math.clamp(movement.z, -0.15, 0.15));
        player.resetFallDistance();
    }

    /** The rope next to the player that they could take down, or null. */
    public static GrapplingHook ropeBeside(LocalPlayer player) {
        for (Entity entity : player.clientLevel.entitiesForRendering()) {
            if (entity instanceof GrapplingHook hook && hook.state() == GrapplingHook.State.HANGING && hook.isByRope(player, 2)) {
                return hook;
            }
        }
        return null;
    }
}
