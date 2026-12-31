package com.rhyslos.villagers.roads;

import net.minecraft.Util;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Knows where villages are going to be before the land is made, by asking the world's seed the same way
 * Minecraft does. That's how roads can lead to places nobody has been yet.
 */
public final class VillageMap {
    private static final Job[] MASTERS = {Job.BLACKSMITH, Job.MERCHANT, Job.PRIEST, Job.CARTOGRAPHER};
    /** How far apart two villages can be and still have a road. */
    private static final int LONGEST_ROAD = 1100;
    private static final int ROADS_PER_VILLAGE = 2;
    /** How many points apart the land along a road is looked at. */
    private static final int SAMPLE = 4;
    private static final int LONGEST_BRIDGE = 90;
    private static volatile VillageMap current;

    /** A place where the world has a village. */
    public record Spot(ChunkPos chunk, long hash) {
        public BlockPos center() {
            return chunk.getMiddleBlockPosition(64);
        }

        public String name() {
            return Names.village(RandomSource.create(hash));
        }

        public boolean isAbandoned() {
            return fate() < 8;
        }

        public boolean isAttacked() {
            return fate() >= 8 && fate() < 18;
        }

        private long fate() {
            return Math.floorMod(hash >> 8, 100L);
        }

        public Job grandMasterJob() {
            return MASTERS[(int) Math.floorMod(hash >> 20, (long) MASTERS.length)];
        }
    }

    /** Somewhere to find a Grand Master. */
    public record Master(BlockPos center, String name, Job grandMasterJob) {
    }

    /** A road as a row of points, about one block apart. */
    public record Road(Spot from, Spot to, int[] x, int[] z, int minX, int minZ, int maxX, int maxZ) {
        public int length() {
            return x.length;
        }

        /** Where there's room for a small stop on the way, or null. */
        public BlockPos crossroads() {
            boolean wanted = length() > 380 && Math.floorMod(from.hash ^ to.hash, 5L) < 2;
            return wanted ? new BlockPos(x[length() / 2], 64, z[length() / 2]) : null;
        }
    }

    private final long seed;
    private final RandomSpreadStructurePlacement placement;
    private final Set<Holder<Biome>> biomes = new LinkedHashSet<>();
    private final ChunkGenerator generator;
    private final RandomState state;
    private final LevelHeightAccessor height;
    private final Map<Long, Optional<Spot>> spots = new ConcurrentHashMap<>();
    private final Map<Long, List<Spot>> neighbours = new ConcurrentHashMap<>();
    private final Map<Long, List<Road>> roads = new ConcurrentHashMap<>();
    private final Set<Long> prepared = ConcurrentHashMap.newKeySet();
    private final Map<Long, boolean[]> open = new ConcurrentHashMap<>();

    public VillageMap(long seed, RegistryAccess registries, ChunkGenerator generator, RandomState state, LevelHeightAccessor height, boolean structures) {
        this.seed = seed;
        this.generator = generator;
        this.state = state;
        this.height = height;
        StructureSet set = registries.registryOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.VILLAGES);
        this.placement = structures && set != null && set.placement() instanceof RandomSpreadStructurePlacement spread ? spread : null;
        if (placement != null) {
            set.structures().forEach(entry -> entry.structure().value().biomes().forEach(biomes::add));
        }
    }

    public static VillageMap of(ServerLevel level) {
        VillageMap map = current;
        if (map == null) {
            ServerLevel overworld = level.getServer().overworld();
            map = new VillageMap(overworld.getSeed(), overworld.registryAccess(), overworld.getChunkSource().getGenerator(), overworld.getChunkSource().randomState(), overworld,
                    level.getServer().getWorldData().worldGenOptions().generateStructures());
            current = map;
        }
        return map;
    }

    public static void clear() {
        current = null;
    }

    // Where villages are

    private int region(int chunk) {
        return Math.floorDiv(chunk, placement.spacing());
    }

    private ChunkPos candidate(int regionX, int regionZ) {
        return placement.getPotentialStructureChunk(seed, regionX * placement.spacing(), regionZ * placement.spacing());
    }

    private long hash(int regionX, int regionZ) {
        return Mth.getSeed(regionX, 7, regionZ) * 31 ^ Long.rotateLeft(Mth.getSeed(regionZ, 13, regionX) + seed * 0x9E3779B97F4A7C15L, 17);
    }

    private Optional<Spot> spot(int regionX, int regionZ) {
        return spots.computeIfAbsent(ChunkPos.asLong(regionX, regionZ), key -> {
            ChunkPos chunk = candidate(regionX, regionZ);
            int x = chunk.getMinBlockX();
            int z = chunk.getMinBlockZ();
            int y = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, state);
            Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.sampler());
            return biomes.contains(biome) ? Optional.of(new Spot(chunk, hash(regionX, regionZ))) : Optional.empty();
        });
    }

    private List<Spot> around(int blockX, int blockZ, int regions) {
        List<Spot> found = new ArrayList<>();
        if (placement != null) {
            int regionX = region(blockX >> 4);
            int regionZ = region(blockZ >> 4);
            for (int x = regionX - regions; x <= regionX + regions; x++) {
                for (int z = regionZ - regions; z <= regionZ + regions; z++) {
                    spot(x, z).ifPresent(found::add);
                }
            }
        }
        return found;
    }

    public Spot at(ChunkPos chunk) {
        return around(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 0).stream().filter(spot -> spot.chunk.equals(chunk)).findFirst().orElse(null);
    }

    /** The closest village spot within this many blocks, or null. */
    public Spot at(BlockPos pos, int radius) {
        return around(pos.getX(), pos.getZ(), 1).stream().filter(spot -> Villages.flatDistance(spot.center(), pos) < radius)
                .min(Comparator.comparingDouble(spot -> Villages.flatDistance(spot.center(), pos))).orElse(null);
    }

    public Spot nearest(BlockPos pos) {
        return around(pos.getX(), pos.getZ(), 5).stream().min(Comparator.comparingDouble(spot -> Villages.flatDistance(spot.center(), pos))).orElse(null);
    }

    /** The nearest two or so villages, which have roads between them. */
    public List<Spot> neighbours(Spot spot) {
        return neighbours.computeIfAbsent(spot.chunk.toLong(), key -> around(spot.center().getX(), spot.center().getZ(), 2).stream()
                .filter(other -> !other.chunk.equals(spot.chunk) && Villages.flatDistance(other.center(), spot.center()) < LONGEST_ROAD)
                .sorted(Comparator.comparingDouble(other -> Villages.flatDistance(other.center(), spot.center()))).limit(ROADS_PER_VILLAGE).toList());
    }

    // Grand Masters

    private boolean isLucky(long hash, int luck) {
        return Math.floorMod(Mth.murmurHash3Mixer((int) (hash >>> 31) + luck * 7919), VillagersConfig.GRAND_MASTER_RARITY.get()) == 0;
    }

    public boolean hasGrandMaster(Spot spot, int luck) {
        return !spot.isAbandoned() && isLucky(spot.hash, luck);
    }

    /** Follows what's really true in villages that have been found, and the seed everywhere else. */
    public Master nearestGrandMaster(ServerLevel level, BlockPos pos) {
        Villages known = Villages.of(level);
        List<Master> masters = new ArrayList<>();
        known.all().stream().filter(village -> village.grandMaster() != null).forEach(village -> masters.add(new Master(village.center(), village.name(), village.grandMaster())));
        if (placement != null) {
            int regionX = region(pos.getX() >> 4);
            int regionZ = region(pos.getZ() >> 4);
            for (int x = regionX - 12; x <= regionX + 12; x++) {
                for (int z = regionZ - 12; z <= regionZ + 12; z++) {
                    // Luck first, because asking about the land takes longer.
                    if (isLucky(hash(x, z), known.grandMasterLuck())) {
                        spot(x, z).filter(spot -> hasGrandMaster(spot, known.grandMasterLuck()) && known.at(spot.center(), Village.RADIUS + 20) == null)
                                .ifPresent(spot -> masters.add(new Master(spot.center(), spot.name(), spot.grandMasterJob())));
                    }
                }
            }
        }
        return masters.stream().min(Comparator.comparingDouble(master -> Villages.flatDistance(master.center, pos))).orElse(null);
    }

    // Roads

    /** Every road that could come near this chunk. */
    public List<Road> roadsNear(ChunkPos chunk) {
        if (placement == null) {
            return List.of();
        }
        long key = ChunkPos.asLong(region(chunk.x), region(chunk.z));
        List<Road> near = roads.get(key);
        if (near == null) {
            Map<Long, Road> found = new LinkedHashMap<>();
            for (Spot spot : around(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 2)) {
                for (Spot other : neighbours(spot)) {
                    // Always drawn from the same end, whichever side asks.
                    boolean first = spot.chunk.toLong() < other.chunk.toLong();
                    Road road = draw(first ? spot : other, first ? other : spot);
                    found.put(road.from.chunk.toLong() * 31 + road.to.chunk.toLong(), road);
                }
            }
            near = List.copyOf(found.values());
            roads.put(key, near);
        }
        return near;
    }

    private static Road draw(Spot from, Spot to) {
        BlockPos a = from.center();
        BlockPos b = to.center();
        double dx = b.getX() - a.getX();
        double dz = b.getZ() - a.getZ();
        double length = Math.hypot(dx, dz);
        RandomSource random = RandomSource.create(from.hash ^ to.hash * 3);
        double wide = (random.nextDouble() - 0.5) * length * 0.2;
        double middle = (random.nextDouble() - 0.5) * length * 0.12;
        double small = (random.nextDouble() - 0.5) * 14;
        int points = (int) (length * 1.15) + 2;
        int[] x = new int[points];
        int[] z = new int[points];
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double off = Math.sin(Math.PI * t) * wide + Math.sin(2 * Math.PI * t) * middle + Math.sin(Math.PI * t) * Math.sin(length / 22 * t) * small;
            x[i] = (int) Math.round(a.getX() + dx * t - dz / length * off);
            z[i] = (int) Math.round(a.getZ() + dz * t + dx / length * off);
            minX = Math.min(minX, x[i]);
            minZ = Math.min(minZ, z[i]);
            maxX = Math.max(maxX, x[i]);
            maxZ = Math.max(maxZ, z[i]);
        }
        return new Road(from, to, x, z, minX, minZ, maxX, maxZ);
    }

    /** Works out the roads around here in the background, long before anyone reaches them. */
    public void prepare(ChunkPos chunk) {
        if (placement != null && VillagersConfig.ROADS.get() && prepared.add(ChunkPos.asLong(region(chunk.x), region(chunk.z)))) {
            Util.backgroundExecutor().execute(() -> roadsNear(chunk).forEach(this::open));
        }
    }

    /** Which parts of a road can be built. Cliffs and wide water are left alone, and so are short bits between them. */
    public boolean[] open(Road road) {
        return open.computeIfAbsent(road.from.chunk.toLong() * 31 + road.to.chunk.toLong(), key -> {
            int samples = road.length() / SAMPLE + 1;
            int[] surface = new int[samples];
            int[] depth = new int[samples];
            for (int i = 0; i < samples; i++) {
                int point = Math.min(i * SAMPLE, road.length() - 1);
                surface[i] = generator.getBaseHeight(road.x[point], road.z[point], Heightmap.Types.WORLD_SURFACE_WG, height, state);
                depth[i] = surface[i] - generator.getBaseHeight(road.x[point], road.z[point], Heightmap.Types.OCEAN_FLOOR_WG, height, state);
            }
            boolean[] good = new boolean[samples];
            for (int i = 0; i < samples; i++) {
                good[i] = i == 0 || Math.abs(surface[i] - surface[i - 1]) <= 5;
            }
            for (int i = 0; i < samples; i++) {
                int end = i;
                boolean deep = false;
                while (end < samples && depth[end] > 0) {
                    deep |= depth[end] > 14;
                    end++;
                }
                if (deep || (end - i) * SAMPLE > LONGEST_BRIDGE) {
                    Arrays.fill(good, i, end, false);
                }
                i = Math.max(i, end);
            }
            int closed = 0;
            for (int i = 0; i < samples; i++) {
                int end = i;
                while (end < samples && good[end]) {
                    end++;
                }
                if ((end - i) * SAMPLE < 32) {
                    Arrays.fill(good, i, end, false);
                    closed += end - i;
                }
                if (end < samples) {
                    closed++;
                }
                i = end;
            }
            boolean tooRough = closed > samples / 2;
            boolean[] points = new boolean[road.length()];
            for (int i = 0; i < points.length; i++) {
                points[i] = !tooRough && good[i / SAMPLE];
            }
            return points;
        });
    }

    public List<BlockPos> crossroadsNear(BlockPos pos, int radius) {
        return !VillagersConfig.ROADS.get() ? List.of() : roadsNear(new ChunkPos(pos)).stream().map(Road::crossroads).filter(spot -> spot != null && Villages.flatDistance(spot, pos) < radius).toList();
    }

    public static boolean isOverworld(Level level) {
        return level.dimension() == Level.OVERWORLD;
    }
}
