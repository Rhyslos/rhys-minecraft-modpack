package com.rhyslos.survival.grapple;

import net.minecraft.world.phys.Vec3;

/** Keeps someone hanging in a rope on its arc. Only maths, so it can be tested without a game running. */
public final class RopePhysics {
    /** Minecraft slows everything in the air down by this much every tick. */
    private static final double AIR_SIDEWAYS = 0.91;
    private static final double AIR_DOWN = 0.98;
    /** What a swing really loses every tick, so it dies out slowly by itself. */
    private static final double ROPE_LOSS = 0.995;
    /** The furthest a rope pulls in one tick, so it never yanks. */
    private static final double MOST_PULL = 0.5;

    private RopePhysics() {
    }

    /**
     * Works out the movement for the next tick.
     *
     * @param fromHook from the hook to where the rope is tied to the player
     * @param movement how the player is about to move
     * @param inAir    whether the player is swinging freely
     */
    public static Vec3 swing(Vec3 fromHook, Vec3 movement, double length, boolean inAir) {
        // A slack rope does nothing.
        if (fromHook.add(movement).lengthSqr() <= length * length) {
            return movement;
        }
        if (inAir && fromHook.lengthSqr() > (length - 0.1) * (length - 0.1)) {
            // Give back what the air took, or a swing would stop almost at once.
            movement = new Vec3(movement.x / AIR_SIDEWAYS, movement.y / AIR_DOWN, movement.z / AIR_SIDEWAYS).scale(ROPE_LOSS);
        }
        // Look at where the player would end up, and move that spot in to the end of the rope.
        Vec3 next = fromHook.add(movement);
        double tooFar = next.length() - length;
        return tooFar <= 0 ? movement : movement.subtract(next.normalize().scale(Math.min(tooFar, MOST_PULL + movement.length())));
    }
}
