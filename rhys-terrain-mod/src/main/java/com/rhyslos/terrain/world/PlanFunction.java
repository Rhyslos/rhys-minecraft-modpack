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
        GROUND("ground"),
        /** The same for the lowest land nearby. */
        LOWEST("lowest"),
        /** The same as ground, but it goes faster down to where the big caves are. In flat land a hole in the ground then leads somewhere. */
        CAVES("caves"),
        /** One where no cave may open: right under rivers and lakes, and under houses and roads. */
        GUARD("guard"),
        /** Zero at the surface, and more the further down. Cave biomes need this. */
        DEPTH("depth"),
        CONTINENTS("continents"),
        EROSION("erosion"),
        RIDGES("ridges");

        static final Codec<Ask> CODEC = StringRepresentable.fromEnum(Ask::values);
        private final String name;

        Ask(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Exactly this, and nothing else in the game, means open sky. See AquiferMixin. */
    public static final double SKY = -4;
    private static final int HIGH = 14;

    /** The same column is asked about for every block in it, so the last piece of the plan is remembered. */
    private static final class Last {
        private Plan plan;
        private int x;
        private int z;
        private Tile tile;
    }

    private static final ThreadLocal<Last> LAST = ThreadLocal.withInitial(Last::new);

    private static double height(Plan plan, int x, int z) {
        if (Landscape.isBeforeRoads()) {
            return plan.height(x, z);
        }
        Last last = LAST.get();
        if (last.plan != plan || last.x != x >> 6 || last.z != z >> 6 || last.tile == null) {
            last.tile = plan.finished(x, z);
            // Before the roads are ready the answer can still change.
            last.plan = plan.isSettled() ? plan : null;
            last.x = x >> 6;
            last.z = z >> 6;
        }
        return last.tile.height(x, z);
    }

    @Override
    public double compute(FunctionContext at) {
        WorldPlan world = WorldPlan.current();
        int x = at.blockX();
        int z = at.blockZ();
        if (world == null) {
            return ask == Ask.GROUND || ask == Ask.CAVES || ask == Ask.LOWEST ? Mth.clamp((63.5 - at.blockY()) / 12, -4, 4) : ask == Ask.GUARD ? -1 : 0;
        }
        Plan plan = world.plan();
        return switch (ask) {
            case GROUND -> {
                double under = height(plan, x, z) + 0.5 - at.blockY();
                yield under < -HIGH ? SKY : Math.min(under / 12, 4);
            }
            case CAVES -> {
                double under = height(plan, x, z) + 0.5 - at.blockY();
                // A mountainside cuts right through the caves, so there are enough openings there already.
                yield under < 0 ? under / 12 : Math.min(under / (plan.above(x, z) < 14 ? 5.5 : 12), 4);
            }
            // A road can be cut a little further down.
            case LOWEST -> Mth.clamp((plan.lowest(x, z) - 8 - at.blockY()) / 12, -4, 4);
            case GUARD -> {
                double under = height(plan, x, z) + 0.5 - at.blockY();
                // While the roads are still being planned nobody can ask about them.
                yield under > 0 && under < 9 && (plan.water(x, z) != Tile.DRY || plan.shore(x, z) <= 6 || plan.isVillage(x, z) || !Landscape.isBeforeRoads() && plan.road(x, z) <= 4) ? 1 : -1;
            }
            case DEPTH -> (plan.height(x, z) - at.blockY()) / 128;
            case CONTINENTS -> world.climate().continents(x, z);
            case EROSION -> world.climate().erosion(x, z);
            case RIDGES -> world.climate().ridges(x, z);
        };
    }

    @Override
    public double minValue() {
        return -6;
    }

    @Override
    public double maxValue() {
        return 6;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
