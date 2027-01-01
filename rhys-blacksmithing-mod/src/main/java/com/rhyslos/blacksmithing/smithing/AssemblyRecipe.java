package com.rhyslos.blacksmithing.smithing;

import com.mojang.serialization.MapCodec;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.List;

/** Puts parts together. The result is as good as the parts were on average. */
public class AssemblyRecipe extends ShapedRecipe {
    public AssemblyRecipe(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null), recipe.showNotification());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        // Not with bare hands. And the best armour needs a stand to put it on.
        return !ArmourStands.isNeededFor(getResultItem(null)) && input.items().stream().noneMatch(Hot::isHot) && super.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack gear = super.assemble(input, registries);
        if (gear.getItem() instanceof ArmorItem && ArmourPieces.maker() != null) {
            List<ItemStack> pieces = input.items().stream().filter(stack -> ArmourPieces.maker().slot(stack) != null).toList();
            ItemStack shaped = ArmourPieces.maker().join(pieces);
            gear = shaped.isEmpty() ? gear : shaped;
        }
        return join(gear, input.items());
    }

    /** Gives the gear its quality from the parts. */
    static ItemStack join(ItemStack gear, List<ItemStack> parts) {
        double average = parts.stream().filter(stack -> stack.has(ModComponents.QUALITY)).mapToInt(stack -> Quality.of(stack).ordinal()).average().orElse(Quality.PLAIN.ordinal());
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
