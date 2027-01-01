package com.rhyslos.terrain.trees;

import com.rhyslos.terrain.TerrainConfig;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.trees.TreeShape.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.trunkplacers.GiantTrunkPlacer;

import java.util.Map;

/** Puts tall trees where Minecraft wanted to grow a small one, of the same kind. */
public final class BigTrees {
    /** The wood, the leaves that have to go with it, and the shape. Trees from other mods with leaves of their own are left alone. */
    private record Wood(Block leaves, Kind kind, float chance) {
    }

    private static final Map<Block, Wood> WOODS = Map.of(
            Blocks.OAK_LOG, new Wood(Blocks.OAK_LEAVES, Kind.OAK, 0.7F),
            Blocks.BIRCH_LOG, new Wood(Blocks.BIRCH_LEAVES, Kind.BIRCH, 0.9F),
            Blocks.SPRUCE_LOG, new Wood(Blocks.SPRUCE_LEAVES, Kind.SPRUCE, 0.9F),
            Blocks.JUNGLE_LOG, new Wood(Blocks.JUNGLE_LEAVES, Kind.JUNGLE, 0.6F),
            Blocks.ACACIA_LOG, new Wood(Blocks.ACACIA_LEAVES, Kind.ACACIA, 0.9F),
            Blocks.DARK_OAK_LOG, new Wood(Blocks.DARK_OAK_LEAVES, Kind.DARK_OAK, 0.6F),
            Blocks.CHERRY_LOG, new Wood(Blocks.CHERRY_LEAVES, Kind.CHERRY, 0.85F));

    public enum Result {
        /** Minecraft can go on and grow its own. */
        ORDINARY,
        GROWN,
        /** There's no room, since the other trees are so big. */
        NONE
    }

    private BigTrees() {
    }

    public static Result grow(WorldGenLevel level, Plan plan, BlockPos pos, TreeConfiguration tree, RandomSource random) {
        BlockState log = tree.trunkProvider.getState(random, pos);
        Wood wood = WOODS.get(log.getBlock());
        // The giant spruces and jungle trees stay the way Minecraft makes them.
        if (wood == null || tree.trunkPlacer instanceof GiantTrunkPlacer || !tree.foliageProvider.getState(random, pos).is(wood.leaves)) {
            return Result.ORDINARY;
        }
        float luck = random.nextFloat();
        if (luck >= TerrainConfig.BIG_TREES.get() || plan.road(pos.getX(), pos.getZ()) < 8 || isBuiltUp(level, pos)) {
            // Some small ones in between, and always beside houses and roads.
            return Result.ORDINARY;
        }
        if (random.nextFloat() > wood.chance || !place(level, TreeShape.grow(wood.kind, random.nextLong()), pos, log, wood.leaves.defaultBlockState())) {
            return Result.NONE;
        }
        return Result.GROWN;
    }

    /** Whether someone lives close by, so a crown would end up in their roof. */
    private static boolean isBuiltUp(WorldGenLevel level, BlockPos pos) {
        for (int dx = -9; dx <= 9; dx += 3) {
            for (int dz = -9; dz <= 9; dz += 3) {
                BlockState top = level.getBlockState(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset(dx, 0, dz)).below());
                if (top.is(BlockTags.PLANKS) || top.is(BlockTags.STAIRS) || top.is(BlockTags.SLABS) || top.is(BlockTags.WOOL) || top.is(Blocks.DIRT_PATH) || top.is(Blocks.FARMLAND) || top.is(Blocks.COBBLESTONE)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns false without changing anything if something is in the way. */
    public static boolean place(WorldGenLevel level, TreeShape tree, BlockPos pos, BlockState log, BlockState leaves) {
        BlockPos.MutableBlockPos here = new BlockPos.MutableBlockPos();
        if (!level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
            return false;
        }
        // Trunks need some distance, both from each other and from rock.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (level.getBlockState(here.setWithOffset(pos, dx, 2, dz)).is(BlockTags.LOGS)) {
                    return false;
                }
            }
        }
        for (TreeShape.Spot spot : tree.logs().keySet()) {
            here.setWithOffset(pos, spot.x(), spot.y(), spot.z());
            if (spot.y() > 2 && !isFree(level.getBlockState(here)) || level.isOutsideBuildHeight(here)) {
                return false;
            }
        }
        tree.logs().forEach((spot, lies) -> {
            here.setWithOffset(pos, spot.x(), spot.y(), spot.z());
            if (isFree(level.getBlockState(here))) {
                level.setBlock(here, log.setValue(RotatedPillarBlock.AXIS, lies == 0 ? Direction.Axis.X : lies == 1 ? Direction.Axis.Y : Direction.Axis.Z), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            // On a slope the roots go down to the ground.
            if (spot.y() == 0) {
                for (int down = 1; down < 5 && isFree(level.getBlockState(here.setWithOffset(pos, spot.x(), -down, spot.z()))); down++) {
                    level.setBlock(here, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        });
        tree.leaves().forEach((spot, far) -> {
            here.setWithOffset(pos, spot.x(), spot.y(), spot.z());
            BlockState there = level.getBlockState(here);
            if (there.isAir() || there.is(BlockTags.REPLACEABLE_BY_TREES) && there.getFluidState().isEmpty() && !there.is(BlockTags.LEAVES)) {
                level.setBlock(here, leaves.setValue(LeavesBlock.DISTANCE, far), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return true;
    }

    private static boolean isFree(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.LEAVES);
    }

    public static boolean placeYew(WorldGenLevel level, BlockPos pos, boolean old, RandomSource random) {
        return place(level, TreeShape.grow(old ? Kind.OLD_YEW : Kind.YEW, random.nextLong()), pos, ModBlocks.YEW_LOG.get().defaultBlockState(), ModBlocks.YEW_LEAVES.get().defaultBlockState());
    }
}
