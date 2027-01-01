package com.rhyslos.farming.cooking;

import com.rhyslos.farming.cooking.DishRecipe.Base;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.rhylib.shared.Discoveries;
import com.rhyslos.rhylib.shared.Fuel;
import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Cooks one dish at a time, and keeps going as long as there's more of the same. */
public class OvenBlockEntity extends BaseContainerBlockEntity {
    public static final int INGREDIENTS = 4;
    public static final int BASE = 4;
    public static final int FUEL = 5;
    public static final int OUTPUT = 6;
    public static final int SIZE = 7;
    public static final int COOK_TICKS = 200;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    /** What's in the oven right now. */
    private ItemStack cooking = ItemStack.EMPTY;
    private int progress;
    private int burning;
    private int burnTime = 1;
    private int fireSpeed = 1;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? progress * 100 / COOK_TICKS : index == 1 ? burning * 100 / Math.max(burnTime, 1) : cooking.isEmpty() ? 0 : 1;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return OvenMenu.DATA;
        }
    };

    public OvenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.OVEN_ENTITY.get(), pos, state);
    }

    public static boolean isBase(ItemStack stack) {
        return stack.is(ModItems.PANS) || stack.is(ModItems.POTS);
    }

    private Base base() {
        return items.get(BASE).is(ModItems.PANS) ? Base.PAN : items.get(BASE).is(ModItems.POTS) ? Base.POT : Base.OVEN;
    }

    /** The dish these ingredients make, if it's a real one. */
    public static Optional<RecipeHolder<DishRecipe>> find(Level level, Base base, List<ItemStack> ingredients) {
        DishRecipe.Input input = new DishRecipe.Input(base, ingredients);
        return level.getRecipeManager().getRecipesFor(ModRecipes.DISH.get(), input, level).stream().min(Comparator.comparingInt(found -> found.value().vagueness()));
    }

    /** Puts one of everything in the oven. What doesn't make a dish becomes plain mash. */
    public boolean cook(ServerPlayer player) {
        List<ItemStack> ingredients = items.subList(0, INGREDIENTS);
        if (!cooking.isEmpty() || ingredients.stream().allMatch(ItemStack::isEmpty) || burning <= 0 && burnTime(items.get(FUEL)) <= 0) {
            return false;
        }
        Optional<RecipeHolder<DishRecipe>> dish = find(level, base(), ingredients);
        SkillBox missing = player == null || dish.isEmpty() ? null : Skills.missing(player, dish.get().value().result());
        if (missing != null) {
            Skills.tell(player, missing);
            return false;
        }
        SkillBox trying = player == null || dish.isEmpty() ? null : Skills.trying(player, dish.get().value().result());
        if (trying != null && !Skills.attempt(player, trying)) {
            // Not what it should have been, but you can eat it.
            dish = Optional.empty();
        }
        cooking = dish.map(found -> found.value().result().copy()).orElseGet(() -> new ItemStack(ModItems.dish("plain_mash")));
        for (int i = 0; i < INGREDIENTS; i++) {
            ItemStack remainder = items.get(i).getCraftingRemainingItem();
            items.get(i).shrink(1);
            if (!remainder.isEmpty()) {
                if (items.get(i).isEmpty()) {
                    items.set(i, remainder);
                } else {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), remainder);
                }
            }
        }
        if (player != null && dish.isPresent()) {
            Skills.made(player, cooking);
        }
        if (player != null && dish.isPresent() && Discoveries.learn(player, dish.get().id())) {
            player.displayClientMessage(Component.translatable("message.rhys_farming.learned", cooking.getHoverName()), false);
        }
        progress = 0;
        setChanged();
        return true;
    }

    private static int burnTime(ItemStack stack) {
        return stack.isEmpty() ? 0 : stack.getBurnTime(RecipeType.SMELTING);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, OvenBlockEntity oven) {
        if (level instanceof ServerLevel server) {
            oven.work(server, 1);
        }
    }

    public void work(ServerLevel level, int ticks) {
        burning = Math.max(burning - ticks, 0);
        if (!cooking.isEmpty()) {
            if (burning <= 0 && burnTime(items.get(FUEL)) > 0) {
                burning = burnTime = burnTime(items.get(FUEL));
                fireSpeed = Fuel.speed(items.get(FUEL));
                ItemStack remainder = items.get(FUEL).getCraftingRemainingItem();
                items.get(FUEL).shrink(1);
                if (items.get(FUEL).isEmpty()) {
                    items.set(FUEL, remainder);
                }
            }
            if (burning > 0) {
                progress += ticks * fireSpeed;
            }
            if (progress >= COOK_TICKS) {
                finish(level);
            }
            setChanged();
        }
        if (getBlockState().getValue(OvenBlock.LIT) != burning > 0) {
            level.setBlock(worldPosition, getBlockState().setValue(OvenBlock.LIT, burning > 0), Block.UPDATE_ALL);
        }
    }

    private void finish(ServerLevel level) {
        ItemStack out = items.get(OUTPUT);
        if (out.isEmpty()) {
            items.set(OUTPUT, cooking);
        } else if (ItemStack.isSameItemSameComponents(out, cooking) && out.getCount() + cooking.getCount() <= out.getMaxStackSize()) {
            out.grow(cooking.getCount());
        } else {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), cooking);
        }
        ItemStack done = cooking;
        cooking = ItemStack.EMPTY;
        progress = 0;
        // Keep going with the next portion, but never turn leftovers into mash.
        if (find(level, base(), items.subList(0, INGREDIENTS)).filter(next -> ItemStack.isSameItem(next.value().result(), done)).isPresent()) {
            cook(null);
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new OvenMenu(id, inventory, this, data);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < INGREDIENTS || slot == BASE && isBase(stack) || slot == FUEL && burnTime(stack) > 0;
    }

    /** Hoppers only take what's done. */
    @Override
    public boolean canTakeItem(Container target, int slot, ItemStack stack) {
        return slot == OUTPUT;
    }

    /** What's in the oven falls out with the rest when it's broken. */
    public ItemStack takeCooking() {
        ItemStack taken = cooking;
        cooking = ItemStack.EMPTY;
        return taken;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.put("Cooking", cooking.saveOptional(registries));
        tag.putInt("Progress", progress);
        tag.putInt("Burning", burning);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("FireSpeed", fireSpeed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        cooking = ItemStack.parseOptional(registries, tag.getCompound("Cooking"));
        progress = tag.getInt("Progress");
        burning = tag.getInt("Burning");
        burnTime = tag.getInt("BurnTime");
        fireSpeed = Math.max(tag.getInt("FireSpeed"), 1);
    }
}
