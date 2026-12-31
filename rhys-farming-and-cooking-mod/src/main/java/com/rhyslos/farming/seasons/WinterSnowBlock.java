package com.rhyslos.farming.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

/** Snow that melts in spring. You can build right through it. */
public class WinterSnowBlock extends SnowLayerBlock {
    public WinterSnowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return true;
    }

    /** Lets light through to the grass, which would turn into dirt under a drift otherwise. */
    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return false;
    }

    /** Drifts are low enough to walk over. Minecraft thinks animals and villagers can't get through five layers. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND && state.getValue(LAYERS) <= SnowCover.DEEPEST;
    }

    /** Mostly for snow that ended up under a roof. {@link SnowCover} takes care of the rest. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (SnowCover.cover(level) <= 0 || level.getBrightness(LightLayer.BLOCK, pos) > 11) {
            SnowCover.put(level, pos, Blocks.AIR.defaultBlockState());
        }
    }
}
