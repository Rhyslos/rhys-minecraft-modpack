package com.rhyslos.farming;

import com.rhyslos.farming.brewing.Brew;
import com.rhyslos.farming.cooking.DishRecipe;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.wiki.Wiki.Part;
import com.rhyslos.rhylib.wiki.Wiki.Way;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Tells the wiki about the oven and the brewing barrel. */
final class FarmingWiki {
    private FarmingWiki() {
    }

    static void init() {
        Wiki.addMod(Farming.MOD_ID);
        Wiki.addWays(FarmingWiki::ways);
        Wiki.addFacts((stack, facts) -> {
            for (Brew brew : Brew.values()) {
                if (stack.is(ModItems.dish(brew.id()))) {
                    facts.accept("Effect", brew.effect.value().getDisplayName().getString() + ", " + brew.seconds + " seconds");
                }
            }
        });
    }

    private static void ways(Level level, Consumer<Way> ways) {
        for (var recipe : level.getRecipeManager().getAllRecipesFor(ModRecipes.DISH.get())) {
            DishRecipe dish = recipe.value();
            List<Item> stations = new ArrayList<>(List.of(ModBlocks.COOKING_OVEN.asItem()));
            if (dish.base() != DishRecipe.Base.OVEN) {
                BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).is(dish.base() == DishRecipe.Base.PAN ? ModItems.PANS : ModItems.POTS)).forEach(stations::add);
            }
            // The same thing twice is shown as 2, which is easier to read.
            List<Part> parts = dish.ingredients().stream().map(part -> Part.of(part, 1)).collect(Collectors.groupingBy(Part::options, java.util.LinkedHashMap::new, Collectors.counting()))
                    .entrySet().stream().map(part -> new Part(part.getKey(), part.getValue().intValue())).toList();
            ways.accept(new Way(switch (dish.base()) {
                case OVEN -> "bake";
                case PAN -> "fry";
                case POT -> "stew";
            }, stations, parts, 0, dish.result(), ""));
        }
        for (Brew brew : Brew.values()) {
            List<Part> parts = brew.parts().stream().map(part -> new Part(BuiltInRegistries.ITEM.stream().filter(item -> part.ingredient().test(new ItemStack(item))).toList(), part.count())).toList();
            ways.accept(new Way("brew", List.of(ModBlocks.BREWING_BARREL.asItem()), parts, 0, new ItemStack(ModItems.dish(brew.id()), 4), "And water. It takes 2 days, and you take it out with glass bottles."));
        }
    }
}
