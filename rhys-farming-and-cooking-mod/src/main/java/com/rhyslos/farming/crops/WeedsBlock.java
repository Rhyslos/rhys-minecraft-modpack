package com.rhyslos.farming.crops;

import com.mojang.serialization.MapCodec;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Slows down the crops around it. Pull it out to get grass fibre. */
public class WeedsBlock extends BushBlock {
    public static final MapCodec<WeedsBlock> CODEC = simpleCodec(WeedsBlock::new);
    public static final BooleanProperty TALL = BooleanProperty.create("tall");

    public WeedsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TALL, false));
    }

    /** Called now and then for every piece of farmland. Watered soil barely gets any. */
    public static void maybeSprout(ServerLevel level, BlockPos farmland, int moisture, RandomSource random) {
        double chance = (moisture > 0 ? 0.0008 : 0.012) * FarmingConfig.WEEDS.get();
        if (random.nextDouble() >= chance) {
            return;
        }
        // On the soil itself, or right beside it if something is growing there.
        BlockPos above = farmland.above();
        BlockPos spot = level.isEmptyBlock(above) ? above : above.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
        BlockState weeds = ModBlocks.WEEDS.get().defaultBlockState();
        if (level.isEmptyBlock(spot) && weeds.canSurvive(level, spot)) {
            level.setBlock(spot, weeds, Block.UPDATE_ALL);
        }
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.getBlock() instanceof FarmBlock;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(TALL) && random.nextInt(15) == 0) {
            level.setBlock(pos, state.setValue(TALL, true), Block.UPDATE_ALL);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        Item fibre = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "grass_fibre"));
        return List.of(new ItemStack(fibre == Items.AIR ? Items.WHEAT_SEEDS : fibre, state.getValue(TALL) ? 2 : 1));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(2, 0, 2, 14, state.getValue(TALL) ? 13 : 6, 14);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TALL);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }
}
