package com.rhyslos.combat.armour;

import java.util.Locale;

/** Plate is best against arrows and magic, chainmail in close combat, and you move freely in leather with metal on it. */
public enum Kind {
    PLATE(1), MAIL(1), LEATHER(0.8F);

    /** How much of the metal's protection is left. */
    final float strength;

    Kind(float strength) {
        this.strength = strength;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
