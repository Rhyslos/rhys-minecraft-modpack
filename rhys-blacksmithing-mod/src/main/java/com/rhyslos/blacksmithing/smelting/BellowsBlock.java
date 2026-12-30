package com.rhyslos.blacksmithing.smelting;

import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.rhylib.shared.WaterPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;

/** Pump it by hand to make the forge next to it hotter for a while, or let a water wheel do it. */
public class BellowsBlock extends Block {
    public static final BooleanProperty BLOWING = BooleanProperty.create("blowing");

    public BellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BLOWING, false));
    }

    /** Whether something blows on this position. */
    public static boolean isBlownOn(Level level, BlockPos pos, boolean onlyByWater) {
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            BlockState state = level.getBlockState(beside);
            if (state.getBlock() instanceof BellowsBlock && (!onlyByWater && state.getValue(BLOWING) || WaterPower.isPowered(level, beside))) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            server.setBlock(pos, state.setValue(BLOWING, true), Block.UPDATE_ALL);
            server.getBlockTicks().clearArea(BoundingBox.fromCorners(pos, pos));
            server.scheduleTick(pos, this, BlacksmithingConfig.BELLOWS_SECONDS.get() * 20);
            server.playSound(null, pos, SoundEvents.PLAYER_BREATH, SoundSource.BLOCKS, 1.0F, 0.6F);
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.2, 0.4, 0.03);
            player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.pumped", BlacksmithingConfig.BELLOWS_SECONDS.get()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(BLOWING, false), Block.UPDATE_ALL);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLOWING);
    }
}
