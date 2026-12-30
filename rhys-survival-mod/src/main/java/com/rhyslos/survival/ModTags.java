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

    public static final TagKey<Block> GIVES_GRASS_FIBRE = block("gives_grass_fibre");
    /** Blocks that can light a torch. If they can be turned off, they have to be on. */
    public static final TagKey<Block> FIRE_SOURCES = block("fire_sources");
    /** Fires big enough to warm you. Torches are too small. */
    public static final TagKey<Block> WARMS_PLAYERS = block("warms_players");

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
