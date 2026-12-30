package com.rhyslos.blacksmithing.smithing;

import com.mojang.serialization.MapCodec;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** Puts parts together. The result is as good as the parts were on average. */
public class AssemblyRecipe extends ShapedRecipe {
    public AssemblyRecipe(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null), recipe.showNotification());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        // Not with bare hands.
        return input.items().stream().noneMatch(Hot::isHot) && super.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack gear = super.assemble(input, registries);
        double average = input.items().stream().filter(stack -> stack.has(ModComponents.QUALITY)).mapToInt(stack -> Quality.of(stack).ordinal()).average().orElse(Quality.PLAIN.ordinal());
        Quality.values()[(int) Math.round(average)].applyTo(gear);
        return gear;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ASSEMBLY_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<AssemblyRecipe> {
        private static final MapCodec<AssemblyRecipe> CODEC = ShapedRecipe.Serializer.CODEC.xmap(AssemblyRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> STREAM_CODEC = ShapedRecipe.Serializer.STREAM_CODEC.map(AssemblyRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<AssemblyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
