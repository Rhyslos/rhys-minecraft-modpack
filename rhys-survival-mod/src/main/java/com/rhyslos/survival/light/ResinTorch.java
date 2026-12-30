package com.rhyslos.survival.light;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A torch that gives no light until something sets it on fire. */
public final class ResinTorch {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private ResinTorch() {
    }

    private static ItemInteractionResult light(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        // A burning torch in the other hand works too, so you can hold more torches in this one.
        InteractionHand lighter = Fire.canLight(player.getItemInHand(hand)) ? hand : Fire.other(hand);
        if (state.getValue(LIT) || !Fire.canLight(player.getItemInHand(lighter))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            Fire.useLighter(player, lighter);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Takes the torch off the wall or ground with an empty hand. If it's burning, it keeps burning. */
    private static InteractionResult take(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(state.getValue(LIT) ? ModItems.RESIN_TORCH.get() : ModItems.UNLIT_RESIN_TORCH.get()));
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static class Standing extends TorchBlock {
        public Standing(Properties properties) {
            super(ParticleTypes.FLAME, properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT)) {
                super.animateTick(state, level, pos, random);
            }
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return light(state, level, pos, player, hand);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return take(state, level, pos, player);
        }
    }

    public static class Wall extends WallTorchBlock {
        public Wall(Properties properties) {
            super(ParticleTypes.FLAME, properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT)) {
                super.animateTick(state, level, pos, random);
            }
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return light(state, level, pos, player, hand);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return take(state, level, pos, player);
        }
    }
}
