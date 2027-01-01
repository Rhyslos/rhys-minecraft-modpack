package com.rhyslos.terrain.registry;

import com.rhyslos.terrain.Terrain;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Terrain.MOD_ID);

    public static final DeferredItem<BlockItem> YEW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_LOG);
    public static final DeferredItem<BlockItem> YEW_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_LEAVES);
    public static final DeferredItem<BlockItem> YEW_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_PLANKS);
    public static final DeferredItem<BlockItem> YEW_SAPLING = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_SAPLING);

    private ModItems() {
    }

    public static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(YEW_LOG);
            event.accept(YEW_LEAVES);
            event.accept(YEW_SAPLING);
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(YEW_LOG);
            event.accept(YEW_PLANKS);
        }
    }
}
