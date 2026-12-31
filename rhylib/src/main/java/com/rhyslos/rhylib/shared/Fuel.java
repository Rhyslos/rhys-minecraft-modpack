package com.rhyslos.rhylib.shared;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fuel that makes everything it burns under go faster, in furnaces and in the other mods' ovens and forges. */
public final class Fuel {
    /** Three times as fast. */
    public static final TagKey<Item> FAST = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("rhylib", "fast_fuel"));

    private Fuel() {
    }

    public static int speed(ItemStack fuel) {
        return fuel.is(FAST) ? 3 : 1;
    }
}
