package com.rhyslos.farming.forage;

import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Calendar.Month;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Gets fruit every fall. Once it's picked, it has to wait for next year. */
public class FruitLeavesBlock extends LeavesBlock {
    /** 0 is bare, 1 has ripe fruit and 2 has been picked this year. */
    public static final IntegerProperty FRUIT = IntegerProperty.create("fruit", 0, 2);

    private final Fruit fruit;

    public FruitLeavesBlock(Properties properties, Fruit fruit) {
        super(properties);
        this.fruit = fruit;
        registerDefaultState(defaultBlockState().setValue(FRUIT, 0));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        if (!level.getBlockState(pos).is(this)) {
            return;
        }
        int now = state.getValue(FRUIT);
        Month month = Calendar.month(level);
        if (month == Month.FALL && now == 0 && random.nextInt(12) == 0) {
            level.setBlock(pos, state.setValue(FRUIT, 1), Block.UPDATE_CLIENTS);
        } else if (now != 0 && (month == Month.WINTER || month == Month.SPRING)) {
            level.setBlock(pos, state.setValue(FRUIT, 0), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(FRUIT) != 1) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModItems.fruit(fruit), 1 + level.random.nextInt(2)));
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.setBlock(pos, state.setValue(FRUIT, 2), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRUIT);
    }
}
