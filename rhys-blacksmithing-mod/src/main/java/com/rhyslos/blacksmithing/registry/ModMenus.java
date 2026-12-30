package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.smelting.SmelterMenu;
import com.rhyslos.blacksmithing.smithing.SmithingMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Blacksmithing.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SmelterMenu>> SMELTER = MENUS.register("smelter", () -> new MenuType<>(SmelterMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<SmithingMenu>> SMITHING = MENUS.register("smithing", () -> new MenuType<>(SmithingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }
}
