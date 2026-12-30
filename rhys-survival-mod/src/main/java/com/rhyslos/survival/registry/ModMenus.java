package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.BagsMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Survival.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<BagsMenu>> BAGS = MENUS.register("bags", () -> new MenuType<>(BagsMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }
}
