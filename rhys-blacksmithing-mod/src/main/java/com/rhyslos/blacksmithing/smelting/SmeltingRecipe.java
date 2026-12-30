package com.rhyslos.blacksmithing.smelting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;

/** Things melted together, and how hot it has to be. */
public record SmeltingRecipe(List<SizedIngredient> ingredients, int heat, ItemStack result) implements Recipe<SmeltingRecipe.Input> {
    /** What's in the furnace. The order doesn't matter. */
    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return items.get(slot);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static int count(Input input, SizedIngredient ingredient) {
        return input.items.stream().filter(stack -> !stack.isEmpty() && !Hot.isHot(stack) && ingredient.ingredient().test(stack)).mapToInt(ItemStack::getCount).sum();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return times(input) > 0;
    }

    /** How many times over there's enough of everything. 0 if something is missing or doesn't belong. */
    public int times(Input input) {
        for (ItemStack stack : input.items) {
            if (!stack.isEmpty() && (Hot.isHot(stack) || ingredients.stream().noneMatch(ingredient -> ingredient.ingredient().test(stack)))) {
                return 0;
            }
        }
        return ingredients.stream().mapToInt(ingredient -> count(input, ingredient) / ingredient.count()).min().orElse(0);
    }

    /** Uses up the ingredients. */
    public void take(List<ItemStack> items, int times) {
        for (SizedIngredient ingredient : ingredients) {
            int left = ingredient.count() * times;
            for (ItemStack stack : items) {
                if (left > 0 && !stack.isEmpty() && ingredient.ingredient().test(stack)) {
                    int taken = Math.min(left, stack.getCount());
                    stack.shrink(taken);
                    left -= taken;
                }
            }
        }
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public boolean isSpecial() {
        // Keeps it out of the normal recipe book.
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SMELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.SMELTING.get();
    }

    public static class Serializer implements RecipeSerializer<SmeltingRecipe> {
        private static final MapCodec<SmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SizedIngredient.FLAT_CODEC.listOf().fieldOf("ingredients").forGetter(SmeltingRecipe::ingredients),
                Codec.intRange(1, 3).fieldOf("heat").forGetter(SmeltingRecipe::heat),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SmeltingRecipe::result)
        ).apply(instance, SmeltingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, SmeltingRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), SmeltingRecipe::ingredients,
                ByteBufCodecs.VAR_INT, SmeltingRecipe::heat,
                ItemStack.STREAM_CODEC, SmeltingRecipe::result,
                SmeltingRecipe::new);

        @Override
        public MapCodec<SmeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SmeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
