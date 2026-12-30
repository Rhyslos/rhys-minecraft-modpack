package com.rhyslos.survival.wood;

import com.rhyslos.survival.water.Water;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Turns when it touches running water: a river, or water that flows by. */
public class WaterWheelBlock extends RotatedPillarBlock {
    private static final VoxelShape ALONG_X = Block.box(4, 0, 0, 12, 16, 16);
    private static final VoxelShape ALONG_Z = Block.box(0, 0, 4, 16, 16, 12);

    public WaterWheelBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z));
    }

    public static boolean isTurning(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            FluidState fluid = level.getFluidState(beside);
            if (fluid.is(FluidTags.WATER) && (!fluid.isSource() || Water.in(level.getBiome(beside)) == Water.SAFE)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!isTurning(level, pos)) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + random.nextDouble(), pos.getY() + 0.1, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
        }
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.5F, 1.0F, false);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }
}
