package com.rhyslos.terrain.world;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.Terrain;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Earth doesn't stay on steep mountainsides, so they're bare rock. */
public class RockFeature extends Feature<NoneFeatureConfiguration> {
    private static final int DEEP = 7;
    /** In data/rhys_terrain/tags/worldgen/biome/forested_slopes.json. */
    private static final TagKey<Biome> FORESTED = TagKey.create(Registries.BIOME, Terrain.id("forested_slopes"));

    public RockFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Plan plan = WorldPlan.of(level);
        if (plan == null) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = plan.top(x, z);
                // The flat part of a ledge keeps its grass.
                int drop = top - Math.min(Math.min(plan.top(x + 1, z), plan.top(x - 1, z)), Math.min(plan.top(x, z + 1), plan.top(x, z - 1)));
                int slope = Math.max(Math.abs(plan.top(x + 2, z) - plan.top(x - 2, z)), Math.abs(plan.top(x, z + 2) - plan.top(x, z - 2)));
                int luck = (int) Math.floorMod(Mth.getSeed(x >> 1, 9, z >> 1) >> 16, 3L);
                // Roots hold the earth in place.
                int hold = level.getBiome(pos.set(x, top, z)).is(FORESTED) ? 2 : 0;
                boolean steep = slope >= 6 + hold + luck && plan.road(x, z) > 3;
                if (!steep && drop < 3) {
                    continue;
                }
                // Under a grassy edge the side of the cliff is still rock.
                for (int y = steep ? top : top - 1; y > top - Math.max(DEEP, drop + 2); y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.is(BlockTags.DIRT)) {
                        level.setBlock(pos, (luck == 0 && (y & 3) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }
}
