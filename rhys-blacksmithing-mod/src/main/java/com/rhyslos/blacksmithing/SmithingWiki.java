package com.rhyslos.blacksmithing;

import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import com.rhyslos.blacksmithing.smithing.ArmourStands;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.wiki.Wiki.Part;
import com.rhyslos.rhylib.wiki.Wiki.Way;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Tells the wiki about furnaces and anvils. */
final class SmithingWiki {
    private SmithingWiki() {
    }

    static void init() {
        Wiki.addMod(Blacksmithing.MOD_ID);
        Wiki.addWays(SmithingWiki::ways);
        Wiki.craftedAt(result -> ArmourStands.isNeededFor(result) ? Items.ARMOR_STAND : null);
        Wiki.hide(item -> {
            Shape shape = Shape.of(item.getDefaultInstance());
            return item == ModItems.UNFINISHED_PIECE.get() || item == ModItems.UNFINISHED_ARMOUR.get() || shape != null && shape.armour() == null || ModItems.isUseless(item);
        });
    }

    private static List<Item> furnaces(int heat) {
        return switch (heat) {
            case 1 -> List.of(ModBlocks.CRUDE_FURNACE.asItem(), ModBlocks.BRICK_FORGE.asItem(), ModBlocks.FOUNDRY.asItem());
            case 2 -> List.of(ModBlocks.BRICK_FORGE.asItem(), ModBlocks.BELLOWS.asItem());
            default -> List.of(ModBlocks.FOUNDRY.asItem(), ModBlocks.CRUCIBLE.asItem(), ModBlocks.BELLOWS.asItem());
        };
    }

    private static String heat(int heat) {
        return heat == 1 ? "Any fire is hot enough." : heat == 2 ? "Needs a brick forge with bellows." : "Needs a foundry with a crucible, bellows run by a water wheel, an ingot mould and rhycorium briquettes.";
    }

    private static void ways(Level level, Consumer<Way> ways) {
        for (var recipe : level.getRecipeManager().getAllRecipesFor(ModRecipes.SMELTING.get())) {
            ways.accept(new Way("melt", furnaces(recipe.value().heat()), recipe.value().ingredients().stream().map(part -> Part.of(part.ingredient(), part.count())).toList(), 0, recipe.value().result(), heat(recipe.value().heat())));
        }
        for (Metal metal : Metal.values()) {
            if (ModItems.isUseless(metal.ingot())) {
                continue;
            }
            for (Forging.Choice choice : Forging.everything(level, metal)) {
                List<Part> parts = new ArrayList<>();
                parts.add(Part.of(metal.ingot(), choice.cost()));
                choice.extras().forEach(extra -> parts.add(Part.of(extra.ingredient(), extra.count())));
                List<Item> stations = metal.needsAnvil ? List.of(Items.ANVIL, ModItems.SMITHING_HAMMER.get(), ModItems.TONGS.get()) : List.of(ModBlocks.FLAT_STONE_ANVIL.asItem(), Items.ANVIL, ModItems.TONGS.get());
                ways.accept(new Way("smith", stations, parts, 0, choice.made(), choice.hits() + " hits. Heat the ingots first, and cool it in water afterwards."));
            }
            ways.accept(new Way("melt", furnaces(metal.heat), List.of(Part.of(ModItems.FAILED_METALWORK, FailedWorkItem.PER_INGOT)), 0, new ItemStack(metal.ingot()), "Failed work of this metal. " + heat(metal.heat)));
        }
    }
}
