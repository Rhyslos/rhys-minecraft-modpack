package com.rhyslos.survival.wood;

import com.mojang.serialization.MapCodec;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Cuts logs into planks by itself, as long as a turning water wheel stands next to it. */
public class SawmillBlock extends BaseEntityBlock {
    public static final MapCodec<SawmillBlock> CODEC = simpleCodec(SawmillBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 9, 16);
    private static final int LOGS = 0;
    private static final int PLANKS = 1;

    public SawmillBlock(Properties properties) {
        super(properties);
    }

    public static boolean hasPower(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos beside = pos.relative(direction);
            if (level.getBlockState(beside).is(ModBlocks.WATER_WHEEL) && WaterWheelBlock.isTurning(level, beside)) {
                return true;
            }
        }
        return false;
    }

    public static class Entity extends BlockEntity implements WorldlyContainer {
        private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
        private int progress;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.SAWMILL.get(), pos, state);
        }

        public static void tick(Level level, BlockPos pos, BlockState state, Entity sawmill) {
            if (level.getGameTime() % 10 == 0 && level instanceof ServerLevel server) {
                sawmill.saw(server, 10);
            }
        }

        public void saw(ServerLevel level, int ticks) {
            ItemStack log = items.get(LOGS);
            ItemStack cut = log.isEmpty() ? ItemStack.EMPTY : planksFrom(level, log);
            ItemStack done = items.get(PLANKS);
            boolean fits = done.isEmpty() || ItemStack.isSameItemSameComponents(done, cut) && done.getCount() + cut.getCount() <= done.getMaxStackSize();
            if (cut.isEmpty() || !fits || !hasPower(level, worldPosition)) {
                progress = 0;
                return;
            }
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, log), worldPosition.getX() + 0.5, worldPosition.getY() + 0.7, worldPosition.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.03);
            if (progress == 0) {
                level.playSound(null, worldPosition, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.6F, 0.7F);
            }
            progress += ticks;
            if (progress >= SurvivalConfig.SAW_SECONDS.get() * 20) {
                progress = 0;
                log.shrink(1);
                if (done.isEmpty()) {
                    items.set(PLANKS, cut);
                } else {
                    done.grow(cut.getCount());
                }
                setChanged();
            }
        }

        /** Uses the normal recipe to find the right wood, so it works with trees from other mods. */
        private static ItemStack planksFrom(ServerLevel level, ItemStack log) {
            CraftingInput input = CraftingInput.of(1, 1, List.of(log.copyWithCount(1)));
            return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                    .filter(result -> result.is(ItemTags.PLANKS))
                    .map(result -> result.copyWithCount(SurvivalConfig.SAWMILL_PLANKS.get())).orElse(ItemStack.EMPTY);
        }

        // Hoppers put logs in from the top and sides, and take planks out at the bottom.

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? new int[]{PLANKS} : new int[]{LOGS};
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == LOGS && stack.is(ItemTags.LOGS);
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == PLANKS;
        }

        @Override
        public int getContainerSize() {
            return items.size();
        }

        @Override
        public boolean isEmpty() {
            return items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
            setChanged();
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ContainerHelper.takeItem(items, slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            items.set(slot, stack);
            setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(this, player);
        }

        @Override
        public void clearContent() {
            items.clear();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ContainerHelper.saveAllItems(tag, items, registries);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            items.clear();
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(ItemTags.LOGS) || !(level.getBlockEntity(pos) instanceof Entity sawmill)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack inside = sawmill.getItem(LOGS);
            int moved = inside.isEmpty() ? held.getCount() : ItemStack.isSameItemSameComponents(inside, held) ? Math.min(held.getCount(), inside.getMaxStackSize() - inside.getCount()) : 0;
            if (moved > 0) {
                sawmill.setItem(LOGS, held.copyWithCount(inside.getCount() + moved));
                held.consume(moved, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            if (!hasPower(level, pos)) {
                player.displayClientMessage(Component.translatable("message.rhys_survival.sawmill_needs_wheel"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** An empty hand takes the planks, or the logs if there are no planks. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity sawmill) {
            ItemStack taken = sawmill.removeItem(sawmill.getItem(PLANKS).isEmpty() ? LOGS : PLANKS, 64);
            if (!taken.isEmpty() && !player.getInventory().add(taken)) {
                player.drop(taken, false);
            }
            if (!hasPower(level, pos)) {
                player.displayClientMessage(Component.translatable("message.rhys_survival.sawmill_needs_wheel"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SAWMILL.get(), Entity::tick);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
