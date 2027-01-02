package com.rhyslos.terrain.registry;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.wild.ModWild;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Terrain.MOD_ID);

    public static final DeferredItem<BlockItem> YEW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_YEW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_YEW_LOG);
    public static final DeferredItem<BlockItem> YEW_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_YEW_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_YEW_WOOD);
    public static final DeferredItem<BlockItem> YEW_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_PLANKS);
    public static final DeferredItem<BlockItem> YEW_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_STAIRS);
    public static final DeferredItem<BlockItem> YEW_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_SLAB);
    public static final DeferredItem<BlockItem> YEW_FENCE = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_FENCE);
    public static final DeferredItem<BlockItem> YEW_FENCE_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_FENCE_GATE);
    public static final DeferredItem<BlockItem> YEW_TRAPDOOR = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_TRAPDOOR);
    public static final DeferredItem<BlockItem> YEW_BUTTON = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_BUTTON);
    public static final DeferredItem<BlockItem> YEW_PRESSURE_PLATE = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> YEW_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_LEAVES);
    public static final DeferredItem<BlockItem> YEW_SAPLING = ITEMS.registerSimpleBlockItem(ModBlocks.YEW_SAPLING);
    public static final DeferredItem<BlockItem> MAPLE_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_LOG);
    public static final DeferredItem<BlockItem> WILLOW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_MAPLE_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_MAPLE_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_WILLOW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_WILLOW_LOG);
    public static final DeferredItem<BlockItem> MAPLE_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_WOOD);
    public static final DeferredItem<BlockItem> WILLOW_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_MAPLE_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_MAPLE_WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_WILLOW_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.STRIPPED_WILLOW_WOOD);
    public static final DeferredItem<BlockItem> MAPLE_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_PLANKS);
    public static final DeferredItem<BlockItem> WILLOW_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_PLANKS);
    public static final DeferredItem<BlockItem> MAPLE_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_STAIRS);
    public static final DeferredItem<BlockItem> WILLOW_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_STAIRS);
    public static final DeferredItem<BlockItem> MAPLE_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_SLAB);
    public static final DeferredItem<BlockItem> WILLOW_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_SLAB);
    public static final DeferredItem<BlockItem> MAPLE_FENCE = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_FENCE);
    public static final DeferredItem<BlockItem> WILLOW_FENCE = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_FENCE);
    public static final DeferredItem<BlockItem> MAPLE_FENCE_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_FENCE_GATE);
    public static final DeferredItem<BlockItem> WILLOW_FENCE_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_FENCE_GATE);
    public static final DeferredItem<BlockItem> MAPLE_TRAPDOOR = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_TRAPDOOR);
    public static final DeferredItem<BlockItem> WILLOW_TRAPDOOR = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_TRAPDOOR);
    public static final DeferredItem<BlockItem> MAPLE_BUTTON = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_BUTTON);
    public static final DeferredItem<BlockItem> WILLOW_BUTTON = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_BUTTON);
    public static final DeferredItem<BlockItem> MAPLE_PRESSURE_PLATE = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> WILLOW_PRESSURE_PLATE = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> MAPLE_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_LEAVES);
    public static final DeferredItem<BlockItem> WILLOW_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_LEAVES);
    public static final DeferredItem<BlockItem> ORANGE_MAPLE_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.ORANGE_MAPLE_LEAVES);
    public static final DeferredItem<BlockItem> GOLDEN_MAPLE_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.GOLDEN_MAPLE_LEAVES);
    public static final DeferredItem<BlockItem> FALLEN_MAPLE_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.FALLEN_MAPLE_LEAVES);
    public static final DeferredItem<BlockItem> MAPLE_SAPLING = ITEMS.registerSimpleBlockItem(ModBlocks.MAPLE_SAPLING);
    public static final DeferredItem<BlockItem> WILLOW_SAPLING = ITEMS.registerSimpleBlockItem(ModBlocks.WILLOW_SAPLING);
    public static final DeferredItem<DoubleHighBlockItem> YEW_DOOR = ITEMS.registerItem("yew_door", properties -> new DoubleHighBlockItem(ModBlocks.YEW_DOOR.get(), properties));
    public static final DeferredItem<DoubleHighBlockItem> MAPLE_DOOR = ITEMS.registerItem("maple_door", properties -> new DoubleHighBlockItem(ModBlocks.MAPLE_DOOR.get(), properties));
    public static final DeferredItem<DoubleHighBlockItem> WILLOW_DOOR = ITEMS.registerItem("willow_door", properties -> new DoubleHighBlockItem(ModBlocks.WILLOW_DOOR.get(), properties));

    public static final DeferredItem<BlockItem> SEA_ANEMONE = ITEMS.registerSimpleBlockItem(ModBlocks.SEA_ANEMONE);
    public static final DeferredItem<BlockItem> GIANT_CLAM = ITEMS.registerSimpleBlockItem(ModBlocks.GIANT_CLAM);
    public static final DeferredItem<BlockItem> GOLDEN_GRASS = ITEMS.registerSimpleBlockItem(ModBlocks.GOLDEN_GRASS);

    private ModItems() {
    }

    public static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            List.<ItemLike>of(YEW_LOG, MAPLE_LOG, YEW_LEAVES, YEW_SAPLING, MAPLE_LEAVES, ORANGE_MAPLE_LEAVES, GOLDEN_MAPLE_LEAVES, FALLEN_MAPLE_LEAVES, MAPLE_SAPLING, WILLOW_LOG, WILLOW_LEAVES, WILLOW_SAPLING, GOLDEN_GRASS, GIANT_CLAM, SEA_ANEMONE).forEach(event::accept);
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            ModSea.FOOD.values().forEach(event::accept);
            event.accept(ModWild.VENISON);
            event.accept(ModWild.COOKED_VENISON);
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            ModSea.EGGS.values().forEach(event::accept);
            ModWild.EGGS.values().forEach(event::accept);
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            List.<ItemLike>of(YEW_LOG, STRIPPED_YEW_LOG, YEW_WOOD, STRIPPED_YEW_WOOD, YEW_PLANKS, YEW_STAIRS, YEW_SLAB, YEW_FENCE, YEW_FENCE_GATE, YEW_DOOR, YEW_TRAPDOOR, YEW_BUTTON, YEW_PRESSURE_PLATE,
                    MAPLE_LOG, STRIPPED_MAPLE_LOG, MAPLE_WOOD, STRIPPED_MAPLE_WOOD, MAPLE_PLANKS, MAPLE_STAIRS, MAPLE_SLAB, MAPLE_FENCE, MAPLE_FENCE_GATE, MAPLE_DOOR, MAPLE_TRAPDOOR, MAPLE_BUTTON, MAPLE_PRESSURE_PLATE,
                    WILLOW_LOG, STRIPPED_WILLOW_LOG, WILLOW_WOOD, STRIPPED_WILLOW_WOOD, WILLOW_PLANKS, WILLOW_STAIRS, WILLOW_SLAB, WILLOW_FENCE, WILLOW_FENCE_GATE, WILLOW_DOOR, WILLOW_TRAPDOOR, WILLOW_BUTTON, WILLOW_PRESSURE_PLATE).forEach(event::accept);
        }
    }
}
