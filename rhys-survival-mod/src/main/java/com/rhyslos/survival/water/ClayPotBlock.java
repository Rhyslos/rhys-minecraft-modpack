package com.rhyslos.survival.water;

import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.light.Fire;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Holds water, snow or salt. Over a fire it boils water, melts snow and turns sea water into salt. */
public class ClayPotBlock extends Block {
    public static final int MAX_DRINKS = 4;
    public static final EnumProperty<Water> CONTENTS = EnumProperty.create("contents", Water.class);
    public static final IntegerProperty DRINKS = IntegerProperty.create("drinks", 0, MAX_DRINKS);
    /** Stands on long legs over a campfire. */
    public static final BooleanProperty LEGS = BooleanProperty.create("legs");
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    private final int speed;

    public ClayPotBlock(Properties properties, int speed) {
        super(properties);
        this.speed = speed;
        registerDefaultState(defaultBlockState().setValue(CONTENTS, Water.NONE).setValue(DRINKS, 0).setValue(LEGS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONTENTS, DRINKS, LEGS);
    }

    public static BlockState filled(BlockState state, Water water, int drinks) {
        WaterContents contents = WaterContents.of(water, Math.min(drinks, MAX_DRINKS));
        return state.setValue(CONTENTS, contents.water()).setValue(DRINKS, contents.drinks());
    }

    private static ItemStack asItem(BlockState state) {
        ItemStack stack = new ItemStack(state.getBlock());
        WaterContents.set(stack, WaterContents.of(state.getValue(CONTENTS), state.getValue(DRINKS)));
        return stack;
    }

    // Boiling

    private static boolean canBoil(BlockState state) {
        return state.getValue(CONTENTS).boiled() != state.getValue(CONTENTS);
    }

    private void startBoiling(BlockState state, LevelAccessor level, BlockPos pos) {
        if (canBoil(state) && Fire.warmsPlayers(level.getBlockState(pos.below())) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, SurvivalConfig.BOIL_SECONDS.get() * 20 / speed);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        startBoiling(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (direction != Direction.DOWN) {
            return state;
        }
        startBoiling(state, level, pos);
        return state.setValue(LEGS, neighbour.is(BlockTags.CAMPFIRES));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (canBoil(state) && Fire.warmsPlayers(level.getBlockState(pos.below()))) {
            level.setBlock(pos, state.setValue(CONTENTS, state.getValue(CONTENTS).boiled()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (canBoil(state) && Fire.warmsPlayers(level.getBlockState(pos.below()))) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.6, z, 0, 0.02, 0);
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.7, z, 0, 0.04, 0);
        }
    }

    // Rain and snow

    @Override
    public void handlePrecipitation(BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation) {
        Water inside = state.getValue(CONTENTS);
        int drinks = state.getValue(DRINKS);
        if (drinks >= MAX_DRINKS) {
            return;
        }
        if (precipitation == Biome.Precipitation.RAIN && (inside == Water.NONE || inside.isLiquid())) {
            level.setBlock(pos, filled(state, inside == Water.NONE ? Water.SAFE : inside, drinks + 1), Block.UPDATE_ALL);
        } else if (precipitation == Biome.Precipitation.SNOW && (inside == Water.NONE || inside == Water.SNOW)) {
            level.setBlock(pos, filled(state, Water.SNOW, drinks + 1), Block.UPDATE_ALL);
        }
    }

    // Using it

    /** An empty hand drinks from it, or takes the salt. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Water inside = state.getValue(CONTENTS);
        int drinks = state.getValue(DRINKS);
        if (!player.getMainHandItem().isEmpty() || !inside.isLiquid() && inside != Water.SALT) {
            return InteractionResult.PASS;
        }
        if (inside != Water.SALT && !Drinking.canDrink(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (inside == Water.SALT) {
                ItemStack salt = new ItemStack(ModItems.SALT.get(), drinks);
                if (!player.getInventory().add(salt)) {
                    player.drop(salt, false);
                }
                change(state, level, pos, Water.NONE, 0, SoundEvents.SAND_BREAK);
            } else {
                Drinking.drink(serverPlayer, inside, Drinking.WATER_PER_DRINK);
                change(state, level, pos, inside, drinks - 1, SoundEvents.GENERIC_DRINK);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void change(BlockState state, Level level, BlockPos pos, Water water, int drinks, SoundEvent sound) {
        level.setBlock(pos, filled(state, water, drinks), Block.UPDATE_ALL);
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Water inside = state.getValue(CONTENTS);
        int drinks = state.getValue(DRINKS);
        boolean takesWater = inside == Water.NONE || inside.isLiquid() && drinks < MAX_DRINKS;
        boolean takesSnow = inside == Water.NONE || inside == Water.SNOW && drinks < MAX_DRINKS;

        if (held.getItem() instanceof WaterskinItem skin) {
            return useWaterskin(held, skin, state, level, pos);
        }
        if (held.is(Items.WATER_BUCKET) && takesWater) {
            if (!level.isClientSide) {
                Water poured = WaterContents.get(held).water();
                change(state, level, pos, inside.mixedWith(poured.isLiquid() ? poured : Water.STILL), MAX_DRINKS, SoundEvents.BUCKET_EMPTY);
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.is(Items.GLASS_BOTTLE) && inside.isLiquid()) {
            if (!level.isClientSide) {
                ItemStack bottle = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                bottle.set(ModComponents.WATER, WaterContents.of(inside, 1));
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, bottle));
                change(state, level, pos, inside, drinks - 1, SoundEvents.BOTTLE_FILL);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if ((held.is(Items.SNOWBALL) || held.is(Items.SNOW_BLOCK)) && takesSnow) {
            if (!level.isClientSide) {
                change(state, level, pos, Water.SNOW, held.is(Items.SNOW_BLOCK) ? MAX_DRINKS : drinks + 1, SoundEvents.SNOW_PLACE);
                held.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Safe water goes from the pot to the waterskin. Anything that needs boiling goes the other way. */
    private static ItemInteractionResult useWaterskin(ItemStack held, WaterskinItem skin, BlockState state, Level level, BlockPos pos) {
        Water inside = state.getValue(CONTENTS);
        int drinks = state.getValue(DRINKS);
        WaterContents carried = WaterContents.get(held);
        boolean fill = inside == Water.SAFE && carried.drinks() < skin.size() && (carried.drinks() == 0 || carried.water() == Water.SAFE);
        boolean pour = carried.drinks() > 0 && drinks < MAX_DRINKS && (inside == Water.NONE || inside.isLiquid())
                // Don't ruin a pot of clean water by accident.
                && !(inside == Water.SAFE && carried.water() != Water.SAFE);
        if (!fill && !pour) {
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide) {
            int moved = fill ? Math.min(drinks, skin.size() - carried.drinks()) : Math.min(carried.drinks(), MAX_DRINKS - drinks);
            WaterContents.set(held, fill ? WaterContents.of(Water.SAFE, carried.drinks() + moved) : carried.withDrinks(carried.drinks() - moved));
            change(state, level, pos, fill ? inside : inside.mixedWith(carried.water()), fill ? drinks - moved : drinks + moved, fill ? SoundEvents.BOTTLE_FILL : SoundEvents.BOTTLE_EMPTY);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    // Placing and breaking, which keep what's inside

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        WaterContents inside = WaterContents.get(context.getItemInHand());
        return filled(defaultBlockState(), inside.water(), inside.drinks())
                .setValue(LEGS, context.getLevel().getBlockState(context.getClickedPos().below()).is(BlockTags.CAMPFIRES));
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(asItem(state));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return asItem(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
