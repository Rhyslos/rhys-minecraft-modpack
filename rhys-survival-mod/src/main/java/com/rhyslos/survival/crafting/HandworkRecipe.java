package com.rhyslos.survival.crafting;

import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.food.Freshness;
import com.rhyslos.survival.food.Freshness.Stage;
import com.rhyslos.survival.food.Spoiling;
import com.rhyslos.survival.grapple.GrapplingHookItem;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Things you do to an item that don't turn it into a different item: scraping, salting, lining and adding rope. */
public class HandworkRecipe extends CustomRecipe {
    public enum Kind {
        /** Flint and a raw hide. You keep the flint. */
        SCRAPE,
        /** One salt for up to eight pieces of the same food, or scraped hides. */
        SALT,
        /** A piece of armour and something warm. */
        LINE,
        /** A piece of armour and something cold. It replaces a lining, and the other way around. */
        COOL,
        /** A grappling hook and more rope. */
        LENGTHEN;

        boolean isTool(ItemStack stack) {
            return switch (this) {
                case SCRAPE -> stack.is(Items.FLINT);
                case SALT -> stack.is(ModItems.SALT);
                case LINE -> stack.is(ModTags.LININGS);
                case COOL -> stack.is(ModTags.COOLING_INLAYS);
                case LENGTHEN -> stack.is(ModItems.ROPE);
            };
        }

        boolean worksOn(ItemStack stack) {
            boolean rawHide = stack.getItemHolder().getData(ModDataMaps.DRIES_INTO) != null && !stack.is(ModTags.JUST_DRIES);
            return switch (this) {
                case SCRAPE -> rawHide && !stack.has(ModComponents.SCRAPED) && !Freshness.isRotten(stack);
                case SALT -> (stack.is(ModTags.CAN_BE_SALTED) || rawHide && stack.has(ModComponents.SCRAPED) && !stack.is(Items.RABBIT_HIDE))
                        && !Freshness.isRotten(stack) && !Freshness.stageOf(stack).isPreserved();
                case LINE -> stack.getItem() instanceof ArmorItem && !stack.has(ModComponents.LINING) && !stack.is(ModTags.WARM_ALREADY) && !stack.is(ModTags.SUITS_ANY_WEATHER);
                case COOL -> stack.getItem() instanceof ArmorItem && !stack.has(ModComponents.COOLING) && !stack.is(ModTags.WARM_CLOTHING) && !stack.is(ModTags.SUITS_ANY_WEATHER);
                case LENGTHEN -> stack.is(ModItems.GRAPPLING_HOOK) && GrapplingHookItem.ropeLength(stack) < GrapplingHookItem.MOST_ROPE;
            };
        }
    }

    private final Kind kind;

    public HandworkRecipe(CraftingBookCategory category, Kind kind) {
        super(category);
        this.kind = kind;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        int tools = 0;
        ItemStack first = ItemStack.EMPTY;
        int things = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (kind.isTool(stack)) {
                tools++;
            } else if (kind.worksOn(stack) && (first.isEmpty() || ItemStack.isSameItemSameComponents(first, stack))) {
                first = stack;
                things++;
            } else {
                return false;
            }
        }
        return tools == 1 && (kind == Kind.SALT ? things >= 1 : things == 1);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack thing = ItemStack.EMPTY;
        ItemStack tool = ItemStack.EMPTY;
        int things = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (kind.isTool(stack)) {
                tool = stack;
            } else if (!stack.isEmpty()) {
                thing = stack;
                things++;
            }
        }
        ItemStack result = thing.copyWithCount(things);
        switch (kind) {
            case SCRAPE -> result.set(ModComponents.SCRAPED, Unit.INSTANCE);
            case SALT -> result = Spoiling.preserve(result, Stage.SALTED, null);
            case LINE -> {
                result.set(ModComponents.LINING, Unit.INSTANCE);
                result.set(ModComponents.LINING_KIND, tool.is(ModItems.SHEEPSKIN) ? "sheep" : "fur");
                result.remove(ModComponents.COOLING);
            }
            case COOL -> {
                result.set(ModComponents.COOLING, Unit.INSTANCE);
                result.remove(ModComponents.LINING);
                result.remove(ModComponents.LINING_KIND);
            }
            case LENGTHEN -> result.set(ModComponents.ROPE_LENGTH, GrapplingHookItem.ropeLength(thing) + GrapplingHookItem.ROPE_PER_PIECE);
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; kind == Kind.SCRAPE && i < input.size(); i++) {
            if (kind.isTool(input.getItem(i))) {
                remaining.set(i, input.getItem(i).copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return switch (kind) {
            case SCRAPE -> ModRecipes.SCRAPE.get();
            case SALT -> ModRecipes.SALT.get();
            case LINE -> ModRecipes.LINE.get();
            case COOL -> ModRecipes.COOL.get();
            case LENGTHEN -> ModRecipes.LENGTHEN.get();
        };
    }
}
