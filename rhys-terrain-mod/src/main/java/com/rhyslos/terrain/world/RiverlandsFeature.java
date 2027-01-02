package com.rhyslos.terrain.world;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.trees.WillowFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Willows, reeds, sandbanks, flowers and stepping stones along the streams in the Riverlands, one chunk at a time. */
public class RiverlandsFeature extends Feature<NoneFeatureConfiguration> {
    private static final Block[] FLOWERS = {Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM};

    public RiverlandsFeature() {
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
                double out = plan.shore(x, z);
                if (out <= 0 || out > 5 || plan.road(x, z) < 4 || plan.isVillage(x, z) || !level.getBiome(pos.set(x, Shape.SEA, z)).is(MountainBiomes.RIVERLANDS)) {
                    continue;
                }
                placed |= bank(level, pos, x, plan.top(x, z), z, out, random);
            }
        }
        // Most chunks with a stream have a willow, and now and then there are two or three together.
        for (int i = random.nextInt(5) == 0 ? 4 : 2; i > 0; i--) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            if (plan.shore(x, z) > 1 && plan.shore(x, z) < 8 && plan.road(x, z) > 9 && !plan.isVillage(x, z) && level.getBiome(pos.set(x, Shape.SEA, z)).is(MountainBiomes.RIVERLANDS)) {
                placed |= WillowFeature.grow(level, new BlockPos(x, plan.top(x, z) + 1, z), random.nextInt(5) == 0, random);
            }
        }
        if (random.nextInt(4) == 0) {
            placed |= flowers(level, plan, chunk, random);
        }
        if (random.nextInt(5) == 0) {
            placed |= stones(level, plan, chunk, random);
        }
        return placed;
    }

    /** Patches of sand and gravel by the water, and reeds standing in groups. */
    private static boolean bank(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int top, int z, double out, RandomSource random) {
        if (!level.getBlockState(pos.set(x, top, z)).is(BlockTags.DIRT)) {
            return false;
        }
        int patch = (int) Math.floorMod(Mth.getSeed(x >> 3, 31, z >> 3) >> 16, 12L);
        if (patch < 3 && out < 2 + Math.floorMod(Mth.getSeed(x, 32, z) >> 16, 3L)) {
            level.setBlock(pos, (patch == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState(), Block.UPDATE_CLIENTS);
            return true;
        }
        if (patch > 7 && out < 1.5 && random.nextInt(3) > 0 && level.getBlockState(pos.set(x, top + 1, z)).canBeReplaced() && Blocks.SUGAR_CANE.defaultBlockState().canSurvive(level, pos)) {
            for (int y = top + 1; y <= top + 1 + random.nextInt(3) && level.getBlockState(pos.set(x, y, z)).canBeReplaced(); y++) {
                level.setBlock(pos, Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 0), Block.UPDATE_CLIENTS);
            }
            return true;
        }
        return false;
    }

    private static boolean flowers(WorldGenLevel level, Plan plan, ChunkPos chunk, RandomSource random) {
        int middleX = chunk.getMinBlockX() + random.nextInt(16);
        int middleZ = chunk.getMinBlockZ() + random.nextInt(16);
        Block flower = FLOWERS[random.nextInt(FLOWERS.length)];
        boolean placed = false;
        for (int i = 0; i < 26; i++) {
            int x = middleX + random.nextInt(6) - random.nextInt(6);
            int z = middleZ + random.nextInt(6) - random.nextInt(6);
            BlockPos pos = new BlockPos(x, plan.top(x, z) + 1, z);
            if (level.getBlockState(pos).isAir() && level.getBiome(pos).is(MountainBiomes.RIVERLANDS) && flower.defaultBlockState().canSurvive(level, pos)) {
                level.setBlock(pos, flower.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed = true;
            }
        }
        return placed;
    }

    /** Stones to hop across on, where a stream is narrow. */
    private static boolean stones(WorldGenLevel level, Plan plan, ChunkPos chunk, RandomSource random) {
        for (int tries = 0; tries < 12; tries++) {
            int x = chunk.getMinBlockX() + random.nextInt(16);
            int z = chunk.getMinBlockZ() + random.nextInt(16);
            if (plan.water(x, z) != Shape.SEA || plan.riverlands(x, z) < 0.5 || plan.road(x, z) < 6) {
                continue;
            }
            for (int side = 0; side < 2; side++) {
                int dx = side == 0 ? 1 : 0;
                int from = 0;
                int to = 0;
                while (from > -8 && plan.water(x + dx * from, z + (1 - dx) * from) != Tile.DRY) {
                    from--;
                }
                while (to < 8 && plan.water(x + dx * to, z + (1 - dx) * to) != Tile.DRY) {
                    to++;
                }
                if (to - from < 4 || to - from > 9) {
                    continue;
                }
                for (int i = from + 1; i < to; i++) {
                    // One block to hop over between two stones.
                    if ((i - from) % 2 == 0) {
                        int stoneX = x + dx * i;
                        int stoneZ = z + (1 - dx) * i;
                        for (int y = Shape.SEA; y > Shape.SEA - 4 && !level.getFluidState(new BlockPos(stoneX, y, stoneZ)).isEmpty(); y--) {
                            level.setBlock(new BlockPos(stoneX, y, stoneZ), (random.nextInt(3) == 0 ? Blocks.STONE : random.nextBoolean() ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE).defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                return true;
            }
        }
        return false;
    }
}
