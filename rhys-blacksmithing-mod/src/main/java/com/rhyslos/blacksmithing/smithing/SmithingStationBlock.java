package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.rhylib.shared.WaterPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The flat stone you start hammering on, and the hammer that runs on water. */
public class SmithingStationBlock extends Block {
    private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 8, 16);

    private final boolean automatic;

    public SmithingStationBlock(Properties properties, boolean automatic) {
        super(properties);
        this.automatic = automatic;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            SmithingMenu.open(player, level, pos, automatic ? SmithingMenu.Station.WATER_HAMMER : SmithingMenu.Station.FLAT_STONE);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (automatic && WaterPower.isPowered(level, pos)) {
            level.addParticle(ParticleTypes.CRIT, pos.getX() + random.nextDouble(), pos.getY() + 1, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return automatic ? Shapes.block() : FLAT;
    }
}
