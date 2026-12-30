package com.rhyslos.farming.brewing;

import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Goes by the time of day, so it keeps brewing while you sleep or are away. */
public class BrewingBarrelBlockEntity extends BlockEntity {
    public static final int DRINKS = 4;

    private final List<ItemStack> ingredients = new ArrayList<>();
    private boolean water;
    private long started = -1;
    private Brew brew;
    private int left;

    public BrewingBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.BREWING_BARREL_ENTITY.get(), pos, state);
    }

    public boolean isBrewing() {
        return brew != null && left == 0;
    }

    private float done() {
        return brew == null || level == null ? 0 : Math.min((level.getDayTime() - started) / (FarmingConfig.BREW_DAYS.get() * 24000F), 1);
    }

    public boolean isReady() {
        return done() >= 1 || left > 0;
    }

    public boolean canAdd(ItemStack stack) {
        List<ItemStack> with = new ArrayList<>(ingredients);
        with.add(stack);
        return brew == null && Brew.canAdd(with);
    }

    public void add(ItemStack stack) {
        ingredients.add(stack);
        maybeStart();
    }

    public boolean addWater() {
        if (water) {
            return false;
        }
        water = true;
        maybeStart();
        return true;
    }

    private void maybeStart() {
        brew = water ? Brew.of(ingredients) : null;
        if (brew != null && level != null) {
            ingredients.clear();
            started = level.getDayTime();
        }
        changed();
    }

    /** One drink, or nothing if it isn't ready. */
    public ItemStack tap() {
        if (!isReady()) {
            return ItemStack.EMPTY;
        }
        if (left == 0) {
            left = DRINKS;
        }
        ItemStack drink = new ItemStack(ModItems.drink(brew));
        left--;
        if (left == 0) {
            if (brew == Brew.BEER && level != null) {
                // What's left at the bottom is yeast, for baking.
                Block.popResource(level, worldPosition, new ItemStack(ModItems.YEAST.get(), 3));
            }
            brew = null;
            water = false;
            started = -1;
        }
        changed();
        return drink;
    }

    /** Pours everything out and gives back ingredients that haven't started brewing. */
    public List<ItemStack> empty() {
        List<ItemStack> back = new ArrayList<>(ingredients);
        if (brew == null) {
            ingredients.clear();
            water = false;
            changed();
        }
        return back;
    }

    public Component describe() {
        if (brew != null) {
            Component name = new ItemStack(ModItems.drink(brew)).getHoverName();
            return isReady() ? Component.translatable("message.rhys_farming.barrel_ready", name, left == 0 ? DRINKS : left)
                    : Component.translatable("message.rhys_farming.barrel_brewing", name, (int) (done() * 100));
        }
        if (ingredients.isEmpty()) {
            return Component.translatable(water ? "message.rhys_farming.barrel_needs_ingredients" : "message.rhys_farming.barrel_empty");
        }
        return Component.translatable(water ? "message.rhys_farming.barrel_needs_more" : "message.rhys_farming.barrel_needs_water", ingredients.size(), ingredients.getFirst().getHoverName());
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        ingredients.forEach(stack -> list.add(stack.save(registries)));
        tag.put("Ingredients", list);
        tag.putBoolean("Water", water);
        tag.putLong("Started", started);
        tag.putInt("Brew", brew == null ? -1 : brew.ordinal());
        tag.putInt("Left", left);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ingredients.clear();
        for (Tag stack : tag.getList("Ingredients", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, stack).ifPresent(ingredients::add);
        }
        water = tag.getBoolean("Water");
        started = tag.getLong("Started");
        int index = tag.contains("Brew") ? tag.getInt("Brew") : -1;
        brew = index >= 0 && index < Brew.values().length ? Brew.values()[index] : null;
        left = tag.getInt("Left");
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
