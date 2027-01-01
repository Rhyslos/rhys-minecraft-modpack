package com.rhyslos.blacksmithing.smelting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Locale;

/** The three furnaces for metal. They work the same way, but get hotter and faster. */
public class SmelterBlock extends BaseEntityBlock {
    public enum Kind implements StringRepresentable {
        /** Hot enough for copper, tin and bronze. */
        CRUDE_FURNACE(200, 1, 1.5F, 0.85F),
        /** With bellows next to it, it also does iron and steel. */
        BRICK_FORGE(140, 1, 1, 1),
        /** Melts several batches at a time into a mould. Needs a crucible, and bellows run by water. */
        FOUNDRY(100, 4, 0.75F, 1.15F);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        public final int ticks;
        public final int atOnce;
        /** How long heating takes, compared to a brick forge. */
        public final float heating;
        /** How long the metal stays hot afterwards, compared to a brick forge. */
        public final float keepsHeat;

        Kind(int ticks, int atOnce, float heating, float keepsHeat) {
            this.ticks = ticks;
            this.atOnce = atOnce;
            this.heating = heating;
            this.keepsHeat = keepsHeat;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<SmelterBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            propertiesCodec(), Kind.CODEC.fieldOf("kind").forGetter(block -> block.kind)).apply(instance, SmelterBlock::new));
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public final Kind kind;

    public SmelterBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SmelterBlockEntity smelter) {
            player.openMenu(smelter);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction front = state.getValue(FACING);
        double x = pos.getX() + 0.5 + front.getStepX() * 0.52 + (front.getAxis() == Direction.Axis.Z ? random.nextDouble() * 0.6 - 0.3 : 0);
        double z = pos.getZ() + 0.5 + front.getStepZ() * 0.52 + (front.getAxis() == Direction.Axis.X ? random.nextDouble() * 0.6 - 0.3 : 0);
        level.addParticle(ParticleTypes.FLAME, x, pos.getY() + 0.2 + random.nextDouble() * 0.3, z, 0, 0, 0);
        level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + (level.getBlockState(pos.above()).getBlock() instanceof HearthBlock ? 1.55 : 1.05), pos.getZ() + 0.5, 0, 0.03, 0);
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 1, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmelterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.SMELTER.get(), SmelterBlockEntity::tick);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
