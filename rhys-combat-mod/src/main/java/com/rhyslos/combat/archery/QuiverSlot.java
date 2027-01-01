package com.rhyslos.combat.archery;

import com.mojang.datafixers.util.Pair;
import com.rhyslos.combat.Combat;
import com.rhyslos.combat.registry.ModAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** In the normal inventory, above the shield. */
public class QuiverSlot extends Slot {
    public static final int LEFT = 77;
    public static final int TOP = 44;

    private final Player owner;

    public QuiverSlot(Player owner) {
        super(new SimpleContainer(1), 0, LEFT, TOP);
        this.owner = owner;
    }

    @Override
    public ItemStack getItem() {
        return owner.getData(ModAttachments.QUIVER).getStackInSlot(0);
    }

    @Override
    public void set(ItemStack stack) {
        owner.getData(ModAttachments.QUIVER).setStackInSlot(0, stack);
        setChanged();
    }

    @Override
    public ItemStack remove(int amount) {
        ItemStack taken = getItem();
        set(ItemStack.EMPTY);
        return taken;
    }

    @Override
    public void setChanged() {
        Quiver.changed(owner);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.getItem() instanceof QuiverItem;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** The creative inventory has no room for it. */
    @Override
    public boolean isActive() {
        return !owner.hasInfiniteMaterials();
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return Pair.of(InventoryMenu.BLOCK_ATLAS, Combat.id("item/empty_slot_quiver"));
    }
}
