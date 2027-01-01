package com.rhyslos.survival.wood;

import com.rhyslos.survival.SurvivalConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/** Finds the natural tree that a log belongs to. */
public final class TreeFinder {
    /** Fewer natural leaves than this, and it isn't a tree. */
    private static final int MIN_LEAVES = 4;
    private static final int MAX_LEAVES = 1500;
    /** How far sideways a tree can reach, so it doesn't spread through a whole forest. */
    private static final int MAX_REACH = 12;
    private static final TagKey<Block> DYNAMIC_BRANCHES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("dynamictrees", "branches"));

    public record Tree(Set<BlockPos> logs, Set<BlockPos> leaves) {
    }

    private TreeFinder() {
    }

    public static Optional<Tree> find(Level level, BlockPos start) {
        BlockState startState = level.getBlockState(start);
        // Trees from Dynamic Trees fall by themselves.
        if (!startState.is(BlockTags.LOGS) || startState.is(DYNAMIC_BRANCHES) || PlacedLogs.contains(level, start)) {
            return Optional.empty();
        }
        Set<BlockPos> logs = findLogs(level, start, startState.getBlock());
        if (logs.size() > SurvivalConfig.MAX_TREE_LOGS.get()) {
            return Optional.empty();
        }
        Set<BlockPos> leaves = findLeaves(level, logs);
        return leaves.size() < MIN_LEAVES ? Optional.empty() : Optional.of(new Tree(logs, leaves));
    }

    private static Set<BlockPos> findLogs(Level level, BlockPos start, Block wood) {
        int limit = SurvivalConfig.MAX_TREE_LOGS.get();
        Set<BlockPos> logs = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        logs.add(start.immutable());
        queue.add(start.immutable());
        while (!queue.isEmpty() && logs.size() <= limit) {
            BlockPos pos = queue.remove();
            // Diagonals count too, because branches are often only joined at the corners.
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (Math.abs(next.getX() - start.getX()) > MAX_REACH || Math.abs(next.getZ() - start.getZ()) > MAX_REACH) {
                    continue;
                }
                if (!logs.contains(next) && level.getBlockState(next).is(wood) && !PlacedLogs.contains(level, next)) {
                    BlockPos found = next.immutable();
                    logs.add(found);
                    queue.add(found);
                }
            }
        }
        return logs;
    }

    /**
     * Follows natural leaves outwards from the logs. Leaves know their distance to the nearest log, so only stepping
     * to a higher distance stops at the point where a neighbouring tree's leaves begin.
     */
    private static Set<BlockPos> findLeaves(Level level, Set<BlockPos> logs) {
        Set<BlockPos> leaves = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(logs);
        while (!queue.isEmpty() && leaves.size() < MAX_LEAVES) {
            BlockPos pos = queue.remove();
            BlockState state = level.getBlockState(pos);
            int distance = state.getBlock() instanceof LeavesBlock ? state.getValue(LeavesBlock.DISTANCE) : 0;
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                BlockState nextState = level.getBlockState(next);
                if (nextState.getBlock() instanceof LeavesBlock
                        && !nextState.getValue(LeavesBlock.PERSISTENT)
                        && nextState.getValue(LeavesBlock.DISTANCE) == distance + 1
                        && leaves.add(next)) {
                    queue.add(next);
                }
            }
        }
        return leaves;
    }
}
