package com.rhyslos.terrain.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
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
        /** One where no cave may open, right under rivers and lakes. */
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
            case GROUND -> Mth.clamp((plan.height(x, z) + 0.5 - at.blockY()) / 12, -4, 4);
            case LOWEST -> Mth.clamp((plan.lowest(x, z) + 0.5 - at.blockY()) / 12, -4, 4);
            case GUARD -> {
                if (plan.water(x, z) == Tile.DRY && plan.shore(x, z) > 6) {
                    yield -1;
                }
                double under = plan.height(x, z) + 0.5 - at.blockY();
                yield under > 0 && under < 9 ? 1 : -1;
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
