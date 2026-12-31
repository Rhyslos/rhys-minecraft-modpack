package com.rhyslos.survival.light;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Fibre from cut grass, and the odd iron nugget from gravel. */
public final class PlantEvents {
    private PlantEvents() {
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player)) {
            return;
        }
        ServerLevel level = event.getLevel();
        if (event.getState().is(ModTags.GIVES_GRASS_FIBRE) && event.getTool().is(ModTags.CUTS_GRASS)) {
            if (level.random.nextDouble() < SurvivalConfig.GRASS_FIBRE_CHANCE.get()) {
                add(event, new ItemStack(ModItems.GRASS_FIBRE.get()));
            }
        } else if (event.getState().is(Blocks.GRAVEL) && level.random.nextDouble() < SurvivalConfig.NUGGET_FROM_GRAVEL_CHANCE.get()) {
            // It takes the place of the gravel, like flint does, so the same gravel can't be dug forever.
            event.getDrops().removeIf(drop -> drop.getItem().is(Items.GRAVEL));
            add(event, new ItemStack(Items.IRON_NUGGET));
        }
    }

    private static void add(BlockDropsEvent event, ItemStack stack) {
        BlockPos pos = event.getPos();
        ItemEntity item = new ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }
}
