package com.rhyslos.farming.forage;

import com.rhyslos.farming.Farming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Takes several times longer to grow than a normal tree. */
public class FruitSaplingBlock extends SaplingBlock {
    public FruitSaplingBlock(Properties properties, Fruit fruit) {
        super(new TreeGrower(Farming.MOD_ID + ":" + fruit.id(), Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Farming.id(fruit.id() + "_tree"))), Optional.empty()), properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            super.randomTick(state, level, pos, random);
        }
    }
}
