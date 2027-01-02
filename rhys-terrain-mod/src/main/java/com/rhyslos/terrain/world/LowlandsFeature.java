package com.rhyslos.terrain.world;

import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Bushes, small bent trees, boulders and bare patches, one chunk at a time. */
public class LowlandsFeature extends Feature<NoneFeatureConfiguration> {
    private static final Block[] STONES = {Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF};

    public LowlandsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        ChunkPos chunk = new ChunkPos(context.origin());
        Plan plan = WorldPlan.of(level);
        // Some parts have a lot of bushes, and others hardly any.
        double lush = Mth.clamp(0.5 + Math.sin(chunk.x * 0.55 + Math.cos(chunk.z * 0.4) * 2) * 0.35 + Math.cos(chunk.z * 0.47 - chunk.x * 0.2) * 0.35, 0, 1);
        boolean placed = false;
        if (random.nextInt(3) == 0) {
            placed |= patch(level, plan, spot(level, plan, chunk, random), random);
        }
        for (int i = random.nextInt(6) == 0 ? random.nextInt(3) + 2 : random.nextInt(5) == 0 ? 1 : 0; i > 0; i--) {
            placed |= boulder(level, spot(level, plan, chunk, random), random);
        }
        for (int i = (int) (lush * 5) + random.nextInt(2); i > 0; i--) {
            placed |= bush(level, spot(level, plan, chunk, random), random);
        }
        if (random.nextDouble() < 0.1 + lush * 0.3) {
            placed |= tree(level, spot(level, plan, chunk, random), random);
        }
        // The grass itself is green, with tufts that have dried and stay golden.
        for (int i = random.nextInt(3); i > 0; i--) {
            placed |= tufts(level, spot(level, plan, chunk, random), random);
        }
        return placed;
    }

    private static boolean tufts(WorldGenLevel level, BlockPos middle, RandomSource random) {
        if (middle == null) {
            return false;
        }
        for (int i = 6 + random.nextInt(14); i > 0; i--) {
            int x = middle.getX() + random.nextInt(5) - random.nextInt(5);
            int z = middle.getZ() + random.nextInt(5) - random.nextInt(5);
            BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
            if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && level.getBlockState(ground.above()).isAir()) {
                level.setBlock(ground.above(), ModBlocks.GOLDEN_GRASS.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    /** The ground at a random place in this chunk, or null if nothing should be there. */
    private static BlockPos spot(WorldGenLevel level, Plan plan, ChunkPos chunk, RandomSource random) {
        int x = chunk.getMinBlockX() + random.nextInt(16);
        int z = chunk.getMinBlockZ() + random.nextInt(16);
        BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
        boolean free = level.getBlockState(ground).is(BlockTags.DIRT) && level.getFluidState(ground.above()).isEmpty() && level.getBiome(ground).is(MountainBiomes.LOWLANDS)
                && (plan == null || plan.road(x, z) > 7 && !plan.isVillage(x, z));
        return free ? ground : null;
    }

    private static boolean patch(WorldGenLevel level, Plan plan, BlockPos middle, RandomSource random) {
        if (middle == null) {
            return false;
        }
        double wide = 2 + random.nextDouble() * 3;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.hypot(dx, dz * 1.4) + random.nextDouble() * 1.5 > wide) {
                    continue;
                }
                int x = middle.getX() + dx;
                int z = middle.getZ() + dz;
                BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
                if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && level.getFluidState(ground.above()).isEmpty()) {
                    int luck = random.nextInt(10);
                    level.setBlock(ground, (luck < 5 ? Blocks.COARSE_DIRT : luck < 9 ? Blocks.GRAVEL : Blocks.COBBLESTONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    /** Round, and a third of it is in the ground. */
    private static boolean boulder(WorldGenLevel level, BlockPos ground, RandomSource random) {
        if (ground == null) {
            return false;
        }
        double size = 0.8 + random.nextDouble() * random.nextDouble() * 2.4;
        double high = size * (0.7 + random.nextDouble() * 0.5);
        int reach = (int) Math.ceil(size);
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-reach, -reach, -reach), ground.offset(reach, reach + 1, reach))) {
            double dx = (pos.getX() - ground.getX()) / size;
            double dy = (pos.getY() - ground.getY() - high * 0.35) / high;
            double dz = (pos.getZ() - ground.getZ()) / size;
            if (dx * dx + dy * dy + dz * dz + random.nextDouble() * 0.25 < 1.05 && (level.getBlockState(pos).canBeReplaced() || level.getBlockState(pos).is(BlockTags.DIRT))) {
                level.setBlock(pos, STONES[random.nextInt(STONES.length)].defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    private static BlockState leaves(RandomSource random) {
        return (random.nextInt(4) == 0 ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, 1);
    }

    /** Often a few close together. */
    private static boolean bush(WorldGenLevel level, BlockPos first, RandomSource random) {
        if (first == null) {
            return false;
        }
        for (int i = random.nextInt(4); i >= 0; i--) {
            int x = first.getX() + (i == 0 ? 0 : random.nextInt(9) - 4);
            int z = first.getZ() + (i == 0 ? 0 : random.nextInt(9) - 4);
            BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
            if (!level.getBlockState(ground).is(BlockTags.DIRT) || !level.getBlockState(ground.above()).canBeReplaced() || !level.getFluidState(ground.above()).isEmpty()) {
                continue;
            }
            level.setBlock(ground.above(), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
            BlockState leaves = leaves(random);
            for (int side = 0; side < 5; side++) {
                BlockPos pos = ground.above().offset(side == 0 ? 1 : side == 1 ? -1 : 0, side == 4 ? 1 : 0, side == 2 ? 1 : side == 3 ? -1 : 0);
                if (level.getBlockState(pos).canBeReplaced() && (side == 4 || random.nextInt(5) > 0)) {
                    level.setBlock(pos, leaves, Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    /** Small, and bent the same way as all the others by the wind. */
    private static boolean tree(WorldGenLevel level, BlockPos ground, RandomSource random) {
        if (ground == null) {
            return false;
        }
        int tall = 3 + random.nextInt(2);
        BlockPos top = ground;
        for (int i = 1; i <= tall; i++) {
            top = ground.offset(i >= tall ? 2 : i >= tall - 1 ? 1 : 0, i, 0);
            if (!level.getBlockState(top).canBeReplaced()) {
                return false;
            }
        }
        for (int i = 1; i <= tall; i++) {
            level.setBlock(ground.offset(i >= tall ? 2 : i >= tall - 1 ? 1 : 0, i, 0), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState leaves = leaves(random);
        for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, 0, -2), top.offset(3, 1, 2))) {
            double far = Math.hypot(pos.getX() - top.getX() - 0.5, pos.getZ() - top.getZ()) + (pos.getY() - top.getY()) * 1.1;
            if (far + random.nextDouble() * 0.6 < 2.6 && level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, leaves, Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }
}
