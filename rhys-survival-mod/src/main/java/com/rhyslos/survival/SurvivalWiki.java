package com.rhyslos.survival;

import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.wiki.Wiki.Part;
import com.rhyslos.rhylib.wiki.Wiki.Way;
import com.rhyslos.survival.crafting.Stations;
import com.rhyslos.survival.registry.ModDataMaps;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

/** Tells the wiki about racks, pots and logs. */
final class SurvivalWiki {
    private SurvivalWiki() {
    }

    static void init() {
        Wiki.addMod(Survival.MOD_ID);
        Wiki.addWays(SurvivalWiki::ways);
        Wiki.craftedAt(result -> Stations.needsBench(result) ? ModItems.WOODWORKING_BENCH.get() : null);
        Wiki.addFacts((stack, facts) -> {
            Integer water = stack.getItemHolder().getData(ModDataMaps.WATER);
            if (water != null) {
                facts.accept("Water", water < 0 ? "Makes you thirsty" : (water % 2 == 0 ? String.valueOf(water / 2) : water / 2.0) + " drops");
            }
            Float days = stack.getItemHolder().getData(ModDataMaps.SHELF_LIFE);
            if (days != null) {
                facts.accept("Keeps for", (days == Math.rint(days) ? String.valueOf(Math.round(days)) : days) + " days");
            }
            Float warmth = stack.getItemHolder().getData(ModDataMaps.WARMTH);
            if (warmth != null) {
                facts.accept("Warmth", warmth == Math.rint(warmth) ? String.valueOf(Math.round(warmth)) : String.valueOf(warmth));
            }
        });
    }

    private static void ways(Level level, Consumer<Way> ways) {
        Part log = Part.of(Ingredient.of(ItemTags.LOGS_THAT_BURN), 1);
        ways.accept(new Way("split", List.of(ModItems.WOODCUTTING_LOG.get(), ModItems.FLINT_AXE.get()), List.of(log), 0, new ItemStack(ModItems.CRUDE_PLANKS.get(), SurvivalConfig.CRUDE_PLANKS_PER_LOG.get()), "Right-click the woodcutting log with an axe to put a log on it, and hit it."));
        for (Item item : BuiltInRegistries.ITEM) {
            Item dried = new ItemStack(item).getItemHolder().getData(ModDataMaps.DRIES_INTO);
            if (dried != null) {
                ways.accept(new Way("dry", List.of(ModItems.PELT_DRYING_RACK.get()), List.of(Part.of(item, 1)), 0, new ItemStack(dried), new ItemStack(item).is(ModTags.JUST_DRIES) ? "It takes one Minecraft day." : item == Items.RABBIT_HIDE ? "Scrape it with flint first. It takes one Minecraft day." : "Scrape it with flint and salt it first. It takes one Minecraft day."));
            }
        }
        ways.accept(new Way("light", List.of(Items.CAMPFIRE, Items.FLINT_AND_STEEL), List.of(Part.of(ModItems.UNLIT_RESIN_TORCH, 1)), 0, new ItemStack(ModItems.RESIN_TORCH.get()), "Click a fire with it, or use flint and steel on one that's placed."));
        ways.accept(new Way("boil", List.of(ModItems.CLAY_POT.get(), Items.CAMPFIRE), List.of(Part.of(Items.WATER_BUCKET, 1)), 0, new ItemStack(ModItems.SALT.get()), "Sea water. One salt for each drink in the pot."));
    }
}
