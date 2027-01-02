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

/** Earth doesn't stay on steep mountainsides, so they're bare rock in layers, with loose stones at the bottom. */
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
                    placed |= loose(level, plan, pos, x, top, z);
                    continue;
                }
                // Under a grassy edge the side of the cliff is still rock.
                for (int y = steep ? top : top - 1; y > top - Math.max(DEEP, drop + 2); y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.is(BlockTags.DIRT) || state.is(Blocks.STONE)) {
                        level.setBlock(pos, layer(x, y, z), Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }

    /** What kind of rock there is at this height. The layers are as thick as they want to be, and bend up and down through the mountain. */
    private static BlockState layer(int x, int y, int z) {
        double bent = y + 5 * Math.sin(x / 31.0 + z / 47.0) + 4 * Math.sin(z / 26.0 - x / 58.0);
        int band = Mth.floor(bent / 3.5);
        int kind = (int) Math.floorMod(Mth.getSeed(band, 21, 4) >> 16, 12L);
        // Every layer has a few blocks of the others in it.
        if (Math.floorMod(Mth.getSeed(x, y, z) >> 16, 9L) == 0) {
            kind = (int) Math.floorMod(Mth.getSeed(x, y, z) >> 24, 12L);
        }
        return (kind < 3 ? Blocks.ANDESITE : kind < 5 ? Blocks.TUFF : kind == 5 ? Blocks.COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    /** The roof of the cave lies in pieces on the slope and at the bottom. */
    private static boolean rubble(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, double inside) {
        long luck = Math.floorMod(Mth.getSeed(x, 17, z) >> 16, 100L);
        // Lumps of several blocks, and not one block here and one there.
        long lump = Math.floorMod(Mth.getSeed(x >> 1, 18, z >> 1) >> 16, 100L);
        if (luck > 22 + inside * 7 || !level.getBlockState(pos.set(x, top, z)).is(BlockTags.DIRT) && !level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
            return false;
        }
        level.setBlock(pos, (luck < 20 ? Blocks.GRAVEL : luck < 32 ? Blocks.COARSE_DIRT : luck < 55 ? Blocks.STONE : luck < 72 ? Blocks.COBBLESTONE : luck < 86 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE).defaultBlockState(), Block.UPDATE_CLIENTS);
        int high = inside > 5 && lump < 9 ? 1 + (int) (luck % 2) : 0;
        for (int y = top + 1; y <= top + high && level.getBlockState(pos.set(x, y, z)).canBeReplaced(); y++) {
            level.setBlock(pos, (lump < 4 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    /** Stones that have come loose lie at the bottom of a wall, and now and then there's a large one. */
    private static boolean loose(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos pos, int x, int top, int z) {
        double fallen = plan.collapsed(x, z);
        if (fallen > 0) {
            return rubble(level, pos, x, top, z, fallen);
        }
        double hole = plan.entranceAt(x, z);
        if (hole < 13) {
            // Crumbled stones around the way down into a cave, and more the closer you come.
            long much = Math.floorMod(Mth.getSeed(x, 15, z) >> 16, 130L);
            if (much < (13 - hole) * 9 && level.getBlockState(pos.set(x, top, z)).is(BlockTags.DIRT)) {
                level.setBlock(pos, (much < 30 ? Blocks.COARSE_DIRT : much < 55 ? Blocks.GRAVEL : much < 85 ? Blocks.STONE : much < 100 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                return true;
            }
            return false;
        }
        int wall = Math.max(Math.max(plan.top(x + 5, z), plan.top(x - 5, z)), Math.max(plan.top(x, z + 5), plan.top(x, z - 5))) - top;
        if (wall < 9 || plan.road(x, z) < 5 || plan.shore(x, z) < 3 || plan.isVillage(x, z)) {
            return false;
        }
        long luck = Math.floorMod(Mth.getSeed(x, 13, z) >> 16, 100L);
        // In patches, so most walls also have grass all the way in to them.
        if (Math.floorMod(Mth.getSeed(x >> 3, 14, z >> 3) >> 16, 10L) < 5 || luck > 55 || !level.getBlockState(pos.set(x, top, z)).is(BlockTags.DIRT)) {
            return false;
        }
        level.setBlock(pos, (luck < 20 ? Blocks.GRAVEL : luck < 34 ? Blocks.COBBLESTONE : luck < 42 ? Blocks.MOSSY_COBBLESTONE : luck < 50 ? Blocks.STONE : Blocks.COARSE_DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
        if (luck == 22 || luck == 36) {
            // Only inside this chunk and the ones right beside it, which a feature is allowed to change.
            for (BlockPos stone : BlockPos.betweenClosed(x - 1, top + 1, z - 1, x + 1, top + 2, z + 1)) {
                int far = Math.abs(stone.getX() - x) + Math.abs(stone.getZ() - z) + (stone.getY() - top - 1);
                if (far < 2 && level.getBlockState(stone).canBeReplaced()) {
                    level.setBlock(stone, (luck == 22 ? Blocks.STONE : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }
}
