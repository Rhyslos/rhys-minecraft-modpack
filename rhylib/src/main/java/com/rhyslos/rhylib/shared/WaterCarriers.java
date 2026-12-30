package com.rhyslos.rhylib.shared;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lets one mod use water carried in another mod's items, like a waterskin. */
public final class WaterCarriers {
    public interface Carrier {
        /** Whether there's fresh water in it. */
        boolean hasWater(ItemStack stack);

        /** Pours out one drink. */
        void pour(ItemStack stack);
    }

    private static final List<Carrier> CARRIERS = new CopyOnWriteArrayList<>();

    private WaterCarriers() {
    }

    public static void add(Carrier carrier) {
        CARRIERS.add(carrier);
    }

    public static boolean hasWater(ItemStack stack) {
        return CARRIERS.stream().anyMatch(carrier -> carrier.hasWater(stack));
    }

    public static void pour(ItemStack stack) {
        CARRIERS.stream().filter(carrier -> carrier.hasWater(stack)).findFirst().ifPresent(carrier -> carrier.pour(stack));
    }
}
