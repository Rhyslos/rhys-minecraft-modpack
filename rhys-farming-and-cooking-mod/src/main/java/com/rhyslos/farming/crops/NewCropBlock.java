package com.rhyslos.farming.crops;

import com.mojang.serialization.MapCodec;
import com.rhyslos.farming.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vegetables, grains and hops with four stages. Herbs only have two. */
public class NewCropBlock extends CropBlock {
    private final Crop crop;

    public NewCropBlock(Properties properties, Crop crop) {
        super(properties);
        this.crop = crop;
    }

    public static class Herb extends NewCropBlock {
        public Herb(Properties properties, Crop crop) {
            super(properties, crop);
        }

        @Override
        protected IntegerProperty getAgeProperty() {
            return BlockStateProperties.AGE_1;
        }

        @Override
        public int getMaxAge() {
            return 1;
        }
    }

    // These are asked for while the block is still being made, so they can't look at the crop.

    @Override
    protected IntegerProperty getAgeProperty() {
        return BlockStateProperties.AGE_3;
    }

    @Override
    public int getMaxAge() {
        return 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(getAgeProperty());
    }

    public Crop crop() {
        return crop;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return ModItems.seeds(crop);
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return 1;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(0, 0, 0, 16, 4 + 10.0 * getAge(state) / getMaxAge(), 16);
    }

    @Override
    public MapCodec<? extends CropBlock> codec() {
        return simpleCodec(properties -> new NewCropBlock(properties, crop));
    }
}
