package com.rhyslos.terrain.world;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import it.unimi.dsi.fastutil.shorts.ShortList;
import it.unimi.dsi.fastutil.shorts.ShortPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Fills rivers and lakes with water, before anything else is placed. The ground already has the shape of them. */
public class WaterFeature extends Feature<NoneFeatureConfiguration> {
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final int SEAL = 4;

    public WaterFeature() {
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
                int ground = plan.top(x, z);
                int water = plan.water(x, z);
                if (water == Tile.DRY) {
                    if (plan.shore(x, z) < 3) {
                        seal(level, pos, x, ground, z);
                    }
                    if (plan.shore(x, z) < 6.5 && plan.height(x, z) < Shape.SEA + 2.6 && plan.lowlands(x, z) > 0.5 && Math.floorMod(Mth.getSeed(x >> 1, 8, z >> 1) >> 16, 6L) > plan.shore(x, z) - 2
                            && level.getBlockState(pos.set(x, ground, z)).is(BlockTags.DIRT)) {
                        level.setBlock(pos, Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    if (plan.shore(x, z) < 8 && plan.beach(x, z) && level.getBlockState(pos.set(x, ground, z)).is(BlockTags.DIRT)) {
                        level.setBlock(pos.set(x, ground - 1, z), Blocks.SANDSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                        level.setBlock(pos.set(x, ground, z), Blocks.SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    continue;
                }
                placed = true;
                seal(level, pos, x, ground, z);
                level.setBlock(pos.set(x, ground, z), bed(x, z, water - ground), Block.UPDATE_CLIENTS);
                for (int y = ground + 1; y <= water; y++) {
                    level.setBlock(pos.set(x, y, z), WATER, Block.UPDATE_CLIENTS);
                }
                int top = plan.fallsFrom(x, z, water);
                // A curtain of falling water. The water above it keeps it going.
                for (int y = water + 1; y <= top; y++) {
                    level.setBlock(pos.set(x, y, z), WATER.setValue(LiquidBlock.LEVEL, y == top ? 1 : 8), Block.UPDATE_CLIENTS);
                }
            }
        }
        calm(level.getChunk(chunk.x, chunk.z), plan);
        return placed;
    }

    /**
     * Minecraft marks a lot of water to be checked when a player gets there, in case it should start flowing. All the water in our
     * rivers, lakes and seas is level and has ground around it, so that would only keep the server busy.
     */
    private static void calm(ChunkAccess chunk, Plan plan) {
        ShortList[] marked = chunk.getPostProcessing();
        for (int i = 0; i < marked.length; i++) {
            if (marked[i] == null || marked[i].isEmpty()) {
                continue;
            }
            int section = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            marked[i].removeIf((ShortPredicate) spot -> {
                // The same way around as in ProtoChunk.packOffsetCoordinates.
                int x = chunk.getPos().getMinBlockX() + (spot & 15);
                int y = section + (spot >> 4 & 15);
                int z = chunk.getPos().getMinBlockZ() + (spot >> 8 & 15);
                return y <= Shape.SEA && y > plan.top(x, z) && (plan.water(x, z) == Shape.SEA && plan.fallsFrom(x, z, Shape.SEA) == Shape.SEA || plan.inland(x, z) < 0);
            });
        }
    }

    /** Closes caves that were dug right under the water. */
    private static void seal(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int ground, int z) {
        for (int y = ground; y > ground - SEAL; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                level.setBlock(pos, y == ground ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        BlockState top = level.getBlockState(pos.set(x, ground + 1, z));
        if (!top.isAir() && top.is(BlockTags.SNOW)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Gravel in the middle, with sand, clay and stones in patches. */
    private static BlockState bed(int x, int z, int deep) {
        long patch = Mth.getSeed(x >> 2, 3, z >> 2);
        int pick = (int) Math.floorMod(patch >> 16, 20L);
        if (pick < 2) {
            return Blocks.CLAY.defaultBlockState();
        }
        if (pick < 4 && Math.floorMod(Mth.getSeed(x, 5, z) >> 16, 2L) == 0) {
            return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        return pick < 10 - deep ? Blocks.SAND.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
    }
}
