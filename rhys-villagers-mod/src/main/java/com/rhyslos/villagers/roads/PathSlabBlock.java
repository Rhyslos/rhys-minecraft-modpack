package com.rhyslos.villagers.roads;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half a dirt path. It's a tiny bit lower than other slabs, so every step on a road is the same height. */
public class PathSlabBlock extends SlabBlock {
    private static final VoxelShape BOTTOM = box(0, 0, 0, 16, 7, 16);
    private static final VoxelShape TOP = box(0, 8, 0, 16, 15, 16);
    private static final VoxelShape BOTH = box(0, 0, 0, 16, 15, 16);

    public PathSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(TYPE)) {
            case BOTTOM -> BOTTOM;
            case TOP -> TOP;
            case DOUBLE -> BOTH;
        };
    }
}
