package com.rhyslos.survival.temperature;

/**
 * Works out the temperature a player is heading towards. 0 is comfortable, negative is cold and positive is hot.
 * It only uses numbers, so it's easy to read, change and test.
 */
public final class Climate {
    /** Below this you shiver, and heal at half speed. */
    public static final float COLD = -25;
    /** Below this you freeze, and slowly lose health. */
    public static final float FREEZING = -50;
    public static final float HOT = 25;
    /** Only reached in the Nether. */
    public static final float BURNING = 50;
    /** What warm clothes add when it's already hot. */
    public static final float HEAT_PER_WARMTH = 8;

    /**
     * @param biome       the biome's own temperature: 0 is snowy, 0.8 is plains and 2 is desert
     * @param nether      whether it's a place as hot as the Nether
     * @param outside     whether the player is under open sky
     * @param wet         from 0 for dry to 1 for soaked
     * @param fire        warmth from nearby fires, from 0 to 60
     * @param clothes     how warm the worn clothes are, where a piece of leather armour is 1
     * @param metalPieces worn pieces of any other armour without a lining
     * @param fireProof   worn pieces with Fire Protection
     */
    public record Surroundings(float biome, boolean nether, boolean night, boolean outside, int height, float wet, float fire,
                               float clothes, int metalPieces, int fireProof, boolean fireResistant) {
    }

    private Climate() {
    }

    public static float target(Surroundings s) {
        if (s.nether) {
            return s.fireResistant ? 0 : Math.max(0, 90 - 20 * s.fireProof);
        }
        float temperature = biome(s.biome);
        if (!s.outside) {
            temperature *= 0.5F;
        } else if (s.night) {
            // Deserts lose their heat at night.
            temperature -= temperature > 0 ? 40 : 15;
        }
        temperature -= Math.clamp((s.height - 100) * 0.3F, 0, 40);
        temperature -= s.wet * 25;

        if (temperature < 0) {
            float metal = temperature < -20 ? s.metalPieces * 8 : 0;
            temperature = Math.min(temperature + s.clothes * 12, 0) - metal;
            return s.fire > 0 ? Math.min(temperature + s.fire, 10) : temperature;
        }
        if (temperature > 15) {
            temperature += s.clothes * HEAT_PER_WARMTH + s.metalPieces * 5;
        }
        // Heat outside the Nether never hurts by itself.
        return Math.min(temperature + s.fire * 0.2F, BURNING - 1);
    }

    private static float biome(float temperature) {
        if (temperature < 0.15F) {
            return -60;
        }
        if (temperature < 0.5F) {
            return -15;
        }
        if (temperature < 1.0F) {
            return 0;
        }
        return temperature < 1.5F ? 15 : 35;
    }

    /** Moves the body a second closer to its target. Getting comfortable goes faster than getting cold or hot. */
    public static float step(float body, float target) {
        boolean recovering = Math.abs(target) < Math.abs(body) || Math.signum(target) != Math.signum(body) && body != 0;
        float change = (target - body) * (recovering ? 0.05F : 0.015F);
        float least = recovering ? 0.5F : 0.15F;
        if (Math.abs(change) < least) {
            change = Math.abs(target - body) <= least ? target - body : Math.copySign(least, target - body);
        }
        return body + change;
    }
}
