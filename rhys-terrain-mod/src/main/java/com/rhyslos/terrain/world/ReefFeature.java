package com.rhyslos.terrain.world;

import com.rhyslos.terrain.plan.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.AquaticFeatures;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Ore in the walls of a deep trench, and a garden of coral with lights at the bottom. */
public class ReefFeature extends Feature<NoneFeatureConfiguration> {
    /** From here and down there's coral. */
    private static final int BOTTOM = -43;

    public ReefFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Plan plan = WorldPlan.of(level);
        if (plan == null) {
            return false;
        }
        RandomSource random = context.random();
        ChunkPos chunk = new ChunkPos(context.origin());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                if (plan.trench(x, z) < 0.08) {
                    continue;
                }
                int top = plan.top(x, z);
                int low = Math.min(Math.min(plan.top(x + 1, z), plan.top(x - 1, z)), Math.min(plan.top(x, z + 1), plan.top(x, z - 1)));
                for (int y = top; y >= Math.min(low, top - 1); y--) {
                    BlockState ore = ore(x, y, z);
                    BlockState there = level.getBlockState(pos.set(x, y, z));
                    if (ore != null && (there.is(BlockTags.BASE_STONE_OVERWORLD) || there.is(Blocks.GRAVEL) || there.is(Blocks.SAND))) {
                        level.setBlock(pos, ore, Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
                if (top < BOTTOM) {
                    level.setBlock(pos.set(x, top, z), (random.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (random.nextInt(14) == 0 && level.getBlockState(pos.set(x, top + 1, z)).is(Blocks.WATER)) {
                        level.setBlock(pos, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)).setValue(SeaPickleBlock.WATERLOGGED, true), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        var coral = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(AquaticFeatures.WARM_OCEAN_VEGETATION);
        for (int i = 0; i < 9; i++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            int top = plan.top(x, z);
            if (top < BOTTOM && plan.trench(x, z) > 0.3) {
                placed |= coral.place(level, context.chunkGenerator(), random, new BlockPos(x, top + 1, z));
            }
        }
        return placed;
    }

    /** Lumps of ore, and what they're made of changes on the way down. Null where there isn't any. */
    private static BlockState ore(int x, int y, int z) {
        long lump = Math.floorMod(Mth.getSeed(x >> 1, y >> 1, z >> 1) >> 16, 1000L);
        if (lump >= 130 || Math.floorMod(Mth.getSeed(x, y, z) >> 20, 5L) == 0) {
            return null;
        }
        boolean deep = y < 0;
        long kind = lump % 10;
        if (y > 12) {
            return (kind < 6 ? Blocks.COAL_ORE : Blocks.COPPER_ORE).defaultBlockState();
        }
        if (y > -12) {
            return kind < 5 ? (deep ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE).defaultBlockState() : kind < 8 ? (deep ? Blocks.DEEPSLATE_COPPER_ORE : Blocks.COPPER_ORE).defaultBlockState()
                    : (deep ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.GOLD_ORE).defaultBlockState();
        }
        if (y > -32) {
            return (kind < 4 ? Blocks.DEEPSLATE_GOLD_ORE : kind < 7 ? Blocks.DEEPSLATE_IRON_ORE : kind < 9 ? Blocks.DEEPSLATE_LAPIS_ORE : Blocks.DEEPSLATE_REDSTONE_ORE).defaultBlockState();
        }
        return (kind < 2 ? Blocks.DEEPSLATE_DIAMOND_ORE : kind < 5 ? Blocks.DEEPSLATE_REDSTONE_ORE : kind < 8 ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.DEEPSLATE_LAPIS_ORE).defaultBlockState();
    }
}
