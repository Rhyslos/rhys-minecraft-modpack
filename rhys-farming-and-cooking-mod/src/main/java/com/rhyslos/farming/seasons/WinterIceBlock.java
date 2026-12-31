package com.rhyslos.farming.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The ice of a winter night. It turns back into water in the morning, or whenever someone comes back later. */
public class WinterIceBlock extends IceBlock {
    public WinterIceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Winter.isFrostyNight(level)) {
            // Torches still melt it.
            super.randomTick(state, level, pos, random);
        } else {
            melt(state, level, pos);
        }
    }
}
