package com.rhyslos.combat.archery;

import java.util.Locale;

public enum ArrowKind {
    /** For animals. Poor against armour. */
    HUNTING(2),
    /** Goes through armour. */
    BODKIN(2.1),
    /** Burns, and is used up when it lands. */
    FIRE(1.8),
    /** The simple one. As an arrow it's Minecraft's own, so this is only for bolts. */
    FLINT(2);

    /** The ones that are arrows of ours. */
    public static final java.util.List<ArrowKind> ARROWS = java.util.List.of(HUNTING, BODKIN, FIRE);

    /** Minecraft's own is 2. */
    public final double damage;

    ArrowKind(double damage) {
        this.damage = damage;
    }

    public String bolt() {
        return name().toLowerCase(Locale.ROOT) + "_bolt";
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_arrow";
    }
}
