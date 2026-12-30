package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.light.ResinTorchItem;
import com.rhyslos.survival.stone.StoneMalletItem;
import com.rhyslos.survival.water.ClayPotItem;
import com.rhyslos.survival.water.WaterskinItem;
import com.rhyslos.survival.wood.FlintAxeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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

    public static final DeferredItem<ClayPotItem> CLAY_POT = ITEMS.register("clay_pot", ClayPotItem::new);
    public static final DeferredItem<WaterskinItem> SMALL_WATERSKIN = ITEMS.register("small_waterskin", () -> new WaterskinItem(2));
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_survival"))
            .icon(() -> FLINT_AXE.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }
}
