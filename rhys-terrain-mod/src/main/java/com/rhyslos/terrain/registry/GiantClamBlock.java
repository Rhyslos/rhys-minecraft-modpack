package com.rhyslos.terrain.registry;

import com.mojang.serialization.MapCodec;
import com.rhyslos.terrain.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Closed while it has nothing. When its pearl is ready it opens a little, and then it opens all the way for whoever touches it.
 * It gives the pearl away, closes again, and starts on a new one. Nothing happens to it out of the water.
 */
public class GiantClamBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<GiantClamBlock> CODEC = simpleCodec(GiantClamBlock::new);
    public static final EnumProperty<Shell> SHELL = EnumProperty.create("shell", Shell.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** What can be in it. Other mods and datapacks can add to the list. */
    public static final ResourceKey<LootTable> PEARL = ResourceKey.create(Registries.LOOT_TABLE, Terrain.id("gameplay/giant_clam"));
    /** A block gets its turn about every 1365 ticks, so this is around ten days. */
    private static final int TURNS = 176;
    private static final int STAYS_OPEN = 50;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 9, 16);

    public enum Shell implements StringRepresentable {
        CLOSED("closed"), DROWSY("drowsy"), OPEN("open");

        private final String name;

        Shell(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public GiantClamBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHELL, Shell.CLOSED).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SHELL, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(SHELL) != Shell.DROWSY) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            server.setBlockAndUpdate(pos, state.setValue(SHELL, Shell.OPEN));
            server.playSound(null, pos, SoundEvents.SHULKER_BOX_OPEN, SoundSource.BLOCKS, 0.7F, 0.6F);
            server.scheduleTick(pos, this, STAYS_OPEN);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** You see the pearl for a moment before it's yours. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SHELL) != Shell.OPEN) {
            return;
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(PEARL).getRandomItems(params)) {
            popResource(level, pos.above(), stack);
        }
        level.setBlockAndUpdate(pos, state.setValue(SHELL, Shell.CLOSED));
        level.playSound(null, pos, SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 0.7F, 0.6F);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SHELL) == Shell.CLOSED && state.getValue(WATERLOGGED) && random.nextInt(TURNS) == 0) {
            level.setBlockAndUpdate(pos, state.setValue(SHELL, Shell.DROWSY));
        } else if (state.getValue(SHELL) == Shell.OPEN) {
            // In case the game was closed right while it was open.
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, side, beside, level, pos, besidePos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
