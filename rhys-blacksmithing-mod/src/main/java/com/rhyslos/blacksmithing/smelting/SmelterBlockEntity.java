package com.rhyslos.blacksmithing.smelting;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import com.rhyslos.blacksmithing.smelting.SmelterBlock.Kind;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.blacksmithing.smithing.Work;
import com.rhyslos.rhylib.shared.Fuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Melts metal into ingots, and heats them for the anvil. */
public class SmelterBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int INPUTS = 4;
    public static final int FUEL = 4;
    public static final int MOULD = 5;
    public static final int OUTPUT = 6;
    public static final int SIZE = 7;
    /** Coal and charcoal, and rhycorium that lasts longer. */
    public static final TagKey<Item> FORGE_FUEL = TagKey.create(Registries.ITEM, Blacksmithing.id("forge_fuel"));
    /** The only fuel hot enough for mithril, sinanite and netherite. */
    public static final TagKey<Item> HOT_FUEL = TagKey.create(Registries.ITEM, Blacksmithing.id("hot_fuel"));
    private static final int HOTTEST = 3;

    /** What the furnace is up to, or what it's missing. Shown on its screen. */
    public enum Status {
        IDLE, WORKING, NO_FUEL, NEEDS_BELLOWS, TOO_COLD, NEEDS_CRUCIBLE, NEEDS_WATER_BELLOWS, NEEDS_MOULD, FULL, NEEDS_HOT_FUEL, USE_HEARTH
    }

    /** One thing it could do right now. */
    private record Job(int heat, int ticks, ItemStack result, int times, Runnable take) {
    }

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int progress;
    /** How far the progress has to go. */
    private int goal = 1;
    private int burning;
    /** How long the last piece of fuel burns in total. */
    private int burnTime = 1;
    private int fireSpeed = 1;
    private boolean hotFire;
    private Status status = Status.IDLE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress * 100 / goal;
                case 1 -> burning * 100 / burnTime;
                case 2 -> status.ordinal();
                default -> kind().ordinal();
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return SmelterMenu.DATA;
        }
    };

    public SmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SMELTER.get(), pos, state);
    }

    public Kind kind() {
        return getBlockState().getBlock() instanceof SmelterBlock block ? block.kind : Kind.CRUDE_FURNACE;
    }

    public Status status() {
        return status;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SmelterBlockEntity smelter) {
        if (level instanceof ServerLevel server) {
            smelter.work(server, 1);
        }
    }

    public void work(ServerLevel level, int ticks) {
        boolean wasBurning = burning > 0;
        burning = Math.max(burning - ticks, 0);
        if (level.getGameTime() % 20 == 0) {
            // It keeps warm as long as there's a fire.
            if (burning > 0 && Hot.isHot(items.get(OUTPUT))) {
                Hot.heat(items.get(OUTPUT), level, kind().keepsHeat);
            }
            items.forEach(stack -> Hot.coolDown(stack, level));
        }
        Job job = findJob(level);
        status = job == null ? noJobStatus() : check(level, job);
        if (status == Status.WORKING) {
            addFuel(job.heat);
            goal = job.ticks;
            progress += ticks * fireSpeed;
            if (progress >= goal) {
                progress = 0;
                job.take.run();
                ItemStack made = job.result.copyWithCount(job.result.getCount() * job.times);
                if (items.get(OUTPUT).isEmpty()) {
                    items.set(OUTPUT, made);
                } else {
                    items.get(OUTPUT).grow(made.getCount());
                }
            }
            setChanged();
        } else {
            progress = 0;
        }
        if (wasBurning != burning > 0 || getBlockState().getValue(SmelterBlock.LIT) != burning > 0) {
            level.setBlock(worldPosition, getBlockState().setValue(SmelterBlock.LIT, burning > 0), Block.UPDATE_ALL);
        }
        if (kind() == Kind.FOUNDRY && level.getGameTime() % 10 == 0) {
            BlockPos crucible = crucible(level);
            if (crucible != null && level.getBlockState(crucible).getValue(CrucibleBlock.LIT) != (status == Status.WORKING)) {
                level.setBlock(crucible, level.getBlockState(crucible).setValue(CrucibleBlock.LIT, status == Status.WORKING), Block.UPDATE_ALL);
            }
        }
    }

    private void addFuel(int heat) {
        if (burning <= 0 || heat == HOTTEST && !hotFire) {
            burning = burnTime = burnTime(items.get(FUEL));
            fireSpeed = Fuel.speed(items.get(FUEL));
            hotFire = items.get(FUEL).is(HOT_FUEL);
            items.get(FUEL).shrink(1);
            setChanged();
        }
    }

    public boolean isBurning() {
        return burning > 0;
    }

    public int fireSpeed() {
        return fireSpeed;
    }

    /** Keeps the fire going for the hearth on top. Anything but WORKING means it isn't hot enough, and why. */
    public Status burnFor(ServerLevel level, int heat) {
        Status status = checkFire(level, heat);
        if (status == Status.WORKING) {
            addFuel(heat);
        }
        return status;
    }

    /** These fires are hotter than a normal furnace, so fuel lasts three quarters as long. */
    private static int burnTime(ItemStack fuel) {
        return Math.max(fuel.getBurnTime(RecipeType.SMELTING) * 3 / 4, 1);
    }

    private Status noJobStatus() {
        boolean empty = items.subList(0, INPUTS).stream().allMatch(ItemStack::isEmpty);
        if (!empty && kind() != Kind.CRUDE_FURNACE && items.subList(0, INPUTS).stream().allMatch(stack -> stack.isEmpty() || Metal.ofIngot(stack) != null || stack.has(ModComponents.WORK))) {
            return Status.USE_HEARTH;
        }
        return !empty && kind() == Kind.FOUNDRY && items.get(MOULD).isEmpty() ? Status.NEEDS_MOULD : Status.IDLE;
    }

    private Status check(ServerLevel level, Job job) {
        if (kind() == Kind.FOUNDRY && crucible(level) == null) {
            return Status.NEEDS_CRUCIBLE;
        }
        ItemStack out = items.get(OUTPUT);
        if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, job.result) || out.getCount() + job.result.getCount() * job.times > out.getMaxStackSize())) {
            return Status.FULL;
        }
        return checkFire(level, job.heat);
    }

    private Status checkFire(ServerLevel level, int heat) {
        if (kind() == Kind.FOUNDRY) {
            if (!BellowsBlock.isBlownOn(level, worldPosition, true)) {
                return Status.NEEDS_WATER_BELLOWS;
            }
        } else if (kind() == Kind.BRICK_FORGE && heat == 2 && !BellowsBlock.isBlownOn(level, worldPosition, false)) {
            return Status.NEEDS_BELLOWS;
        } else if (heat > kind().ordinal() + 1) {
            return Status.TOO_COLD;
        }
        if (heat == HOTTEST && !(burning > 0 && hotFire) && !items.get(FUEL).is(HOT_FUEL)) {
            return Status.NEEDS_HOT_FUEL;
        }
        return burning > 0 || items.get(FUEL).is(FORGE_FUEL) ? Status.WORKING : Status.NO_FUEL;
    }

    private BlockPos crucible(Level level) {
        for (Direction direction : Direction.values()) {
            if (level.getBlockState(worldPosition.relative(direction)).getBlock() instanceof CrucibleBlock) {
                return worldPosition.relative(direction);
            }
        }
        return null;
    }

    private Job findJob(ServerLevel level) {
        List<ItemStack> inputs = items.subList(0, INPUTS);
        if (inputs.stream().allMatch(ItemStack::isEmpty)) {
            return null;
        }
        boolean foundry = kind() == Kind.FOUNDRY;
        if (foundry && !items.get(MOULD).is(ModItems.INGOT_MOULD)) {
            return null;
        }
        Job failed = meltFailedWork(inputs);
        if (failed != null) {
            return failed;
        }
        SmeltingRecipe.Input input = new SmeltingRecipe.Input(inputs);
        // Iron nuggets can become bits of iron in a crude furnace, or whole ingots in a hotter one. Pick the best it can do.
        int hottest = kind().ordinal() + 1;
        SmeltingRecipe recipe = level.getRecipeManager().getRecipesFor(ModRecipes.SMELTING.get(), input, level).stream().map(RecipeHolder::value)
                .max(Comparator.comparingInt(found -> found.heat() <= hottest ? found.heat() : -found.heat())).orElse(null);
        if (recipe != null) {
            int times = Math.min(recipe.times(input), kind().atOnce);
            return new Job(recipe.heat(), kind().ticks, recipe.result(), times, () -> recipe.take(inputs, times));
        }
        // The better ones have a hearth on top for that.
        return kind() == Kind.CRUDE_FURNACE ? heat(level, inputs) : null;
    }

    /** Two failed pieces of the same metal become an ingot again. Other things can lie beside them. */
    private Job meltFailedWork(List<ItemStack> inputs) {
        Metal metal = inputs.stream().map(FailedWorkItem::metal).filter(Objects::nonNull).findFirst().orElse(null);
        if (metal == null) {
            return null;
        }
        List<ItemStack> pieces = inputs.stream().filter(stack -> FailedWorkItem.metal(stack) == metal).toList();
        int times = Math.min(pieces.stream().mapToInt(ItemStack::getCount).sum() / FailedWorkItem.PER_INGOT, kind().atOnce);
        return times == 0 ? null : new Job(metal.heat, kind().ticks, new ItemStack(metal.ingot()), times, () -> take(pieces, times * FailedWorkItem.PER_INGOT));
    }

    /** A single kind of metal, and how much of it there is. Null if it's a mix. */
    private static Metal only(List<ItemStack> inputs) {
        Metal metal = null;
        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            Metal found = Metal.ofIngot(stack);
            if (found == null || metal != null && metal != found) {
                return null;
            }
            metal = found;
        }
        return metal;
    }

    /** Heats ingots, so they can be hammered. */
    private static Job heat(ServerLevel level, List<ItemStack> inputs) {
        List<ItemStack> filled = inputs.stream().filter(stack -> !stack.isEmpty()).toList();
        Work work = filled.size() == 1 ? filled.getFirst().get(ModComponents.WORK) : null;
        if (work != null) {
            // A piece that went cold on the anvil.
            return new Job(work.metal().heat, heatingTime(filled.getFirst()), Hot.heat(filled.getFirst().copyWithCount(1), level, Kind.CRUDE_FURNACE.keepsHeat), 1, () -> take(inputs, 1));
        }
        Metal metal = only(inputs);
        if (metal == null) {
            return null;
        }
        int count = Math.min(inputs.stream().mapToInt(ItemStack::getCount).sum(), 16);
        return new Job(metal.heat, heatingTime(new ItemStack(metal.ingot())), Hot.heat(new ItemStack(metal.ingot(), count), level, Kind.CRUDE_FURNACE.keepsHeat), 1, () -> take(inputs, count));
    }

    private static int heatingTime(ItemStack stack) {
        return (int) HearthBlockEntity.ticksToHeat(stack, Kind.CRUDE_FURNACE);
    }

    private static void take(List<ItemStack> inputs, int count) {
        for (ItemStack stack : inputs) {
            int taken = Math.min(count, stack.getCount());
            stack.shrink(taken);
            count -= taken;
        }
    }

    // Container

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new SmelterMenu(id, inventory, this, data);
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
        return slot < INPUTS || slot == FUEL && stack.is(FORGE_FUEL) || slot == MOULD && isMould(stack);
    }

    public static boolean isMould(ItemStack stack) {
        return stack.is(ModItems.INGOT_MOULD);
    }

    // Hoppers: ingredients from the top, coal from the sides, and finished metal out at the bottom.

    @Override
    public int[] getSlotsForFace(Direction side) {
        // A hearth on top is in the way, so then the back takes the ingredients.
        Direction in = level != null && level.getBlockState(worldPosition.above()).getBlock() instanceof HearthBlock ? getBlockState().getValue(SmelterBlock.FACING).getOpposite() : Direction.UP;
        return side == Direction.DOWN ? new int[]{OUTPUT} : side == in ? new int[]{0, 1, 2, 3} : new int[]{FUEL};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
        tag.putInt("Burning", burning);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("FireSpeed", fireSpeed);
        tag.putBoolean("HotFire", hotFire);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getInt("Progress");
        burning = tag.getInt("Burning");
        burnTime = Math.max(tag.contains("BurnTime") ? tag.getInt("BurnTime") : 1200, 1);
        fireSpeed = Math.max(tag.getInt("FireSpeed"), 1);
        hotFire = tag.getBoolean("HotFire");
    }
}
