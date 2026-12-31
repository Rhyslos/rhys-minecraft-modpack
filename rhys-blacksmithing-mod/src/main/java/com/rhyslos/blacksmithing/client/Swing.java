package com.rhyslos.blacksmithing.client;

import net.minecraft.util.Mth;

/** One player's hammer going up and down. */
public class Swing {
    private static final int RAISE_TICKS = 4;
    private static final int FALL_TICKS = 2;
    private static final int RECOVER_TICKS = 7;

    private enum Phase {
        REST, UP, DOWN, RECOVER
    }

    private Phase phase = Phase.REST;
    private int time;

    public void raise() {
        phase = Phase.UP;
        time = 0;
    }

    public void drop() {
        phase = Phase.DOWN;
        time = 0;
    }

    public void stop() {
        if (phase == Phase.UP) {
            phase = Phase.REST;
        }
    }

    /** Returns true when the hammer lands. */
    public boolean tick() {
        time++;
        if (phase == Phase.DOWN && time >= FALL_TICKS) {
            phase = Phase.RECOVER;
            time = 0;
            return true;
        }
        if (phase == Phase.RECOVER && time >= RECOVER_TICKS) {
            phase = Phase.REST;
        }
        return false;
    }

    public boolean isResting() {
        return phase == Phase.REST;
    }

    /** High enough to let it fall. */
    public boolean isUp() {
        return phase == Phase.UP && time >= RAISE_TICKS;
    }

    public boolean canRaise() {
        return phase == Phase.REST || phase == Phase.RECOVER && time >= 2;
    }

    /** From 1 when the hammer is all the way up to -1 when it hits the metal. */
    public float height(float partialTick) {
        float t = time + partialTick;
        return switch (phase) {
            case REST -> 0;
            case UP -> {
                float up = Mth.clamp(t / RAISE_TICKS, 0, 1);
                yield Mth.sin(up * Mth.HALF_PI) + (up >= 1 ? Mth.sin(t * 0.5F) * 0.015F : 0);
            }
            case DOWN -> {
                float down = Mth.clamp(t / FALL_TICKS, 0, 1);
                yield 1 - 2 * down * down;
            }
            case RECOVER -> {
                float back = Mth.clamp(t / RECOVER_TICKS, 0, 1);
                // It bounces a little.
                yield -(1 - back) * (1 - back) + Mth.sin(back * Mth.PI) * 0.12F;
            }
        };
    }

    /** How much of the pose to use, so the arms glide back when it's over. */
    public float weight(float partialTick) {
        return switch (phase) {
            case REST -> 0;
            case UP -> Mth.clamp((time + partialTick) / 2, 0, 1);
            case DOWN -> 1;
            case RECOVER -> 1 - Mth.clamp((time + partialTick - 3) / (RECOVER_TICKS - 3), 0, 1);
        };
    }
}
