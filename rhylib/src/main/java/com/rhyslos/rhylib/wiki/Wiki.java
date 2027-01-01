package com.rhyslos.rhylib.wiki;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The wiki that opens in the browser. The game writes it from its own recipes, so it always fits the version and the mods
 * you have. Each mod adds what the recipes don't tell, and its own texts in assets/mod/wiki.
 */
public final class Wiki {
    /** One ingredient, which can be one of several things. */
    public record Part(List<Item> options, int count) {
        public static Part of(ItemLike item, int count) {
            return new Part(List.of(item.asItem()), count);
        }

        public static Part of(Ingredient ingredient, int count) {
            return new Part(Arrays.stream(ingredient.getItems()).map(ItemStack::getItem).distinct().toList(), count);
        }
    }

    /**
     * One way to get something.
     *
     * @param kind     what you do, like "smith" or "dry". The page has a word for each.
     * @param stations what you need for it
     * @param width    how wide the recipe is in a crafting grid, or 0 when the order doesn't matter
     * @param note     anything else to know, or empty
     */
    public record Way(String kind, List<Item> stations, List<Part> parts, int width, ItemStack result, String note) {
    }

    /** Something worth knowing about an item, like how warm it is. */
    public interface Facts {
        void add(ItemStack stack, BiConsumer<String, String> facts);
    }

    static final List<String> MODS = new CopyOnWriteArrayList<>();
    static final List<BiConsumer<Level, Consumer<Way>>> WAYS = new CopyOnWriteArrayList<>();
    static final List<Facts> FACTS = new CopyOnWriteArrayList<>();
    static final List<Predicate<Item>> HIDDEN = new CopyOnWriteArrayList<>();
    static final List<Function<ItemStack, Item>> STATIONS = new CopyOnWriteArrayList<>();

    private Wiki() {
    }

    /** Says that a mod has texts in assets/mod/wiki. */
    public static void addMod(String mod) {
        MODS.add(mod);
    }

    public static void addWays(BiConsumer<Level, Consumer<Way>> ways) {
        WAYS.add(ways);
    }

    public static void addFacts(Facts facts) {
        FACTS.add(facts);
    }

    /** Things players never hold. */
    public static void hide(Predicate<Item> hidden) {
        HIDDEN.add(hidden);
    }

    /** Which block a crafting recipe needs, when it isn't a crafting table. Null for everything else. */
    public static void craftedAt(Function<ItemStack, Item> station) {
        STATIONS.add(station);
    }

    public static boolean isHidden(Item item) {
        return HIDDEN.stream().anyMatch(hidden -> hidden.test(item));
    }
}
