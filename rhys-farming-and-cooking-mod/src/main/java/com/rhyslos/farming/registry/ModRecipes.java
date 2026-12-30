package com.rhyslos.farming.registry;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.cooking.DishRecipe;
import com.rhyslos.farming.cooking.OvenMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Farming.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Farming.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Farming.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<DishRecipe>> DISH = TYPES.register("dish", () -> RecipeType.simple(Farming.id("dish")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DishRecipe>> DISH_SERIALIZER = SERIALIZERS.register("dish", DishRecipe.Serializer::new);
    public static final DeferredHolder<MenuType<?>, MenuType<OvenMenu>> OVEN_MENU = MENUS.register("cooking_oven", () -> new MenuType<>(OvenMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModRecipes() {
    }
}
