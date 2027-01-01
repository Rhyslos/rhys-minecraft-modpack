package com.rhyslos.combat;

import com.rhyslos.combat.archery.Fletching;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.rhylib.wiki.Wiki.Part;
import com.rhyslos.rhylib.wiki.Wiki.Way;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Tells the wiki how armour is strapped together, and what kind it is. */
final class CombatWiki {
    private CombatWiki() {
    }

    static void init() {
        Wiki.addMod(Combat.MOD_ID);
        Wiki.addWays(CombatWiki::ways);
        Wiki.hide(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Combat.MOD_ID) && !ModItems.canBeMade(item));
        Wiki.craftedAt(result -> result.is(Fletching.NEEDS_TABLE) ? Items.FLETCHING_TABLE : null);
        Wiki.addFacts((stack, facts) -> {
            if (stack.getItem() instanceof ArmorItem && !Armour.parts(stack).isEmpty()) {
                facts.accept("Kind", switch (Armour.parts(stack).getFirst().kind()) {
                    case PLATE -> "Plate, best against arrows and magic";
                    case MAIL -> "Chainmail, best in close combat";
                    case LEATHER -> "Medium, easy to move in";
                });
            }
        });
    }

    private static void ways(Level level, Consumer<Way> ways) {
        boolean smithing = RhyMods.isInstalled(RhyMods.BLACKSMITHING);
        Item straps = smithing ? BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(RhyMods.BLACKSMITHING, "leather_straps")) : Items.LEATHER;
        ModItems.MADE.forEach((name, whole) -> {
            ItemStack armour = new ItemStack(ModItems.item(name));
            if (whole.piece() != null || !(armour.getItem() instanceof ArmorItem type)) {
                return;
            }
            List<Part> parts = new ArrayList<>();
            ModItems.MADE.forEach((other, made) -> {
                if (made.metal() == whole.metal() && made.kind() == whole.kind() && made.piece() != null && made.piece().armour == type.getType()) {
                    parts.add(Part.of(ModItems.item(other), 1));
                }
            });
            parts.add(Part.of(straps, 1));
            ways.accept(new Way("craft", List.of(smithing ? Items.ARMOR_STAND : Items.CRAFTING_TABLE), parts, 0, armour, "You can mix metals and kinds. The " + (type.getType() == ArmorItem.Type.CHESTPLATE ? "one for the body" : "one for the thighs") + " decides what it's called."));
        });
    }
}
