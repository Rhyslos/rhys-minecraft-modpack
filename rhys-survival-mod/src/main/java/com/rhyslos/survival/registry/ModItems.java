package com.rhyslos.survival.registry;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.BagItem;
import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.clothing.LinedBootsItem;
import com.rhyslos.survival.grapple.GrapplingHookItem;
import com.rhyslos.survival.light.ResinTorchItem;
import com.rhyslos.survival.stone.StoneMalletItem;
import com.rhyslos.survival.water.ClayPotItem;
import com.rhyslos.survival.water.WaterskinItem;
import com.rhyslos.survival.wood.FlintAxeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Survival.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Survival.MOD_ID);

    public static final DeferredItem<FlintAxeItem> FLINT_AXE = ITEMS.register("flint_axe", FlintAxeItem::new);
    public static final DeferredItem<StoneMalletItem> STONE_MALLET = ITEMS.register("stone_mallet", StoneMalletItem::new);
    public static final DeferredItem<BlockItem> LOOSE_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.LOOSE_STONE);
    /** What a failed attempt leaves behind. Good for firewood, or a crude plank. */
    public static final DeferredItem<Item> FAILED_WOODWORK = ITEMS.registerSimpleItem("failed_woodwork");
    public static final DeferredItem<BlockItem> CRUDE_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.CRUDE_PLANKS);
    public static final DeferredItem<BlockItem> WOODCUTTING_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.WOODCUTTING_LOG);

    public static final DeferredItem<Item> GRASS_FIBRE = ITEMS.registerSimpleItem("grass_fibre");
    public static final DeferredItem<Item> TWINE = ITEMS.registerSimpleItem("twine");
    public static final DeferredItem<Item> ROPE = ITEMS.registerSimpleItem("rope");
    public static final DeferredItem<Item> CLOTH = ITEMS.registerSimpleItem("cloth");
    public static final DeferredItem<Item> RESIN = ITEMS.registerSimpleItem("resin");
    public static final DeferredItem<ResinTorchItem> UNLIT_RESIN_TORCH = ITEMS.register("unlit_resin_torch", () -> new ResinTorchItem(false));
    public static final DeferredItem<ResinTorchItem> RESIN_TORCH = ITEMS.register("resin_torch", () -> new ResinTorchItem(true));
    public static final DeferredItem<FlintAndSteelItem> SMALL_FLINT_AND_STEEL = ITEMS.register("small_flint_and_steel",
            () -> new FlintAndSteelItem(new Item.Properties().durability(10)));
    public static final DeferredItem<BedItem> BEDROLL = ITEMS.register("bedroll", () -> new BedItem(ModBlocks.BEDROLL.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ClayPotItem> CLAY_POT = ITEMS.register("clay_pot", () -> new ClayPotItem(ModBlocks.CLAY_POT.get()));
    public static final DeferredItem<ClayPotItem> COPPER_POT = ITEMS.register("copper_pot", () -> new ClayPotItem(ModBlocks.COPPER_POT.get()));
    public static final DeferredItem<WaterskinItem> SMALL_WATERSKIN = ITEMS.register("small_waterskin", () -> new WaterskinItem(2));
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt");

    public static final DeferredItem<WaterskinItem> LARGE_WATERSKIN = ITEMS.register("large_waterskin", () -> new WaterskinItem(6));

    public static final DeferredItem<Item> RAW_COW_HIDE = ITEMS.registerSimpleItem("raw_cow_hide");
    public static final DeferredItem<Item> RAW_PIG_HIDE = ITEMS.registerSimpleItem("raw_pig_hide");
    public static final DeferredItem<Item> RAW_SHEEP_HIDE = ITEMS.registerSimpleItem("raw_sheep_hide");
    public static final DeferredItem<Item> RAW_GOAT_HIDE = ITEMS.registerSimpleItem("raw_goat_hide");
    public static final DeferredItem<Item> RAW_FUR = ITEMS.registerSimpleItem("raw_fur");
    public static final DeferredItem<Item> RAW_HEAVY_FUR = ITEMS.registerSimpleItem("raw_heavy_fur");
    public static final DeferredItem<Item> CURED_RABBIT_PELT = ITEMS.registerSimpleItem("cured_rabbit_pelt");
    public static final DeferredItem<Item> THICK_LEATHER = ITEMS.registerSimpleItem("thick_leather");
    public static final DeferredItem<Item> THIN_LEATHER = ITEMS.registerSimpleItem("thin_leather");
    public static final DeferredItem<Item> SHEEPSKIN = ITEMS.registerSimpleItem("sheepskin");
    public static final DeferredItem<Item> GOAT_LEATHER = ITEMS.registerSimpleItem("goat_leather");
    public static final DeferredItem<Item> FUR = ITEMS.registerSimpleItem("fur");
    public static final DeferredItem<Item> HEAVY_FUR = ITEMS.registerSimpleItem("heavy_fur");

    public static final DeferredItem<BlockItem> FOOD_DRYING_RACK = ITEMS.registerSimpleBlockItem(ModBlocks.FOOD_DRYING_RACK);
    public static final DeferredItem<BlockItem> PELT_DRYING_RACK = ITEMS.registerSimpleBlockItem(ModBlocks.PELT_DRYING_RACK);
    public static final DeferredItem<BlockItem> CRUDE_CRATE = ITEMS.registerSimpleBlockItem(ModBlocks.CRUDE_CRATE);
    public static final DeferredItem<BlockItem> SALTED_BARREL = ITEMS.registerSimpleBlockItem(ModBlocks.SALTED_BARREL);
    public static final DeferredItem<BlockItem> ROCK_SALT = ITEMS.registerSimpleBlockItem(ModBlocks.ROCK_SALT);

    public static final DeferredItem<ArmorItem> RABBIT_FUR_HOOD = ITEMS.register("rabbit_fur_hood",
            () -> new ArmorItem(ModArmor.RABBIT_FUR, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(4))));
    public static final DeferredItem<ArmorItem> RABBIT_FUR_WRAPS = ITEMS.register("rabbit_fur_wraps",
            () -> new ArmorItem(ModArmor.RABBIT_FUR, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(4))));
    public static final DeferredItem<ArmorItem> FUR_HOOD = ITEMS.register("fur_hood",
            () -> new ArmorItem(ModArmor.FUR, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(8))));
    public static final DeferredItem<ArmorItem> FUR_CLOAK = ITEMS.register("fur_cloak",
            () -> new ArmorItem(ModArmor.FUR, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(8))));
    public static final DeferredItem<ArmorItem> BEAR_FUR_HOOD = ITEMS.register("bear_fur_hood",
            () -> new ArmorItem(ModArmor.BEAR_FUR, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(14))));
    public static final DeferredItem<ArmorItem> BEAR_FUR_COAT = ITEMS.register("bear_fur_coat",
            () -> new ArmorItem(ModArmor.BEAR_FUR, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(14))));
    public static final DeferredItem<ArmorItem> GOAT_BOOTS = ITEMS.register("goat_boots",
            () -> new ArmorItem(ModArmor.GOAT_LEATHER, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(10))));
    public static final DeferredItem<LinedBootsItem> FUR_LINED_BOOTS = ITEMS.register("fur_lined_boots",
            () -> new LinedBootsItem(ModArmor.FUR, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(7))));

    public static final DeferredItem<BlockItem> WOODWORKING_BENCH = ITEMS.registerSimpleBlockItem(ModBlocks.WOODWORKING_BENCH);
    public static final DeferredItem<BlockItem> SAWMILL = ITEMS.registerSimpleBlockItem(ModBlocks.SAWMILL);
    public static final DeferredItem<BlockItem> WATER_WHEEL = ITEMS.registerSimpleBlockItem(ModBlocks.WATER_WHEEL);
    /** Made with the Blacksmithing mod. Without it, plain iron does the job. */
    public static final DeferredItem<Item> COPPER_SAW_BLADE = ITEMS.registerSimpleItem("copper_saw_blade");
    public static final DeferredItem<Item> IRON_SAW_BLADE = ITEMS.registerSimpleItem("iron_saw_blade");
    public static final DeferredItem<Item> GEAR = ITEMS.registerSimpleItem("gear");
    public static final DeferredItem<GrapplingHookItem> GRAPPLING_HOOK = ITEMS.register("grappling_hook", GrapplingHookItem::new);

    public static final DeferredItem<BagItem> SMALL_POUCH = ITEMS.register("small_pouch", () -> new BagItem(Bags.Kind.POUCH));
    public static final DeferredItem<BagItem> BACKPACK = ITEMS.register("backpack", () -> new BagItem(Bags.Kind.BACKPACK));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_survival"))
            .icon(() -> FLINT_AXE.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().stream().map(DeferredHolder::get)
                    .filter(item -> RhyMods.isInstalled(RhyMods.BLACKSMITHING) || item != COPPER_SAW_BLADE.get() && item != IRON_SAW_BLADE.get() && item != GEAR.get())
                    .forEach(output::accept))
            .build());

    private ModItems() {
    }
}
