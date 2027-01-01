package com.rhyslos.combat.archery;

import java.util.Locale;

public enum ArrowKind {
    /** For animals. Poor against armour. */
    HUNTING(2),
    /** Goes through armour. */
    BODKIN(2.1),
    /** Burns, and is used up when it lands. */
    FIRE(1.8);

    /** Minecraft's own is 2. */
    public final double damage;

    ArrowKind(double damage) {
        this.damage = damage;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_arrow";
    }
}
