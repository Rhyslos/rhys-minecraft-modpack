package com.rhyslos.villagers.trade;

import com.rhyslos.villagers.people.Job;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Something a player has asked a village to make.
 *
 * @param left what's still to be paid when it's picked up
 */
public record Order(UUID player, Job job, ItemStack item, int left, long ready) {
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Player", player);
        tag.putString("Job", job.name());
        tag.put("Item", item.saveOptional(registries));
        tag.putInt("Left", left);
        tag.putLong("Ready", ready);
        return tag;
    }

    public static Order load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Order(tag.getUUID("Player"), Job.valueOf(tag.getString("Job")), ItemStack.parseOptional(registries, tag.getCompound("Item")), tag.getInt("Left"), tag.getLong("Ready"));
    }
}
