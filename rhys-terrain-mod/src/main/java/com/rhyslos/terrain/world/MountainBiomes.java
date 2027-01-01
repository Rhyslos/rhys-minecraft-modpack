package com.rhyslos.terrain.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.terrain.Terrain;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Minecraft's own biomes, with a mixed forest up the mountainsides and down in the valleys between them. The trees in it
 * change with the height, see TreeFeatureMixin. Where it's cold there are only spruces, and dry mountains stay open.
 */
public final class MountainBiomes extends BiomeSource {
    public static final MapCodec<MountainBiomes> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("base").forGetter(source -> source.base),
            Biome.CODEC.fieldOf("mixed").forGetter(source -> source.mixed),
            Biome.CODEC.fieldOf("spruce").forGetter(source -> source.spruce),
            Biome.CODEC.fieldOf("snowy").forGetter(source -> source.snowy)
    ).apply(instance, MountainBiomes::new));

    public static final ResourceKey<Biome> MIXED = ResourceKey.create(Registries.BIOME, Terrain.id("mixed_forest"));
    /** Forests that get a few spruces where they're close to a mountain. */
    public static final TagKey<Biome> BELOW_MOUNTAINS = TagKey.create(Registries.BIOME, Terrain.id("below_mountains"));

    private final BiomeSource base;
    private final Holder<Biome> mixed;
    private final Holder<Biome> spruce;
    private final Holder<Biome> snowy;

    public MountainBiomes(BiomeSource base, Holder<Biome> mixed, Holder<Biome> spruce, Holder<Biome> snowy) {
        this.base = base;
        this.mixed = mixed;
        this.spruce = spruce;
        this.snowy = snowy;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return MAP_CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(base.possibleBiomes().stream(), Stream.of(mixed, spruce, snowy)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> ordinary = base.getNoiseBiome(x, y, z, sampler);
        WorldPlan world = WorldPlan.current();
        if (world == null) {
            return ordinary;
        }
        int slope = world.climate().slope(QuartPos.toBlock(x), QuartPos.toBlock(z));
        if (slope != 1 && slope != 2 || ordinary.is(Biomes.LUSH_CAVES) || ordinary.is(Biomes.DRIPSTONE_CAVES) || ordinary.is(Biomes.DEEP_DARK)) {
            return ordinary;
        }
        Climate.TargetPoint weather = sampler.sample(x, y, z);
        float warmth = Climate.unquantizeCoord(weather.temperature());
        float rain = Climate.unquantizeCoord(weather.humidity());
        // Too dry for a forest, or too hot for these trees. The numbers are where Minecraft goes from one kind of weather to the next.
        if (rain < (slope == 1 ? -0.2F : -0.1F) || warmth > 0.55F) {
            return ordinary;
        }
        if (warmth < -0.45F) {
            return snowy;
        }
        // Jungles stay jungles until it gets high.
        if (warmth > 0.2F && rain > 0.3F && slope == 1) {
            return ordinary;
        }
        return warmth < -0.32F || warmth < -0.15F && slope == 2 ? spruce : mixed;
    }
}
