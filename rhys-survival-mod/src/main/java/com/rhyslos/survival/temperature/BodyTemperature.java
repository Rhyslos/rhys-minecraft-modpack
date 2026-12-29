package com.rhyslos.survival.temperature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** A player's temperature, and how wet they are from 0 to 1. */
public class BodyTemperature {
    public static final Codec<BodyTemperature> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("temperature").forGetter(body -> body.temperature),
            Codec.FLOAT.fieldOf("wetness").forGetter(body -> body.wetness)
    ).apply(instance, BodyTemperature::new));

    public float temperature;
    public float wetness;

    public BodyTemperature(float temperature, float wetness) {
        this.temperature = temperature;
        this.wetness = wetness;
    }
}
