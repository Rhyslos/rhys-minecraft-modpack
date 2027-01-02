package com.rhyslos.blacksmithing.metal;

import net.minecraft.world.item.ArmorItem;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.Locale;

import static com.rhyslos.blacksmithing.metal.Metal.BRONZE;
import static com.rhyslos.blacksmithing.metal.Metal.COPPER;
import static com.rhyslos.blacksmithing.metal.Metal.IRON;
import static com.rhyslos.blacksmithing.metal.Metal.SILVER;
import static com.rhyslos.blacksmithing.metal.Metal.STEEL;

/** What you can shape hot metal into. The first ones, up to the blade, are only the shape a tool has on the anvil, and the rest of the parts get a quality and are put together afterwards. */
public enum Shape {
    PICKAXE_HEAD(3, 10), AXE_HEAD(3, 10), SHOVEL_HEAD(1, 6), HOE_HEAD(2, 8),
    // Only for the Combat mod's weapons
    LONG_BLADE(5, 16), BATTLE_AXE_HEAD(4, 14), SPEARHEAD(2, 8), DAGGER_BLADE(1, 8),
    BLADE(2, 10),
    SKULL_CAP(3, 10), VISOR(1, 6), PAULDRONS(2, 8), BREASTPLATE(4, 16), GAUNTLETS(2, 8), CUISSES(4, 12), GREAVES(2, 8), SABATONS(4, 12),
    SMITHING_HAMMER(3, 8), NAILS(1, 4), SAW_BLADE(2, 8), GEAR(2, 8), RIVETS(1, 4), PLATES(1, 4), ARROWHEADS(1, 4), HUNTING_ARROWHEADS(1, 4), BODKIN_ARROWHEADS(1, 5), TRIGGERS(1, 5);

    /** The ones with the longest names come first, because an iron_long_blade also ends with blade. */
    public static final List<Shape> PARTS = List.of(LONG_BLADE, BATTLE_AXE_HEAD, SPEARHEAD, DAGGER_BLADE, PICKAXE_HEAD, AXE_HEAD, SHOVEL_HEAD, HOE_HEAD, BLADE,
            SKULL_CAP, VISOR, PAULDRONS, BREASTPLATE, GAUNTLETS, CUISSES, GREAVES, SABATONS);
    /** Armour is made in pieces, which are strapped together afterwards. */
    public static final Map<ArmorItem.Type, List<Shape>> ARMOUR = Map.of(
            ArmorItem.Type.HELMET, List.of(SKULL_CAP, VISOR),
            ArmorItem.Type.CHESTPLATE, List.of(PAULDRONS, BREASTPLATE, GAUNTLETS),
            ArmorItem.Type.LEGGINGS, List.of(CUISSES, GREAVES),
            ArmorItem.Type.BOOTS, List.of(SABATONS));

    /** How many ingots it takes. */
    public final int cost;
    /** How many hits it takes on the anvil. */
    public final int hits;

    Shape(int cost, int hits) {
        this.cost = cost;
        this.hits = hits;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Parts of weapons that only the Combat mod has. */
    public boolean isForCombat() {
        return this == LONG_BLADE || this == BATTLE_AXE_HEAD || this == SPEARHEAD || this == DAGGER_BLADE;
    }

    public boolean isPart() {
        return PARTS.contains(this);
    }

    /** Whether this is a loose part, which has a quality of its own. */
    public static boolean isPart(ItemStack stack) {
        return of(stack) != null;
    }

    /** Which armour this is a piece of, or null. */
    public ArmorItem.Type armour() {
        return ARMOUR.entrySet().stream().filter(entry -> entry.getValue().contains(this)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** The shape of a loose part, or null for anything else. */
    public static Shape of(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return !id.getNamespace().equals(Blacksmithing.MOD_ID) ? null : PARTS.stream().filter(shape -> id.getPath().endsWith("_" + shape.id())).findFirst().orElse(null);
    }

    /** What you get, or nothing if this metal can't be made into it. Saw blades and gears belong to the Survival mod, and rivets and small plates to the Combat mod. */
    public ItemStack made(Metal metal) {
        return switch (this) {
            case SMITHING_HAMMER -> metal == BRONZE || metal == IRON || metal == STEEL ? find(Blacksmithing.MOD_ID, "smithing_hammer", 1) : ItemStack.EMPTY;
            case NAILS -> metal == COPPER || metal == IRON ? find(Blacksmithing.MOD_ID, "nails", 8) : ItemStack.EMPTY;
            case SAW_BLADE -> metal == COPPER || metal == IRON ? find(RhyMods.SURVIVAL, metal.id() + "_saw_blade", 1) : ItemStack.EMPTY;
            case ARROWHEADS -> metal == SILVER ? find(Blacksmithing.MOD_ID, "silver_arrowhead", 8) : ItemStack.EMPTY;
            case HUNTING_ARROWHEADS -> metal == COPPER || metal == BRONZE || metal == IRON ? find(RhyMods.COMBAT, "hunting_arrowhead", 16) : ItemStack.EMPTY;
            case BODKIN_ARROWHEADS -> metal == IRON || metal == STEEL ? find(RhyMods.COMBAT, "bodkin_arrowhead", 16) : ItemStack.EMPTY;
            case TRIGGERS -> metal == IRON || metal == STEEL ? find(RhyMods.COMBAT, "iron_trigger", 2) : ItemStack.EMPTY;
            case RIVETS -> find(RhyMods.COMBAT, metal.id() + "_rivets", 12);
            case PLATES -> find(RhyMods.COMBAT, metal.id() + "_plates", 4);
            case GEAR -> metal == IRON ? find(RhyMods.SURVIVAL, "gear", 1) : ItemStack.EMPTY;
            default -> find(Blacksmithing.MOD_ID, metal.id() + "_" + id(), 1);
        };
    }

    private static ItemStack find(String namespace, String path, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
