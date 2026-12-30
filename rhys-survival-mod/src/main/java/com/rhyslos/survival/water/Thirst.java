package com.rhyslos.survival.water;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** How much water a player has, from 0 to 20 like hunger. */
public class Thirst {
    public static final int MAX = 20;
    public static final Codec<Thirst> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, MAX).fieldOf("water").forGetter(thirst -> thirst.water),
            Codec.FLOAT.fieldOf("exhaustion").forGetter(thirst -> thirst.exhaustion)
    ).apply(instance, Thirst::new));

    public int water;
    /** Costs one water each time it reaches 4, just like hunger. */
    public float exhaustion;

    // The rest only matters for a moment, so it isn't saved.
    float lastFoodExhaustion = -1;
    long nextDrink;
    long riskTakenUntil;
    /** The kind of water a bucket or bottle was just dipped in. */
    Water dippedIn = Water.NONE;

    public Thirst(int water, float exhaustion) {
        this.water = water;
        this.exhaustion = exhaustion;
    }

    public void add(int amount) {
        water = Math.clamp(water + amount, 0, MAX);
    }

    public void exhaust(float amount) {
        exhaustion += amount;
        while (exhaustion >= 4) {
            exhaustion -= 4;
            add(-1);
        }
    }
}
