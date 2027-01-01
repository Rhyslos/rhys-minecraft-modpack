package com.rhyslos.combat.archery;

import java.util.Locale;

/**
 * How each bow feels. Minecraft's own takes 20 ticks to draw and shoots at a speed of 3.
 */
public enum BowKind {
    /** Stick and twine. */
    CRUDE(18, 2.1F, 1, 2.5F, 20, 90, 0.35F, 0.1F, Riding.POOR),
    HUNTING(20, 3, 1, 1, 60, 450, 0.35F, 0.15F, Riding.POOR),
    LONGBOW(28, 3.8F, 1, 0.6F, 60, 650, 0.25F, 0.28F, Riding.NEVER),
    /** Quick, and good on the move and on a horse. */
    RECURVE(14, 2.9F, 1.1F, 0.8F, 50, 900, 0.65F, 0.1F, Riding.GOOD),
    /** The sniper bow. You crawl while it's drawn. */
    WARBOW(34, 4.6F, 1.1F, 0.4F, 40, 900, 0.08F, 0.38F, Riding.NEVER);

    public enum Riding {
        GOOD, POOR, NEVER
    }

    /** Ticks until it's fully drawn. */
    public final int draw;
    /** How fast the arrow is, which also decides how far it goes and how hard it hits. */
    public final float speed;
    public final float damage;
    /** How far off the arrow can go. Minecraft's own bow is 1. */
    public final float spread;
    /** How long you can hold a full draw before your arm starts to shake. */
    public final int steady;
    public final int life;
    /** How much of your speed is left while drawing. Minecraft's own is 0.2. */
    public final float walk;
    /** How much closer everything looks with a full draw. */
    public final float zoom;
    public final Riding riding;

    BowKind(int draw, float speed, float damage, float spread, int steady, int life, float walk, float zoom, Riding riding) {
        this.draw = draw;
        this.speed = speed;
        this.damage = damage;
        this.spread = spread;
        this.steady = steady;
        this.life = life;
        this.walk = walk;
        this.zoom = zoom;
        this.riding = riding;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + (name().endsWith("BOW") ? "" : "_bow");
    }

    /** From 0 to 1, how far it's drawn. It goes slower at the end, like in Minecraft. */
    public float power(float ticks) {
        float pulled = Math.min(ticks / draw, 1);
        return (pulled * pulled + pulled * 2) / 3;
    }

    /** From 0 to 1, how much your arm shakes. */
    public float shaking(float ticks) {
        return Math.clamp((ticks - draw - steady) / 40, 0, 1);
    }
}
