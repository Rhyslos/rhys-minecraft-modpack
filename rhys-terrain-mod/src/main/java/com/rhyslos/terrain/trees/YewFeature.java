package com.rhyslos.terrain.trees;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** One yew, or a small grove of old ones. They get their place before the other trees, which then grow around them. */
public class YewFeature extends Feature<NoneFeatureConfiguration> {
    private final boolean grove;

    public YewFeature(boolean grove) {
        super(NoneFeatureConfiguration.CODEC);
        this.grove = grove;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        if (!(level instanceof WorldGenRegion)) {
            // From a sapling.
            return BigTrees.placeYew(level, context.origin(), false, random);
        }
        if (Terrain.DYNAMIC_TREES) {
            // That mod grows them itself, from the files in trees/dynamictrees.
            return false;
        }
        Plan plan = WorldPlan.of(level);
        BlockPos origin = context.origin();
        if (!likes(plan, origin, random)) {
            return false;
        }
        if (!grove) {
            return BigTrees.placeYew(level, origin, random.nextInt(12) == 0, random);
        }
        boolean placed = false;
        for (int i = 0; i < 9; i++) {
            BlockPos near = origin.offset(random.nextInt(15) - 7, 0, random.nextInt(15) - 7);
            placed |= BigTrees.placeYew(level, level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, near), i < 3, random);
        }
        return placed;
    }

    /** They like chalky hills the most, and never grow high up in the mountains. */
    private static boolean likes(Plan plan, BlockPos pos, RandomSource random) {
        return plan == null || (plan.above(pos.getX(), pos.getZ()) > 4 || random.nextInt(2) == 0) && plan.trees(pos.getX(), pos.getZ()) > 0.6 && plan.road(pos.getX(), pos.getZ()) > 8;
    }
}
