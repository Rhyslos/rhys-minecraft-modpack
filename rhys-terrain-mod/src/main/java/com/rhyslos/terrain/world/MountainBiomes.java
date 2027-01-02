package com.rhyslos.terrain.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Seas;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
            Biome.CODEC.fieldOf("snowy").forGetter(source -> source.snowy),
            Biome.CODEC.fieldOf("maple").forGetter(source -> source.maple),
            Biome.CODEC.fieldOf("lowlands").forGetter(source -> source.lowlands),
            Biome.CODEC.fieldOf("trench").forGetter(source -> source.trench),
            Biome.CODEC.fieldOf("cold_trench").forGetter(source -> source.coldTrench),
            Biome.CODEC.fieldOf("lukewarm_trench").forGetter(source -> source.lukewarmTrench),
            Biome.CODEC.fieldOf("warm_trench").forGetter(source -> source.warmTrench),
            Biome.CODEC.fieldOf("riverlands").forGetter(source -> source.riverlands),
            Codec.unboundedMap(Codec.STRING, Biome.CODEC).fieldOf("sea").forGetter(source -> source.sea)
    ).apply(instance, MountainBiomes::new));

    public static final ResourceKey<Biome> MIXED = ResourceKey.create(Registries.BIOME, Terrain.id("mixed_forest"));
    public static final ResourceKey<Biome> MAPLE = ResourceKey.create(Registries.BIOME, Terrain.id("maple_forest"));
    public static final ResourceKey<Biome> LOWLANDS = ResourceKey.create(Registries.BIOME, Terrain.id("lowlands"));
    public static final ResourceKey<Biome> TRENCH = ResourceKey.create(Registries.BIOME, Terrain.id("reef_trench"));
    public static final ResourceKey<Biome> RIVERLANDS = ResourceKey.create(Registries.BIOME, Terrain.id("riverlands"));
    /** Forests that get a few spruces where they're close to a mountain. */
    public static final TagKey<Biome> BELOW_MOUNTAINS = TagKey.create(Registries.BIOME, Terrain.id("below_mountains"));

    private final BiomeSource base;
    private final Holder<Biome> mixed;
    private final Holder<Biome> spruce;
    private final Holder<Biome> snowy;
    /** Snow and bare rock, for the very highest tops. Found the first time it's needed, since the biomes aren't ready when the world is read. */
    private volatile Holder<Biome> top;
    private final Holder<Biome> maple;
    private final Holder<Biome> lowlands;
    /** The same trench four times, so the water always has the colour of the sea around it. */
    private final Holder<Biome> trench;
    private final Holder<Biome> coldTrench;
    private final Holder<Biome> lukewarmTrench;
    private final Holder<Biome> warmTrench;
    private final Holder<Biome> riverlands;
    /** One for each kind of sea floor that isn't just sand, by its name in Seas.Area. */
    private final Map<String, Holder<Biome>> sea;
    private volatile Holder<Biome> plains;

    public MountainBiomes(BiomeSource base, Holder<Biome> mixed, Holder<Biome> spruce, Holder<Biome> snowy, Holder<Biome> maple, Holder<Biome> lowlands, Holder<Biome> trench, Holder<Biome> coldTrench,
                          Holder<Biome> lukewarmTrench, Holder<Biome> warmTrench, Holder<Biome> riverlands, Map<String, Holder<Biome>> sea) {
        this.base = base;
        this.mixed = mixed;
        this.spruce = spruce;
        this.snowy = snowy;
        this.maple = maple;
        this.lowlands = lowlands;
        this.trench = trench;
        this.coldTrench = coldTrench;
        this.lukewarmTrench = lukewarmTrench;
        this.warmTrench = warmTrench;
        this.riverlands = riverlands;
        this.sea = Map.copyOf(sea);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return MAP_CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(Stream.concat(base.possibleBiomes().stream(), sea.values().stream()), Stream.of(mixed, spruce, snowy, maple, lowlands, trench, coldTrench, lukewarmTrench, warmTrench, riverlands)).distinct();
    }

    /** What was decided for the 16 columns in one chunk. It's the same all the way up, apart from biomes in caves. */
    private static final class Columns {
        private final byte[] choices = new byte[16];
        /** The biome at the surface and everywhere above it. */
        @SuppressWarnings("unchecked")
        private final Holder<Biome>[] above = new Holder[16];
    }

    private static final int MOST = 20000;
    private static final int ORDINARY = 1;
    private static final int TRENCHES = 2;
    private static final int LOW = 3;
    private static final int MAPLES = 4;
    /** Maples, but only where there would have been a forest anyway. */
    private static final int MAPLES_IN_FORESTS = 5;
    private static final int SNOWS = 6;
    private static final int SPRUCES = 7;
    private static final int MIXES = 8;
    private static final int TOPS = 9;
    private static final int STREAMS = 10;
    private static final int PLAINS = 11;
    /** And then one for each in Seas.Area. */
    private static final int SEAS = 20;

    /** Belongs to one world, and starts again when there's another one. */
    private record Known(WorldPlan world, Map<Long, Columns> chunks) {
    }

    private volatile Known known;

    private Columns columns(WorldPlan world, int x, int z) {
        Known now = known;
        if (now == null || now.world != world) {
            now = new Known(world, new ConcurrentHashMap<>());
            known = now;
        }
        if (now.chunks.size() > MOST) {
            now.chunks.clear();
        }
        return now.chunks.computeIfAbsent((long) (x >> 2) << 32 | z >> 2 & 0xffffffffL, key -> new Columns());
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        WorldPlan world = WorldPlan.current();
        if (world == null) {
            return base.getNoiseBiome(x, y, z, sampler);
        }
        Columns columns = columns(world, x, z);
        int column = (x & 3) << 2 | z & 3;
        // Cave biomes only start some way down, and the sky always has the same biome as the ground.
        boolean above = QuartPos.toBlock(y) >= world.plan().height(QuartPos.toBlock(x), QuartPos.toBlock(z));
        if (above && columns.above[column] != null) {
            return columns.above[column];
        }
        Holder<Biome> ordinary = base.getNoiseBiome(x, y, z, sampler);
        Holder<Biome> chosen = ordinary;
        if (!ordinary.is(Biomes.LUSH_CAVES) && !ordinary.is(Biomes.DRIPSTONE_CAVES) && !ordinary.is(Biomes.DEEP_DARK)) {
            byte choice = columns.choices[column];
            if (choice == 0) {
                choice = (byte) choose(world, x, y, z, sampler);
                columns.choices[column] = choice;
            }
            chosen = switch (choice) {
                case TRENCHES -> ordinary.is(Biomes.WARM_OCEAN) ? warmTrench : ordinary.is(Biomes.LUKEWARM_OCEAN) || ordinary.is(Biomes.DEEP_LUKEWARM_OCEAN) ? lukewarmTrench
                        : ordinary.is(Biomes.OCEAN) || ordinary.is(Biomes.DEEP_OCEAN) ? trench : coldTrench;
                case LOW -> lowlands;
                case MAPLES -> maple;
                case MAPLES_IN_FORESTS -> ordinary.is(BiomeTags.IS_FOREST) ? maple : ordinary;
                case SNOWS -> snowy;
                case TOPS -> top();
                case STREAMS -> riverlands;
                case PLAINS -> plains();
                case SEAS + 1, SEAS + 2, SEAS + 3, SEAS + 4, SEAS + 5 -> sea(Seas.Area.values()[choice - SEAS], ordinary);
                case SPRUCES -> spruce;
                case MIXES -> mixed;
                default -> ordinary.is(Biomes.SAVANNA) && world.climate().isMild(QuartPos.toBlock(x), QuartPos.toBlock(z)) ? plains() : ordinary;
            };
        }
        if (above) {
            columns.above[column] = chosen;
        }
        return chosen;
    }

    private Holder<Biome> top() {
        Holder<Biome> found = top;
        if (found == null) {
            found = find(Biomes.JAGGED_PEAKS, snowy);
            top = found;
        }
        return found;
    }

    private Holder<Biome> sea(Seas.Area area, Holder<Biome> ordinary) {
        boolean frozen = ordinary.is(Biomes.FROZEN_OCEAN) || ordinary.is(Biomes.DEEP_FROZEN_OCEAN);
        // Ice stays ice, unless it's so deep that nobody sees it.
        if (!ordinary.is(BiomeTags.IS_OCEAN) || frozen) {
            return ordinary;
        }
        boolean warm = ordinary.is(Biomes.WARM_OCEAN) || ordinary.is(Biomes.LUKEWARM_OCEAN) || ordinary.is(Biomes.DEEP_LUKEWARM_OCEAN);
        // Coral gardens only grow where it's warm.
        return sea.getOrDefault((area == Seas.Area.CORAL && !warm ? Seas.Area.SEAGRASS : area).name().toLowerCase(Locale.ROOT), ordinary);
    }

    private Holder<Biome> plains() {
        Holder<Biome> found = plains;
        if (found == null) {
            found = find(Biomes.PLAINS, lowlands);
            plains = found;
        }
        return found;
    }

    private Holder<Biome> find(ResourceKey<Biome> wanted, Holder<Biome> otherwise) {
        return base.possibleBiomes().stream().filter(biome -> biome.is(wanted)).findFirst().orElse(otherwise);
    }

    private static int choose(WorldPlan world, int x, int y, int z, Climate.Sampler sampler) {
        int blockX = QuartPos.toBlock(x);
        int blockZ = QuartPos.toBlock(z);
        if (world.climate().isTrench(blockX, blockZ)) {
            return TRENCHES;
        }
        Seas.Area area = world.climate().sea(blockX, blockZ);
        if (area != Seas.Area.SAND) {
            return SEAS + area.ordinal();
        }
        boolean streams = world.climate().isRiverlands(blockX, blockZ);
        if (streams || world.climate().isPlains(blockX, blockZ)) {
            Climate.TargetPoint weather = sampler.sample(x, y, z);
            float warmth = Climate.unquantizeCoord(weather.temperature());
            // Snow and deserts keep their own biomes, and then it's snowy plains or dunes.
            return warmth < -0.45F || warmth > 0.55F ? ORDINARY : streams ? STREAMS : PLAINS;
        }
        int slope = world.climate().slope(blockX, blockZ);
        if (slope > 1 && world.climate().isSnowCap(blockX, blockZ)) {
            return TOPS;
        }
        if (slope < 0 || slope > 2) {
            return ORDINARY;
        }
        Climate.TargetPoint weather = sampler.sample(x, y, z);
        float warmth = Climate.unquantizeCoord(weather.temperature());
        float rain = Climate.unquantizeCoord(weather.humidity());
        // Snow and deserts keep their own biomes, also where the land is low and open.
        if (slope < 2 && warmth > -0.45F && warmth < 0.55F && world.climate().isLowlands(blockX, blockZ)) {
            return LOW;
        }
        if (slope < 2 && warmth > -0.3F && warmth < 0.2F && rain > -0.2F && world.climate().isMaple(blockX, blockZ)) {
            return slope == 1 ? MAPLES : MAPLES_IN_FORESTS;
        }
        // Too dry for a forest, or too hot for these trees. The numbers are where Minecraft goes from one kind of weather to the next.
        if (slope == 0 || rain < (slope == 1 ? -0.2F : -0.1F) || warmth > 0.55F || world.climate().isBroken(blockX, blockZ)) {
            return ORDINARY;
        }
        if (warmth < -0.45F) {
            return SNOWS;
        }
        // Jungles stay jungles until it gets high.
        if (warmth > 0.2F && rain > 0.3F && slope == 1) {
            return ORDINARY;
        }
        return warmth < -0.32F || warmth < -0.15F && slope == 2 ? SPRUCES : MIXES;
    }
}
