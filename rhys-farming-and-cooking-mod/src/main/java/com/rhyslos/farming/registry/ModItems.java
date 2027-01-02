package com.rhyslos.farming.registry;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.brewing.Brew;
import com.rhyslos.farming.brewing.DrinkItem;
import com.rhyslos.farming.crops.Crop;
import com.rhyslos.farming.crops.WateringCanItem;
import com.rhyslos.farming.forage.Berry;
import com.rhyslos.farming.forage.Fruit;
import com.rhyslos.farming.forage.Mushroom;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Farming.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Farming.MOD_ID);

    public static final TagKey<Item> PANS = tag("pans");
    /** Includes the pots from the Survival mod. */
    public static final TagKey<Item> POTS = tag("pots");
    public static final TagKey<Item> BERRIES = tag("berries");
    public static final TagKey<Item> PEARS = tag("pears");
    public static final TagKey<Item> BARLEY_TAG = tag("barley");
    public static final TagKey<Item> HOPS_TAG = tag("hops");

    private static final Map<Crop, DeferredItem<Item>> PRODUCE = new EnumMap<>(Crop.class);
    private static final Map<Crop, DeferredItem<Item>> SEEDS = new EnumMap<>(Crop.class);
    private static final Map<Berry, DeferredItem<Item>> BERRY = new EnumMap<>(Berry.class);
    private static final Map<Fruit, DeferredItem<Item>> FRUIT = new EnumMap<>(Fruit.class);
    private static final Map<Brew, DeferredItem<DrinkItem>> DRINKS = new EnumMap<>(Brew.class);
    private static final Map<String, DeferredItem<Item>> DISHES = new LinkedHashMap<>();

    static {
        for (Crop crop : Crop.values()) {
            PRODUCE.put(crop, ITEMS.registerSimpleItem(crop.id(), crop.nutrition > 0 ? food(crop.nutrition, 0.4F) : new Item.Properties()));
            SEEDS.put(crop, ITEMS.register(crop.id() + "_seeds", () -> new ItemNameBlockItem(ModBlocks.crop(crop), new Item.Properties())));
        }
        for (Berry berry : Berry.values()) {
            BERRY.put(berry, ITEMS.register(berry.id(), () -> new ItemNameBlockItem(ModBlocks.bush(berry), food(2, 0.2F))));
        }
        for (Mushroom mushroom : Mushroom.values()) {
            ITEMS.register(mushroom.id(), () -> new ItemNameBlockItem(ModBlocks.mushroom(mushroom), food(1, 0.3F)));
        }
        for (Fruit fruit : Fruit.values()) {
            FRUIT.put(fruit, ITEMS.registerSimpleItem(fruit.id(), food(4, 0.3F)));
            ITEMS.register(fruit.id() + "_sapling", () -> new BlockItem(ModBlocks.sapling(fruit), new Item.Properties()));
            ITEMS.register(fruit.id() + "_leaves", () -> new BlockItem(ModBlocks.leaves(fruit), new Item.Properties()));
        }
    }

    public static final DeferredItem<WateringCanItem> COPPER_WATERING_CAN = ITEMS.register("copper_watering_can", WateringCanItem::new);
    public static final DeferredItem<Item> PAN = ITEMS.registerSimpleItem("pan", new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> COOKING_OVEN = ITEMS.registerSimpleBlockItem(ModBlocks.COOKING_OVEN);
    public static final DeferredItem<BlockItem> PANTRY = ITEMS.registerSimpleBlockItem(ModBlocks.PANTRY);
    public static final DeferredItem<BlockItem> BREWING_BARREL = ITEMS.registerSimpleBlockItem(ModBlocks.BREWING_BARREL);
    public static final DeferredItem<Item> FLOUR = ITEMS.registerSimpleItem("flour");
    public static final DeferredItem<Item> YEAST = ITEMS.registerSimpleItem("yeast");
    public static final DeferredItem<Item> CHEESE = ITEMS.registerSimpleItem("cheese", food(4, 0.6F));

    static {
        // Bread is 5 and steak is 8.
        dish("plain_mash", 3, 0.3F);
        dish("flatbread", 5, 0.5F);
        dish("fresh_bread", 7, 0.7F);
        dish("cheese_sandwich", 9, 0.8F);
        dish("garden_salad", 7, 0.6F);
        dish("porridge", 7, 0.7F);
        dish("baked_potato", 9, 0.8F);
        dish("beef_and_potatoes", 12, 0.9F);
        dish("rice_bowl", 11, 0.8F);
        dish("vegetable_soup", 9, 0.7F);
        dish("tomato_soup", 9, 0.7F);
        dish("mushroom_soup", 9, 0.7F);
        dish("fish_stew", 12, 0.8F);
        // These three need what lives in the sea in the Terrain mod.
        dish("crab_soup", 13, 0.9F);
        dish("lobster_dinner", 17, 1);
        dish("tuna_steak", 15, 0.9F);
        dish("hearty_stew", 15, 1);
        dish("meat_pie", 13, 0.9F);
        dish("fruit_pie", 10, 0.6F);
        dish("berry_pie", 10, 0.6F);
        dish("roast_dinner", 17, 1);
        dish("dried_meat", 5, 0.7F);
        dish("smoked_fish", 6, 0.7F);
        for (Brew brew : Brew.values()) {
            DRINKS.put(brew, ITEMS.register(brew.id(), () -> new DrinkItem(brew)));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_farming"))
            .icon(() -> PRODUCE.get(Crop.TOMATO).get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Farming.id(name));
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    private static void dish(String name, int nutrition, float saturation) {
        DISHES.put(name, ITEMS.registerSimpleItem(name, food(nutrition, saturation).stacksTo(16)));
    }

    public static Item produce(Crop crop) {
        return PRODUCE.get(crop).get();
    }

    public static Item seeds(Crop crop) {
        return SEEDS.get(crop).get();
    }

    public static Item berry(Berry berry) {
        return BERRY.get(berry).get();
    }

    public static Item fruit(Fruit fruit) {
        return FRUIT.get(fruit).get();
    }

    public static Item drink(Brew brew) {
        return DRINKS.get(brew).get();
    }

    public static Item dish(String name) {
        return DISHES.get(name).get();
    }
}
