package com.rhyslos.combat.registry;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.ArmourRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Combat.MOD_ID);
    public static final Map<ArmourRecipe.Kind, DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ArmourRecipe>>> ARMOUR = new EnumMap<>(ArmourRecipe.Kind.class);

    static {
        for (ArmourRecipe.Kind kind : ArmourRecipe.Kind.values()) {
            ARMOUR.put(kind, SERIALIZERS.register(kind.id(), () -> new SimpleCraftingRecipeSerializer<>(category -> new ArmourRecipe(category, kind))));
        }
    }

    private ModRecipes() {
    }
}
