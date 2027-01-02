package com.rhyslos.villagers.roads;

import net.minecraft.Util;
import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.village.Buildings;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Harbour;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/**
 * Knows where villages are going to be before the land is made, by asking the world's seed the same way
 * Minecraft does. That's how roads can lead to places nobody has been yet.
 */
public final class VillageMap {
    private static final Job[] MASTERS = {Job.BLACKSMITH, Job.MERCHANT, Job.PRIEST, Job.CARTOGRAPHER};
    /** How far apart two villages can be and still have a road. */
    private static final int LONGEST_ROAD = 1400;
    private static final int ROADS_PER_VILLAGE = 3;
    /** Squares to each side where a road that long can end. */
    private static final int REGIONS = 3;
    /** The road begins this many steps from the middle of a village. */
    public static final int START = 18;
    /** Inside this many steps the road follows the ground and leaves it as it is. */
    public static final int VILLAGE = 46;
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

    /**
     * A road as a row of points, about one block apart.
     *
     * @param y    how high up the road is at each point, which can be half a block
     * @param main whether this is the widest kind
     * @param shared where it's the same road as another one, which then takes care of lamps and such
     * @param fork the point where it leaves the other road, or -1
     * @param stops the points where there are a few buildings. The first is the biggest place, and it's -1 if there isn't one.
     */
    public record Road(Spot from, Spot to, int[] x, int[] z, float[] y, boolean[] open, boolean[] shared, boolean main, int fork, int[] stops, int minX, int minZ, int maxX, int maxZ) {
        public int length() {
            return x.length;
        }

        public boolean isBuilt() {
            return open[open.length / 2];
        }

        /** Steps to the nearest end. */
        public int fromEnd(int i) {
            return Math.min(i, x.length - 1 - i);
        }

        private Landscape.Way way() {
            float[] shape = new float[x.length];
            for (int i = 0; i < shape.length; i++) {
                shape[i] = Math.clamp((fromEnd(i) - VILLAGE + 10) / 24f, 0, 1);
            }
            return new Landscape.Way(x, z, y, open, shape, minX, minZ, maxX, maxZ);
        }

        // The same road always has the same ends.
        @Override
        public boolean equals(Object other) {
            return other instanceof Road road && road.from.equals(from) && road.to.equals(to);
        }

        @Override
        public int hashCode() {
            return from.hashCode() * 31 + to.hashCode();
        }
    }

    private final long seed;
    private final RandomSpreadStructurePlacement placement;
    private final List<Structure> villages = new ArrayList<>();
    private final RegistryAccess registries;
    private final StructureTemplateManager templates;
    private final ChunkGenerator generator;
    private final RandomState state;
    private final LevelHeightAccessor height;
    private final Map<Long, Optional<Spot>> spots = new ConcurrentHashMap<>();
    private final Map<Long, List<Spot>> neighbours = new ConcurrentHashMap<>();
    private final Map<Long, List<Road>> roads = new ConcurrentHashMap<>();
    private final Set<Long> prepared = ConcurrentHashMap.newKeySet();
    private final Map<Long, Road> drawn = new ConcurrentHashMap<>();
    private final Map<Long, Object> drawing = new ConcurrentHashMap<>();
    private final Map<Long, List<Road>> joined = new ConcurrentHashMap<>();
    private final Map<Long, Inn> inns = new ConcurrentHashMap<>();
    private final Map<Long, Optional<HarbourPlan>> shores = new ConcurrentHashMap<>();
    private final Set<Long> asked = ConcurrentHashMap.newKeySet();
    private final Route.Land land;

    public VillageMap(long seed, RegistryAccess registries, ChunkGenerator generator, RandomState state, LevelHeightAccessor height, StructureTemplateManager templates, boolean structures) {
        this.registries = registries;
        this.templates = templates;
        this.seed = seed;
        this.generator = generator;
        this.state = state;
        this.height = height;
        this.land = findLand();
        StructureSet set = registries.registryOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.VILLAGES);
        this.placement = structures && set != null && set.placement() instanceof RandomSpreadStructurePlacement spread ? spread : null;
        if (placement != null) {
            set.structures().forEach(entry -> villages.add(entry.structure().value()));
        }
    }

    public static VillageMap of(ServerLevel level) {
        VillageMap map = current;
        if (map == null) {
            ServerLevel overworld = level.getServer().overworld();
            map = new VillageMap(overworld.getSeed(), overworld.registryAccess(), overworld.getChunkSource().getGenerator(), overworld.getChunkSource().randomState(), overworld, level.getServer().getStructureManager(),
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

    /** The same question Minecraft asks when it makes the land. It looks at the biome where the first house would be, so guessing goes wrong near borders. */
    private boolean isVillage(ChunkPos chunk) {
        for (Structure village : villages) {
            var context = new Structure.GenerationContext(registries, generator, generator.getBiomeSource(), state, templates, seed, chunk, height, village.biomes()::contains);
            if (village.findValidGenerationPoint(context).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private Optional<Spot> spot(int regionX, int regionZ) {
        return spots.computeIfAbsent(ChunkPos.asLong(regionX, regionZ), key -> {
            ChunkPos chunk = candidate(regionX, regionZ);
            if (Landscape.land() != null && !Landscape.land().allowsVillage(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())) {
                return Optional.empty();
            }
            return Landscape.beforeRoads(() -> isVillage(chunk)) ? Optional.of(new Spot(chunk, hash(regionX, regionZ))) : Optional.empty();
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

    /** The nearest three or so villages, which have roads between them. */
    public List<Spot> neighbours(Spot spot) {
        return neighbours.computeIfAbsent(spot.chunk.toLong(), key -> around(spot.center().getX(), spot.center().getZ(), REGIONS).stream()
                .filter(other -> !other.chunk.equals(spot.chunk) && Villages.flatDistance(other.center(), spot.center()) < LONGEST_ROAD)
                .sorted(Comparator.comparingDouble(other -> Villages.flatDistance(other.center(), spot.center()))).limit(ROADS_PER_VILLAGE).toList());
    }

    // Harbours

    /** Where this village has its harbour, or null if there's no calm shore close by. */
    public HarbourPlan harbour(Spot spot) {
        return shores.computeIfAbsent(spot.chunk.toLong(), key -> Landscape.beforeRoads(() -> {
            Shore shore = Shore.find(land, spot.center().getX(), spot.center().getZ());
            return shore == null ? Optional.empty() : Optional.of(HarbourPlan.make(land, shore, Harbour.isSea(biome(Harbour.openWater(shore)))));
        })).orElse(null);
    }

    /** Whether it's known if this village has a harbour. If not, it's worked out in the background, so the game never waits for it. */
    public boolean knowsHarbour(Spot spot) {
        if (shores.containsKey(spot.chunk.toLong())) {
            return true;
        }
        if (asked.add(spot.chunk.toLong())) {
            Util.backgroundExecutor().execute(() -> harbour(spot));
        }
        return false;
    }

    /** The villages whose harbour could reach this chunk. */
    public List<Spot> harboursNear(ChunkPos chunk) {
        BlockPos middle = chunk.getMiddleBlockPosition(64);
        return around(middle.getX(), middle.getZ(), 1).stream().filter(spot -> Villages.flatDistance(spot.center(), middle) < 230 && harbour(spot) != null).toList();
    }

    /** Puts up the parts of harbours that are in this chunk. */
    public boolean buildHarbours(WorldGenLevel level, ChunkPos chunk) {
        boolean placed = false;
        BoundingBox part = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ());
        for (Spot spot : harboursNear(chunk)) {
            HarbourPlan plan = harbour(spot);
            placed |= Harbour.build(level, part, generator, plan, Buildings.Style.of(biome(spot.center().atY(80))), Harbour.isSea(biome(Harbour.openWater(plan.shore()))));
        }
        return placed;
    }

    private Holder<Biome> biome(BlockPos pos) {
        return generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ()), state.sampler());
    }

    /** The harbour of the village that starts in this chunk, while that village is being planned. Null if there isn't one. */
    public static HarbourPlan harbourOf(ChunkGenerator generator, ChunkPos chunk) {
        ServerLevel level = ForTerrain.overworld();
        if (level == null || level.getChunkSource().getGenerator() != generator) {
            return null;
        }
        VillageMap map = of(level);
        Spot spot = map.at(chunk);
        return spot == null ? null : map.harbour(spot);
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
            int size = placement.spacing() * 16;
            int minX = region(chunk.x) * size;
            int minZ = region(chunk.z) * size;
            Set<Road> found = new LinkedHashSet<>();
            for (Spot spot : around(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), REGIONS)) {
                for (Spot other : neighbours(spot)) {
                    BlockPos a = spot.center();
                    BlockPos b = other.center();
                    // A search never goes further than this outside the two villages.
                    int room = 250;
                    if (Math.max(a.getX(), b.getX()) + room >= minX && Math.min(a.getX(), b.getX()) - room <= minX + size
                            && Math.max(a.getZ(), b.getZ()) + room >= minZ && Math.min(a.getZ(), b.getZ()) - room <= minZ + size) {
                        found.add(road(spot, other));
                    }
                }
            }
            near = List.copyOf(found);
            roads.put(key, near);
        }
        return near;
    }

    /** Every village's shortest road is a main road, which is a bit wider. */
    private boolean isMain(Spot from, Spot to) {
        return neighbours(from).getFirst().equals(to) || !neighbours(to).isEmpty() && neighbours(to).getFirst().equals(from);
    }

    private static long link(Spot from, Spot to) {
        return Mth.murmurHash3Mixer(from.chunk.hashCode()) * 0x9E3779B97F4A7C15L ^ to.chunk.toLong();
    }

    /** Always drawn from the same end, whichever side asks. */
    private Road road(Spot one, Spot other) {
        boolean first = one.chunk.toLong() < other.chunk.toLong();
        Spot from = first ? one : other;
        Spot to = first ? other : one;
        long key = link(from, to);
        Road road = drawn.get(key);
        if (road == null) {
            // Nobody does the same long search twice, and searches for different roads can go on at the same time.
            // Drawing a road only ever waits for shorter ones, so two of them can't wait for each other.
            synchronized (drawing.computeIfAbsent(key, k -> new Object())) {
                road = drawn.get(key);
                if (road == null) {
                    road = draw(from, to);
                    drawn.put(key, road);
                }
            }
        }
        return road;
    }

    private static double length(Spot one, Spot other) {
        return Villages.flatDistance(one.center(), other.center());
    }

    /** Everyone this village has a road to, also when it's the other one that wants it. */
    private List<Spot> linked(Spot spot) {
        Set<Spot> all = new LinkedHashSet<>(neighbours(spot));
        around(spot.center().getX(), spot.center().getZ(), REGIONS).stream().filter(other -> !other.equals(spot) && neighbours(other).contains(spot)).forEach(all::add);
        return List.copyOf(all);
    }

    /** The roads that were there first: the shorter ones to the same villages and their neighbours. Only ever asking about shorter ones means it can't go in circles. */
    private List<Road> older(Spot from, Spot to) {
        double length = length(from, to);
        Set<Spot> spots = new LinkedHashSet<>(List.of(from, to));
        spots.addAll(linked(from));
        spots.addAll(linked(to));
        Map<Long, Road> found = new LinkedHashMap<>();
        for (Spot spot : spots) {
            for (Spot other : linked(spot)) {
                boolean first = spot.chunk.toLong() < other.chunk.toLong();
                long key = first ? link(spot, other) : link(other, spot);
                double theirs = length(spot, other);
                if (!found.containsKey(key) && (theirs < length || theirs == length && key < link(from, to)) && meets(from, to, spot, other)) {
                    found.put(key, road(spot, other));
                }
            }
        }
        return found.values().stream().filter(Road::isBuilt).sorted(Comparator.comparingDouble(road -> length(road.from, road.to))).toList();
    }

    /** Whether two roads come anywhere near each other. */
    private static boolean meets(Spot from, Spot to, Spot one, Spot other) {
        BlockPos a = from.center();
        BlockPos b = to.center();
        BlockPos c = one.center();
        BlockPos d = other.center();
        int room = 90;
        return Math.max(a.getX(), b.getX()) + room > Math.min(c.getX(), d.getX()) && Math.min(a.getX(), b.getX()) - room < Math.max(c.getX(), d.getX())
                && Math.max(a.getZ(), b.getZ()) + room > Math.min(c.getZ(), d.getZ()) && Math.min(a.getZ(), b.getZ()) - room < Math.max(c.getZ(), d.getZ());
    }

    private Road draw(Spot from, Spot to) {
        List<Road> older = older(from, to);
        joined.put(link(from, to), older);
        List<Route.Line> joins = older.stream().map(other -> new Route.Line(other.x, other.z, other.y, other.open, other.shared)).toList();
        BlockPos a = from.center();
        BlockPos b = to.center();
        Route route = new Route(land);
        Route.Line line = route.draw(route.search(a.getX(), a.getZ(), b.getX(), b.getZ(), joins), joins);
        int[] x = line.x();
        int[] z = line.z();
        // Water that's too wide for a bridge. Half a road is worse than none.
        boolean whole = true;
        for (int i = START; i < x.length - START; i++) {
            whole &= line.open()[i];
        }
        boolean[] open = new boolean[x.length];
        Arrays.fill(open, whole);
        int fork = -1;
        for (int i = ALONE; i < x.length - ALONE && fork < 0; i++) {
            fork = line.shared()[i] != line.shared()[i - 1] ? i : -1;
        }
        return new Road(from, to, x, z, line.y(), open, line.shared(), isMain(from, to), whole ? fork : -1, whole ? stops(from, to, x, z, fork, older) : new int[]{-1},
                Arrays.stream(x).min().orElse(0), Arrays.stream(z).min().orElse(0), Arrays.stream(x).max().orElse(0), Arrays.stream(z).max().orElse(0));
    }

    /** Steps from a village before a fork counts as being out in the wild. */
    private static final int ALONE = 110;

    /** Blocks between two stops, on whichever road they are. */
    private static final int STOPS_APART = 380;
    /** This far from a village nobody needs a place to rest. */
    private static final int STOPS_FROM_VILLAGE = 170;

    /** Some forks have a few buildings, and so do some of the longer roads. Now and then there is something smaller on the way too. Many roads have nothing. */
    private int[] stops(Spot from, Spot to, int[] x, int[] z, int fork, List<Road> older) {
        long luck = Math.floorMod(Mth.murmurHash3Mixer((int) (from.hash ^ to.hash >>> 9)), 100L);
        int big = fork >= 0 && luck < 40 ? flattest(x, z, fork - 50, fork + 50, older) : -1;
        if (big < 0 && x.length > 420 && luck < 62) {
            big = flattest(x, z, x.length / 3, x.length * 2 / 3, older);
        }
        List<Integer> stops = new ArrayList<>(List.of(big));
        for (int i = STOPS_FROM_VILLAGE; i < x.length - STOPS_FROM_VILLAGE - 50; i += 200) {
            int at = i;
            if (Math.floorMod(Mth.getSeed(x[i], 23, z[i]) >> 18, 100L) < 42 && stops.stream().allMatch(other -> other < 0 || Math.abs(other - at - 25) > STOPS_APART)) {
                int small = flattest(x, z, i, i + 50, older);
                if (small >= 0) {
                    stops.add(small);
                }
            }
        }
        return stops.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The flattest dry place on this part of the road, if it's flat enough and there isn't anything close by already. Otherwise -1. */
    private int flattest(int[] x, int[] z, int first, int last, List<Road> older) {
        int best = -1;
        int least = 24;
        for (int i = Math.max(ALONE, first); i <= Math.min(x.length - ALONE, last); i += 8) {
            int uneven = uneven(x[i], z[i]);
            if (uneven < least) {
                least = uneven;
                best = i;
            }
        }
        if (best >= 0) {
            for (Road other : older) {
                for (int stop : other.stops) {
                    if (stop >= 0 && Math.hypot(other.x[stop] - x[best], other.z[stop] - z[best]) < STOPS_APART) {
                        return -1;
                    }
                }
            }
        }
        return best;
    }

    /** The difference between the highest and the lowest ground, and a lot where it's wet. */
    private int uneven(int x, int z) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int wet = 0;
        for (int dx = -20; dx <= 20; dx += 10) {
            for (int dz = -20; dz <= 20; dz += 10) {
                int y = land.ground(x + dx, z + dz);
                low = Math.min(low, y);
                high = Math.max(high, y);
                // Some water on one side is fine.
                wet += land.water(x + dx, z + dz) != Route.DRY ? 1 : 0;
            }
        }
        return wet > 8 ? 99 : high - low;
    }

    /** Whether the roads around here are already worked out. That can take a while, so nobody who's in a hurry should ask for them before. */
    public boolean isReady(ChunkPos chunk) {
        return placement == null || roads.containsKey(ChunkPos.asLong(region(chunk.x), region(chunk.z)));
    }

    /** Works out the roads around here in the background, long before anyone reaches them. */
    public void prepare(ChunkPos chunk) {
        if (placement != null && VillagersConfig.ROADS.get() && prepared.add(ChunkPos.asLong(region(chunk.x), region(chunk.z)))) {
            Util.backgroundExecutor().execute(() -> {
                // Here first, since someone may be waiting for it, and the stops by the roads too.
                inns(chunk);
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        roadsNear(new ChunkPos(chunk.x + x * placement.spacing(), chunk.z + z * placement.spacing()));
                    }
                }
            });
        }
    }

    /** Which parts of a road are built. It's all or nothing now. */
    public boolean[] open(Road road) {
        return road.open;
    }

    /** How high the land is, from the terrain mod's plan if there is one, and otherwise from Minecraft. */
    private Route.Land findLand() {
        Landscape.Land planned = Landscape.land();
        if (planned != null) {
            return new Route.Land() {
                @Override
                public int ground(int x, int z) {
                    return planned.ground(x, z);
                }

                @Override
                public int water(int x, int z) {
                    int water = planned.water(x, z);
                    return water == Landscape.DRY ? Route.DRY : water;
                }

                @Override
                public int roughGround(int x, int z) {
                    return planned.roughGround(x, z);
                }

                @Override
                public int roughWater(int x, int z) {
                    int water = planned.roughWater(x, z);
                    return water == Landscape.DRY ? Route.DRY : water;
                }
            };
        }
        return new MinecraftLand();
    }

    /** Asking Minecraft about one column takes long, so only every 16th is asked about, and the rest is guessed from those. */
    private final class MinecraftLand implements Route.Land {
        private static final int APART = 16;
        private final Map<Long, int[]> columns = new ConcurrentHashMap<>();

        /** The highest solid block and the highest block of anything. */
        private int[] column(int x, int z) {
            long key = ChunkPos.asLong(x, z);
            int[] known = columns.get(key);
            if (known == null) {
                NoiseColumn column = generator.getBaseColumn(x, z, height, state);
                int y = height.getMaxBuildHeight() - 1;
                while (y > height.getMinBuildHeight() && column.getBlock(y).isAir()) {
                    y--;
                }
                int top = y;
                while (y > height.getMinBuildHeight() && !column.getBlock(y).getFluidState().isEmpty()) {
                    y--;
                }
                known = new int[]{y, top};
                if (columns.size() > 200000) {
                    columns.clear();
                }
                columns.put(key, known);
            }
            return known;
        }

        @Override
        public int ground(int x, int z) {
            return roughGround(x, z);
        }

        @Override
        public int water(int x, int z) {
            return roughWater(x, z);
        }

        @Override
        public int roughGround(int x, int z) {
            int cornerX = Math.floorDiv(x, APART) * APART;
            int cornerZ = Math.floorDiv(z, APART) * APART;
            double dx = (x - cornerX) / (double) APART;
            double dz = (z - cornerZ) / (double) APART;
            return (int) Math.round(Mth.lerp2(dx, dz, column(cornerX, cornerZ)[0], column(cornerX + APART, cornerZ)[0],
                    column(cornerX, cornerZ + APART)[0], column(cornerX + APART, cornerZ + APART)[0]));
        }

        @Override
        public int roughWater(int x, int z) {
            int[] near = column(Math.round(x / (float) APART) * APART, Math.round(z / (float) APART) * APART);
            return near[1] > near[0] ? near[1] : Route.DRY;
        }
    }

    /** Lets the terrain mod cut our roads into the land. */
    public static final class ForTerrain implements Landscape.Roads {
        private static ServerLevel overworld() {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            return server == null ? null : server.overworld();
        }

        @Override
        public boolean isReady() {
            return overworld() != null;
        }

        @Override
        public int[] harbour(int x, int z) {
            ServerLevel level = overworld();
            Spot spot = level == null ? null : of(level).at(new BlockPos(x, 64, z), 300);
            HarbourPlan plan = spot == null ? null : of(level).harbour(spot);
            Shore shore = plan == null ? null : plan.shore();
            return shore == null ? null : new int[]{shore.x(), shore.z(), shore.outX(), shore.outZ()};
        }

        @Override
        public List<Landscape.Way> near(int minX, int minZ, int maxX, int maxZ) {
            ServerLevel level = overworld();
            if (level == null || !VillagersConfig.ROADS.get()) {
                return List.of();
            }
            VillageMap map = of(level);
            Set<Road> found = new LinkedHashSet<>();
            for (int x : new int[]{minX, maxX}) {
                for (int z : new int[]{minZ, maxZ}) {
                    found.addAll(map.roadsNear(new ChunkPos(x >> 4, z >> 4)));
                }
            }
            return found.stream().filter(road -> road.isBuilt() && road.maxX >= minX && road.minX <= maxX && road.maxZ >= minZ && road.minZ <= maxZ).map(Road::way).toList();
        }
    }

    /** What can be found where roads meet. */
    public enum Stop {
        INN(4, Kind.TAVERN, Kind.STABLE, Kind.WELL),
        HAMLET(4, Kind.TAVERN, Kind.WATCHTOWER, Kind.FIELD, Kind.HOUSE),
        FARM(2, Kind.HOUSE, Kind.FIELD, Kind.STABLE, Kind.WELL),
        TRADERS(2, Kind.MARKET, Kind.CART, Kind.CAMP),
        LOOKOUT(2, Kind.WATCHTOWER, Kind.CAMP),
        SMITHY(2, Kind.FORGE, Kind.HOUSE, Kind.WELL),
        WOODCUTTER(2, Kind.HOUSE, Kind.LOG_PILE, Kind.CAMP),
        SHRINE(0, Kind.SHRINE),
        CAMP(2, Kind.CAMP, Kind.CART);

        private static final Stop[] SMALL = {CAMP, SHRINE, WOODCUTTER, LOOKOUT, TRADERS};

        /** How many live there. */
        public final int people;
        private final Kind[] kinds;

        Stop(int people, Kind... kinds) {
            this.people = people;
            this.kinds = kinds;
        }

        /** The building it can't be without. */
        public Kind main() {
            return kinds[0];
        }

        /** The land is a board of large squares, and no square has the same kind as one beside it. So two that are alike are never close. */
        static Stop pick(int x, int z, boolean big) {
            Stop[] kinds = big ? values() : SMALL;
            int squareX = Math.floorDiv(x, 620);
            int squareZ = Math.floorDiv(z, 620);
            return kinds[Math.floorMod(squareX + squareZ * (big ? 3 : 2), kinds.length)];
        }
    }

    /** A stop along a road, and where its buildings are. */
    public record Inn(BlockPos middle, Stop stop, Map<Kind, BlockPos> buildings) {
    }

    /** Whether the land goes down to most sides. */
    private boolean isHigh(int x, int z) {
        int here = land.roughGround(x, z);
        int lower = 0;
        for (int i = 0; i < 8; i++) {
            lower += land.roughGround(x + (int) (Math.cos(i * Math.PI / 4) * 90), z + (int) (Math.sin(i * Math.PI / 4) * 90)) < here - 5 ? 1 : 0;
        }
        return lower >= 5;
    }

    private Inn inn(Road road, int which) {
        long link = link(road.from, road.to);
        return inns.computeIfAbsent(link * 31 + which, key -> {
            int at = road.stops[which];
            BlockPos middle = new BlockPos(road.x[at], 64, road.z[at]);
            RandomSource random = RandomSource.create(key);
            Stop wanted = Stop.pick(middle.getX(), middle.getZ(), which == 0);
            // A tower in a flat field has nothing to look out over.
            Stop stop = wanted == Stop.LOOKOUT && !isHigh(middle.getX(), middle.getZ()) ? Stop.FARM : wanted;
            Map<Kind, BlockPos> places = new EnumMap<>(Kind.class);
            List<BoundingBox> taken = new ArrayList<>(boxes(road, middle, 50));
            joined.getOrDefault(link, List.of()).forEach(other -> taken.addAll(boxes(other, middle, 50)));
            for (Kind kind : stop.kinds) {
                int least = 13;
                BoundingBox found = null;
                for (int i = 0; i < 200; i++) {
                    double turn = random.nextDouble() * Math.PI * 2;
                    double distance = 8 + 24 * Math.min(i / 150.0 + random.nextDouble() * 0.2, 1);
                    int x = middle.getX() + (int) (Math.cos(turn) * distance) - kind.width / 2;
                    int z = middle.getZ() + (int) (Math.sin(turn) * distance) - kind.depth / 2;
                    int low = Integer.MAX_VALUE;
                    int high = Integer.MIN_VALUE;
                    int sum = 0;
                    boolean wet = false;
                    for (int[] corner : new int[][]{{0, 0}, {kind.width, 0}, {0, kind.depth}, {kind.width, kind.depth}}) {
                        int y = land.ground(x + corner[0], z + corner[1]);
                        low = Math.min(low, y);
                        high = Math.max(high, y);
                        sum += y;
                        wet |= land.water(x + corner[0], z + corner[1]) != Route.DRY;
                    }
                    BlockPos origin = new BlockPos(x, Math.round(sum / 4f), z);
                    BoundingBox box = Buildings.box(kind, origin);
                    if (!wet && high - low < least && taken.stream().noneMatch(other -> other.maxX() + 2 >= box.minX() && other.minX() - 2 <= box.maxX() && other.maxZ() + 2 >= box.minZ() && other.minZ() - 3 <= box.maxZ())) {
                        least = high - low;
                        found = box;
                        places.put(kind, origin);
                    }
                }
                if (found != null) {
                    taken.add(found);
                }
            }
            return new Inn(middle, stop, places);
        });
    }

    private List<Inn> inns(ChunkPos chunk) {
        return !VillagersConfig.ROADS.get() ? List.of() : roadsNear(chunk).stream().flatMap(road -> IntStream.range(0, road.stops.length).filter(i -> road.stops[i] >= 0).mapToObj(i -> inn(road, i))).filter(inn -> inn.buildings.containsKey(inn.stop.main())).toList();
    }

    public List<Inn> innsNear(BlockPos pos, int radius) {
        return inns(new ChunkPos(pos)).stream().filter(inn -> Villages.flatDistance(inn.middle, pos) < radius).toList();
    }

    /** Puts up the parts of inns that are in this chunk. */
    public boolean buildInns(WorldGenLevel level, ChunkPos chunk) {
        boolean placed = false;
        BoundingBox part = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ());
        List<Inn> near = inns(chunk);
        for (Inn inn : near) {
            inn.buildings.forEach((kind, origin) -> {
                if (Buildings.box(kind, origin).intersects(part.minX() - Buildings.SLOPE, part.minZ() - Buildings.SLOPE, part.maxX() + Buildings.SLOPE, part.maxZ() + Buildings.SLOPE)) {
                    Buildings.grade(level, part, kind, origin, Buildings.SLOPE);
                }
            });
        }
        for (Inn inn : near) {
            for (Map.Entry<Kind, BlockPos> building : inn.buildings.entrySet()) {
                BoundingBox box = Buildings.box(building.getKey(), building.getValue());
                if (box.intersects(part.minX(), part.minZ() - 1, part.maxX(), part.maxZ())) {
                    Buildings.buildPart(level, part, building.getKey(), building.getValue(), Buildings.Style.of(biome(inn.middle.atY(land.ground(inn.middle.getX(), inn.middle.getZ())))), Rotation.NONE);
                    placed = true;
                }
            }
        }
        return placed;
    }

    private static List<BoundingBox> boxes(Road road, BlockPos middle, int radius) {
        List<BoundingBox> boxes = new ArrayList<>();
        for (int i = 0; i < road.x.length; i += 3) {
            if (Math.abs(road.x[i] - middle.getX()) < radius && Math.abs(road.z[i] - middle.getZ()) < radius) {
                boxes.add(new BoundingBox(road.x[i] - 2, 0, road.z[i] - 2, road.x[i] + 2, 0, road.z[i] + 2));
            }
        }
        return boxes;
    }

    /** Small boxes along the roads here, so nothing is built on top of them. */
    public static List<BoundingBox> roadsThrough(ChunkGenerator generator, BlockPos middle, int radius) {
        ServerLevel level = ForTerrain.overworld();
        if (level == null || level.getChunkSource().getGenerator() != generator || !VillagersConfig.ROADS.get()) {
            return List.of();
        }
        return of(level).roadsNear(new ChunkPos(middle)).stream().filter(Road::isBuilt).flatMap(road -> boxes(road, middle, radius).stream()).toList();
    }

    public static boolean isOverworld(Level level) {
        return level.dimension() == Level.OVERWORLD;
    }
}
