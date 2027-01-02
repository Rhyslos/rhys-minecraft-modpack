package com.rhyslos.terrain.sea;

import java.util.Locale;

/** Every animal in the sea, how large it is, and how it lives. None of them is dangerous. */
public enum Species {
    CRAB(Life.CRAWLS, 0.6F, 0.35F, 6, 0.05F, 1),
    LOBSTER(Life.CRAWLS, 0.7F, 0.35F, 8, 0.035F, 1),
    MACKEREL(Life.SWIMS, 0.5F, 0.3F, 4, 0.16F, 14),
    SEA_BASS(Life.SWIMS, 0.6F, 0.5F, 6, 0.09F, 3),
    TUNA(Life.SWIMS, 1.1F, 0.8F, 14, 0.2F, 4),
    LANTERNFISH(Life.SWIMS, 0.3F, 0.2F, 2, 0.06F, 10),
    CLOWNFISH(Life.STAYS_HOME, 0.35F, 0.3F, 3, 0.05F, 2),
    BLUE_TANG(Life.SWIMS, 0.45F, 0.4F, 3, 0.08F, 7),
    BUTTERFLYFISH(Life.SWIMS, 0.4F, 0.4F, 3, 0.06F, 2),
    EMPEROR_ANGELFISH(Life.SWIMS, 0.5F, 0.6F, 5, 0.06F, 1),
    MOORISH_IDOL(Life.SWIMS, 0.5F, 0.6F, 4, 0.06F, 3),
    MANDARIN_FISH(Life.STAYS_HOME, 0.3F, 0.3F, 2, 0.03F, 1),
    ROYAL_GRAMMA(Life.SWIMS, 0.3F, 0.25F, 2, 0.06F, 4),
    SEAHORSE(Life.STAYS_HOME, 0.3F, 0.6F, 2, 0.015F, 2),
    MOON_JELLYFISH(Life.DRIFTS, 0.6F, 0.9F, 3, 0.02F, 4),
    LIONS_MANE_JELLYFISH(Life.DRIFTS, 1.3F, 1.6F, 8, 0.018F, 1),
    PINK_JELLYFISH(Life.DRIFTS, 0.5F, 0.7F, 3, 0.02F, 5),
    LEMON_SHARK(Life.SWIMS, 1.4F, 0.9F, 26, 0.11F, 1),
    STINGRAY(Life.RESTS, 1.1F, 0.25F, 10, 0.09F, 1),
    MANTA_RAY(Life.GLIDES, 2.2F, 0.5F, 24, 0.1F, 1),
    REEF_RAY(Life.GLIDES, 1.8F, 0.4F, 20, 0.08F, 3);

    public enum Life {
        SWIMS,
        /** Never goes far from the place it was born. */
        STAYS_HOME,
        /** Up and down with the currents. */
        DRIFTS,
        /** On the bottom, and up on the beach. */
        CRAWLS,
        /** Lies still until someone comes too close. */
        RESTS,
        /** Large slow circles. */
        GLIDES
    }

    public final Life life;
    public final float wide;
    public final float tall;
    public final int health;
    /** Blocks it moves in a tick when it's in no hurry. */
    public final float speed;
    /** How many like to keep together. */
    public final int group;

    Species(Life life, float wide, float tall, int health, float speed, int group) {
        this.life = life;
        this.wide = wide;
        this.tall = tall;
        this.health = health;
        this.speed = speed;
        this.group = group;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The large ones aren't afraid of anyone. */
    public boolean isShy() {
        return health < 13 && life != Life.DRIFTS && this != SEAHORSE;
    }
}
