package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.stone.StoneMalletItem;
import com.rhyslos.survival.wood.FlintAxeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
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

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_survival"))
            .icon(() -> FLINT_AXE.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }
}
