package com.rhyslos.terrain.trees;

import com.rhyslos.terrain.plan.Noise;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.world.TreeCover;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A maple in one of the three colours. From a sapling it's an ordinary small tree. */
public class MapleFeature extends Feature<NoneFeatureConfiguration> {
    public MapleFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos pos = context.origin();
        boolean wild = level instanceof WorldGenRegion;
        Plan plan = wild ? WorldPlan.of(level) : null;
        boolean small = !wild;
        if (plan != null) {
            // Only low down on the mountains, where oaks and birches also grow.
            double likely = plan.trees(pos.getX(), pos.getZ()) * (1 - 0.8 * Noise.ease(14, 30, plan.above(pos.getX(), pos.getZ()))) * TreeCover.at(level, plan, pos);
            if (random.nextDouble() >= likely) {
                return false;
            }
            small = plan.road(pos.getX(), pos.getZ()) < 8 || random.nextInt(7) == 0;
        }
        var leaves = ModBlocks.MAPLE_COLOURS.get(random.nextInt(ModBlocks.MAPLE_COLOURS.size())).get().defaultBlockState();
        return BigTrees.place(level, TreeShape.grow(small ? TreeShape.Kind.YOUNG_MAPLE : TreeShape.Kind.MAPLE, random.nextLong()), pos, ModBlocks.MAPLE_LOG.get().defaultBlockState(), leaves);
    }
}
