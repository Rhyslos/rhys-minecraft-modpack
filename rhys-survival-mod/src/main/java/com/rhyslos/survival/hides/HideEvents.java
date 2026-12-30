package com.rhyslos.survival.hides;

import com.rhyslos.survival.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Animals drop raw hides that have to be worked, instead of ready-made leather. */
public final class HideEvents {
    private HideEvents() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        for (ItemEntity drop : event.getDrops()) {
            if (drop.getItem().is(Items.LEATHER)) {
                drop.setItem(new ItemStack(ModItems.RAW_COW_HIDE.get(), drop.getItem().getCount()));
            }
        }
        Item hide = hideOf(animal.getType());
        if (hide != null && !animal.isBaby()) {
            event.getDrops().add(new ItemEntity(animal.level(), animal.getX(), animal.getY() + 0.3, animal.getZ(), new ItemStack(hide)));
        }
    }

    private static Item hideOf(EntityType<?> animal) {
        if (animal == EntityType.PIG) {
            return ModItems.RAW_PIG_HIDE.get();
        }
        if (animal == EntityType.SHEEP) {
            return ModItems.RAW_SHEEP_HIDE.get();
        }
        if (animal == EntityType.GOAT) {
            return ModItems.RAW_GOAT_HIDE.get();
        }
        if (animal == EntityType.WOLF || animal == EntityType.FOX) {
            return ModItems.RAW_FUR.get();
        }
        return animal == EntityType.POLAR_BEAR ? ModItems.RAW_HEAVY_FUR.get() : null;
    }
}
