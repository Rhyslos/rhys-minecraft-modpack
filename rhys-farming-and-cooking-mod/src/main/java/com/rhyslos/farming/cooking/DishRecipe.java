package com.rhyslos.farming.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.farming.registry.ModRecipes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

import java.util.List;
import java.util.Locale;

/** A base, and what goes in it. The order doesn't matter. */
public record DishRecipe(Base base, List<Ingredient> ingredients, ItemStack result) implements Recipe<DishRecipe.Input> {
    public enum Base implements StringRepresentable {
        /** Nothing extra, just the oven itself. */
        OVEN, PAN, POT;

        public static final Codec<Base> CODEC = StringRepresentable.fromEnum(Base::values);
        public static final StreamCodec<ByteBuf, Base> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Base::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Base::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Input(Base base, List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return items.get(slot);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        List<ItemStack> items = input.items.stream().filter(stack -> !stack.isEmpty()).toList();
        return input.base == base && items.size() == ingredients.size() && RecipeMatcher.findMatches(items, ingredients) != null;
    }

    /** Lower for dishes that ask for exact things. Tomato soup beats vegetable soup when there are tomatoes in the pot. */
    public int vagueness() {
        return ingredients.stream().mapToInt(ingredient -> ingredient.getItems().length).sum();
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
        // You find these out by cooking, so they stay out of the normal recipe book.
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.DISH_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.DISH.get();
    }

    public static class Serializer implements RecipeSerializer<DishRecipe> {
        private static final MapCodec<DishRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Base.CODEC.fieldOf("base").forGetter(DishRecipe::base),
                Ingredient.CODEC_NONEMPTY.listOf(1, 4).fieldOf("ingredients").forGetter(DishRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DishRecipe::result)
        ).apply(instance, DishRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, DishRecipe> STREAM_CODEC = StreamCodec.composite(
                Base.STREAM_CODEC, DishRecipe::base,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), DishRecipe::ingredients,
                ItemStack.STREAM_CODEC, DishRecipe::result,
                DishRecipe::new);

        @Override
        public MapCodec<DishRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DishRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
