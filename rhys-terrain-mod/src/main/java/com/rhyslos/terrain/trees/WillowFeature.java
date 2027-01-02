package com.rhyslos.terrain.trees;

import com.rhyslos.terrain.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A willow from a sapling. The wild ones come from RiverlandsFeature. */
public class WillowFeature extends Feature<NoneFeatureConfiguration> {
    public WillowFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return grow(context.level(), context.origin(), true, context.random());
    }

    public static boolean grow(WorldGenLevel level, BlockPos pos, boolean small, RandomSource random) {
        return BigTrees.place(level, TreeShape.grow(small ? TreeShape.Kind.YOUNG_WILLOW : TreeShape.Kind.WILLOW, random.nextLong()), pos, ModBlocks.WILLOW_LOG.get().defaultBlockState(), ModBlocks.WILLOW_LEAVES.get().defaultBlockState());
    }
}
