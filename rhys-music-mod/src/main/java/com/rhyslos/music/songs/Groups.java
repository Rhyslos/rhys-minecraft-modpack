package com.rhyslos.music.songs;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sorts every biome into a few kinds, also the ones from other mods. */
public final class Groups {
    /** More special than any biome, with the most special first. */
    public static final List<String> SPECIAL = List.of("raid", "tavern", "village", "cave", "night");
    /** Before you're in a world at all. Only one song can have it. */
    public static final String MENU = "menu";
    /** Not a place, but kept together with them: everyone knows this song already, so there's always something to play. */
    public static final String KNOWN = "known";
    public static final List<String> BIOMES = List.of("plains", "forest", "taiga", "jungle", "savanna", "desert", "badlands", "swamp", "mountain", "snow", "beach", "river", "ocean", "mushroom", "nether", "end");

    /** The first one that fits is what a biome counts as. */
    private static final Map<String, List<TagKey<Biome>>> TAGS = new LinkedHashMap<>();

    static {
        TAGS.put("nether", List.of(BiomeTags.IS_NETHER));
        TAGS.put("end", List.of(BiomeTags.IS_END));
        TAGS.put("cave", List.of(Tags.Biomes.IS_CAVE));
        TAGS.put("mushroom", List.of(Tags.Biomes.IS_MUSHROOM));
        TAGS.put("ocean", List.of(BiomeTags.IS_OCEAN));
        TAGS.put("river", List.of(BiomeTags.IS_RIVER));
        TAGS.put("beach", List.of(BiomeTags.IS_BEACH));
        TAGS.put("badlands", List.of(BiomeTags.IS_BADLANDS));
        TAGS.put("swamp", List.of(Tags.Biomes.IS_SWAMP));
        TAGS.put("jungle", List.of(BiomeTags.IS_JUNGLE));
        TAGS.put("snow", List.of(Tags.Biomes.IS_SNOWY, Tags.Biomes.IS_ICY));
        TAGS.put("savanna", List.of(BiomeTags.IS_SAVANNA));
        TAGS.put("desert", List.of(Tags.Biomes.IS_DESERT));
        TAGS.put("mountain", List.of(BiomeTags.IS_MOUNTAIN, BiomeTags.IS_HILL));
        TAGS.put("taiga", List.of(BiomeTags.IS_TAIGA));
        TAGS.put("forest", List.of(BiomeTags.IS_FOREST));
    }

    private Groups() {
    }

    /** Whether a song that everyone knows has no place of its own. Then it plays wherever no other song fits. */
    public static boolean isAnywhere(List<String> places) {
        return places.contains(KNOWN) && places.stream().allMatch(place -> place.equals(KNOWN) || place.equals(MENU));
    }

    public static String of(Holder<Biome> biome) {
        for (Map.Entry<String, List<TagKey<Biome>>> group : TAGS.entrySet()) {
            if (group.getValue().stream().anyMatch(biome::is)) {
                return group.getKey();
            }
        }
        return "plains";
    }
}
