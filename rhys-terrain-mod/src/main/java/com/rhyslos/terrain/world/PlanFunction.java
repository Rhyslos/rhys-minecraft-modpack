package com.rhyslos.terrain.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Tile;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Lets Minecraft's own world generator ask the plan. Used in the file worldgen/noise_settings/overworld.json. */
public record PlanFunction(Ask ask) implements DensityFunction.SimpleFunction {
    public static final MapCodec<PlanFunction> MAP_CODEC = Ask.CODEC.fieldOf("ask").xmap(PlanFunction::new, PlanFunction::ask);
    private static final KeyDispatchDataCodec<PlanFunction> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    public enum Ask implements StringRepresentable {
        /** Above zero in the ground, and below it in the air. */
        GROUND("ground", -4, 4),
        /** The same for the lowest land nearby. */
        LOWEST("lowest", -4, 4),
        /** Below zero in the tunnels that lead down to the caves. */
        TUNNEL("tunnel", -3, 4),
        /** The same in the great halls of the Deeps and the mega mountains. */
        HALL("hall", -3, 4),
        /** One where no cave may open. See Plan.holds. */
        GUARD("guard", -1, 1),
        /** Zero at the surface, and more the further down. Cave biomes need this. */
        DEPTH("depth", -6, 6),
        CONTINENTS("continents", -1, 1),
        EROSION("erosion", -1, 1),
        RIDGES("ridges", -1, 1);

        static final Codec<Ask> CODEC = StringRepresentable.fromEnum(Ask::values);
        private final String name;
        /** Minecraft skips whatever can't change the answer, and with these it can skip all the caves in the sky. */
        private final double least;
        private final double most;

        Ask(String name, double least, double most) {
            this.name = name;
            this.least = least;
            this.most = most;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Exactly this, and nothing else in the game, means open sky. See AquiferMixin. */
    public static final double SKY = -4;
    private static final int HIGH = 14;
    /** Everything below this is the Deeps. */
    private static final int DEEPS = -68;
    /** Above this there's no deep dark either, or the inside of every large mountain would be one. */
    private static final int HIGHEST_DARK = -16;

    /** The land with roads, or without them while they're still being planned. */
    private static Tile land(Plan plan, int x, int z) {
        return Landscape.isBeforeRoads() ? plan.tile(x, z) : plan.finished(x, z);
    }

    @Override
    public double compute(FunctionContext at) {
        WorldPlan world = WorldPlan.current();
        int x = at.blockX();
        int z = at.blockZ();
        if (world == null) {
            return ask == Ask.GROUND || ask == Ask.LOWEST ? Mth.clamp((63.5 - at.blockY()) / 12, -4, 4) : ask == Ask.GUARD ? -1 : 0;
        }
        Plan plan = world.plan();
        return switch (ask) {
            case GROUND -> {
                double under = land(plan, x, z).height(x, z) + 0.5 - at.blockY();
                yield under < -HIGH ? SKY : Math.min(under / 12, 4);
            }
            // Never through a road.
            case TUNNEL -> {
                Tile tile = land(plan, x, z);
                double out = plan.tunnel(tile, x, at.blockY(), z);
                yield out > 6 || tile.road(x, z) < 7 ? 4 : Math.max(out / 3, -3);
            }
            case HALL -> {
                Tile tile = land(plan, x, z);
                double out = plan.hall(tile, x, at.blockY(), z);
                yield out > 9 || at.blockY() > 0 && tile.road(x, z) < 7 ? 4 : Math.max(out / 3, -3);
            }
            // A road can be cut a little further down.
            case LOWEST -> Mth.clamp((plan.lowestForWater(x, z) - at.blockY()) / 12, -4, 4);
            case GUARD -> {
                Tile tile = land(plan, x, z);
                double under = tile.height(x, z) + 0.5 - at.blockY();
                yield under > 0 && under < 15 && under < plan.whole(tile, x, z) ? 1 : -1;
            }
            // In the Deeps it stays as it is right under the surface, or all of it would be one deep dark.
            case DEPTH -> {
                double deep = (plan.height(x, z) - at.blockY()) / 128;
                yield at.blockY() < DEEPS || at.blockY() > HIGHEST_DARK ? Math.min(deep, 0.98) : deep;
            }
            case CONTINENTS -> world.climate().continents(x, z);
            case EROSION -> world.climate().erosion(x, z);
            case RIDGES -> world.climate().ridges(x, z);
        };
    }

    @Override
    public double minValue() {
        return ask.least;
    }

    @Override
    public double maxValue() {
        return ask.most;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
