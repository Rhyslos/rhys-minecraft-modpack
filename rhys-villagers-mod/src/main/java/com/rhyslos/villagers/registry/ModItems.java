package com.rhyslos.villagers.registry;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.quests.QuestBookItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Villagers.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Villagers.MOD_ID);

    /** Can't be crafted. Bankers give them for gold, and everyone else for work and goods. */
    public static final DeferredItem<Item> GOLD_COIN = ITEMS.registerSimpleItem("gold_coin", new Item.Properties().stacksTo(99));
    public static final DeferredItem<QuestBookItem> QUEST_BOOK = ITEMS.register("quest_book", QuestBookItem::new);

    public static final DeferredItem<BlockItem> DIRT_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.DIRT_SLAB);
    public static final DeferredItem<BlockItem> DIRT_PATH_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.DIRT_PATH_SLAB);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_villagers"))
            .icon(() -> GOLD_COIN.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }
}
