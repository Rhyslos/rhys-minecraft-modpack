package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.crafting.HandworkRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Survival.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> SCRAPE = handwork("scraping", HandworkRecipe.Kind.SCRAPE);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> SALT = handwork("salting", HandworkRecipe.Kind.SALT);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> LINE = handwork("lining", HandworkRecipe.Kind.LINE);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> LENGTHEN = handwork("lengthening", HandworkRecipe.Kind.LENGTHEN);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> COOL = handwork("cooling", HandworkRecipe.Kind.COOL);

    private ModRecipes() {
    }

    private static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HandworkRecipe>> handwork(String name, HandworkRecipe.Kind kind) {
        return SERIALIZERS.register(name, () -> new SimpleCraftingRecipeSerializer<>(category -> new HandworkRecipe(category, kind)));
    }
}
