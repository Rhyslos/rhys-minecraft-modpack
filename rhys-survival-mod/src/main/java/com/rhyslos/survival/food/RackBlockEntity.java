package com.rhyslos.survival.food;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.food.Freshness.Stage;
import com.rhyslos.survival.light.Fire;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** What hangs on a rack, and how far along it is. It follows the time of day, so it keeps going while you sleep or are away. */
public class RackBlockEntity extends BlockEntity {
    public static final int SIZE = 4;
    /** Fuel lasts longer than in a furnace, because it only has to smoulder. A log is enough for two pieces of a full rack. */
    private static final int FUEL_LASTS = 8;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final float[] progress = new float[SIZE];
    private int fuel;
    private long lastTime = -1;
    private boolean smoking;

    public RackBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RACK.get(), pos, state);
    }

    private boolean forHides() {
        return getBlockState().getBlock() instanceof RackBlock rack && rack.forHides;
    }

    private int size() {
        return forHides() ? 1 : SIZE;
    }

    public List<ItemStack> items() {
        return items.stream().filter(stack -> !stack.isEmpty()).toList();
    }

    public ItemStack item(int slot) {
        return items.get(slot);
    }

    public boolean isEmpty() {
        return items().isEmpty();
    }

    public boolean isFull() {
        return items().size() >= size();
    }

    private static boolean isRawHide(ItemStack stack) {
        return stack.getItemHolder().getData(ModDataMaps.DRIES_INTO) != null;
    }

    public boolean accepts(ItemStack stack) {
        return forHides() ? isRawHide(stack) && whyNot(stack) == null
                : stack.is(ModTags.CAN_BE_DRIED) && !Freshness.isRotten(stack) && !Freshness.stageOf(stack).isPreserved();
    }

    /** What's missing before a hide can be hung up, or null. */
    public String whyNot(ItemStack stack) {
        if (!forHides() || !isRawHide(stack)) {
            return null;
        }
        if (Freshness.isRotten(stack)) {
            return "hide_rotten";
        }
        if (!stack.has(ModComponents.SCRAPED)) {
            return "hide_needs_scraping";
        }
        return stack.is(Items.RABBIT_HIDE) || Freshness.stageOf(stack) == Stage.SALTED ? null : "hide_needs_salt";
    }

    public void hang(ItemStack stack) {
        for (int i = 0; i < size(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, stack);
                progress[i] = 0;
                changed();
                return;
            }
        }
    }

    private boolean isDone(int slot) {
        ItemStack stack = items.get(slot);
        return !stack.isEmpty() && (forHides() ? !isRawHide(stack) : Freshness.stageOf(stack).isPreserved());
    }

    /** Everything that's done, or the last thing if nothing is. */
    public List<ItemStack> take() {
        List<ItemStack> taken = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            if (isDone(i)) {
                taken.add(items.get(i));
                items.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = SIZE - 1; i >= 0 && taken.isEmpty(); i--) {
            if (!items.get(i).isEmpty()) {
                taken.add(items.get(i));
                items.set(i, ItemStack.EMPTY);
            }
        }
        changed();
        return taken;
    }

    // Fire and fuel

    public boolean hasFire() {
        if (level == null || forHides()) {
            return false;
        }
        BlockState below = level.getBlockState(worldPosition.below());
        return below.is(BlockTags.CAMPFIRES) && Fire.warmsPlayers(below);
    }

    public static int burnTime(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING);
    }

    public boolean hasFuel() {
        return fuel > 0;
    }

    public void addFuel(ItemStack stack) {
        fuel += burnTime(stack) * FUEL_LASTS;
        changed();
    }

    public boolean isSmoking() {
        return smoking;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RackBlockEntity rack) {
        if (level.getGameTime() % 20 == 0 && level instanceof ServerLevel server) {
            rack.dry(server, Spoiling.now(server));
        }
    }

    public void dry(ServerLevel level, long now) {
        int passed = lastTime < 0 ? 0 : (int) Math.clamp(now - lastTime, 0, 10_000_000);
        lastTime = now;
        boolean waiting = false;
        for (int i = 0; i < size(); i++) {
            waiting |= !items.get(i).isEmpty() && !isDone(i);
        }
        int smoked = waiting && hasFire() ? Math.min(passed, fuel) : 0;
        boolean before = smoking;
        smoking = waiting && hasFire() && fuel > 0;
        fuel -= smoked;
        boolean done = false;
        float gained = smoked / (SurvivalConfig.SMOKE_MINUTES.get().floatValue() * 1200) + (passed - smoked) / (SurvivalConfig.DRY_MINUTES.get().floatValue() * 1200);
        for (int i = 0; i < size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty() || isDone(i)) {
                continue;
            }
            progress[i] += gained;
            if (progress[i] >= 1) {
                Item leather = stack.getItemHolder().getData(ModDataMaps.DRIES_INTO);
                items.set(i, leather != null ? new ItemStack(leather) : Spoiling.preserve(stack, smoked > 0 ? Stage.SMOKED : Stage.DRIED, level));
                done = true;
            }
        }
        if (done || before != smoking) {
            changed();
        } else if (passed > 0) {
            setChanged();
        }
    }

    // Saving, and telling players' games what to show

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        for (int i = 0; i < SIZE; i++) {
            tag.putFloat("Progress" + i, progress[i]);
        }
        tag.putInt("Fuel", fuel);
        tag.putLong("LastTime", lastTime);
        tag.putBoolean("Smoking", smoking);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int i = 0; i < SIZE; i++) {
            progress[i] = tag.getFloat("Progress" + i);
        }
        fuel = tag.getInt("Fuel");
        lastTime = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
        smoking = tag.getBoolean("Smoking");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
