package com.rhyslos.survival;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/** Groups of blocks and items that can be changed with a data pack. */
public final class ModTags {
    public static final TagKey<Item> CUTS_GRASS = item("cuts_grass");
    /** Things that are already burning, or make a spark. */
    public static final TagKey<Item> LIGHTS_TORCHES = item("lights_torches");
    public static final TagKey<Item> WARM_CLOTHING = item("warm_clothing");

    /** Food that keeps by itself, like honey. */
    public static final TagKey<Item> NEVER_ROTS = item("never_rots");
    /** Food that can hang on a drying rack. */
    public static final TagKey<Item> CAN_BE_DRIED = item("can_be_dried");
    public static final TagKey<Item> CAN_BE_SALTED = item("can_be_salted");
    /** Things for the pelt rack that don't need scraping or salt, like sinew from the Combat mod. */
    public static final TagKey<Item> JUST_DRIES = item("just_dries");
    /** Warm materials that armour can be lined with. */
    public static final TagKey<Item> LININGS = item("linings");
    /** Something cold to put in armour, for the desert. Added by the Blacksmithing mod. */
    public static final TagKey<Item> COOLING_INLAYS = item("cooling_inlays");
    /** Metal armour that's light enough not to sink in the snow. */
    public static final TagKey<Item> LIGHT_ARMOUR = item("light_armour");
    /** Metal armour that's fine in the cold and the heat without a lining or an inlay. */
    public static final TagKey<Item> SUITS_ANY_WEATHER = item("suits_any_weather");
    /** Clothing that's warm by itself and doesn't need a lining. */
    public static final TagKey<Item> WARM_ALREADY = item("warm_already");

    /** Everything the crafting table no longer makes. */
    public static final TagKey<Item> MADE_AT_WOODWORKING_BENCH = item("made_at_woodworking_bench");

    public static final TagKey<Block> GIVES_GRASS_FIBRE = block("gives_grass_fibre");
    /** Blocks that can light a torch. If they can be turned off, they have to be on. */
    public static final TagKey<Block> FIRE_SOURCES = block("fire_sources");
    /** Fires big enough to warm you. Torches are too small. */
    public static final TagKey<Block> WARMS_PLAYERS = block("warms_players");

    /** Snow that only slows metal armour down when it's more than one layer deep. */
    public static final TagKey<Block> EASY_WHEN_THIN = block("easy_when_thin");

    /** Biomes where the water is perfectly safe. */
    public static final TagKey<Biome> RUNNING_WATER = biome("has_running_water");
    /** Biomes where it always makes you sick. */
    public static final TagKey<Biome> SWAMPY_WATER = biome("has_swampy_water");
    public static final TagKey<Biome> SEA_WATER = biome("has_sea_water");

    private ModTags() {
    }

    private static TagKey<Biome> biome(String name) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, name));
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, name));
    }

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, name));
    }
}
