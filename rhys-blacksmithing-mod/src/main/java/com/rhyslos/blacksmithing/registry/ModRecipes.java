package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.smelting.SmeltingRecipe;
import com.rhyslos.blacksmithing.smithing.AssemblyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Blacksmithing.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Blacksmithing.MOD_ID);

    /** Nuggets into ingots, and metals into alloys. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<SmeltingRecipe>> SMELTING = TYPES.register("smelting", () -> RecipeType.simple(Blacksmithing.id("smelting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmeltingRecipe>> SMELTING_SERIALIZER = SERIALIZERS.register("smelting", SmeltingRecipe.Serializer::new);
    /** A normal crafting recipe that passes the quality of the parts on. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblyRecipe>> ASSEMBLY_SERIALIZER = SERIALIZERS.register("assembly", AssemblyRecipe.Serializer::new);

    private ModRecipes() {
    }
}
