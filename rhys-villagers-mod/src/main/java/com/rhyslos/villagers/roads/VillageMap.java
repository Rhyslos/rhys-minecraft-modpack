package com.rhyslos.villagers.roads;

import net.minecraft.Util;
import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.villagers.VillagersConfig;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.village.Buildings;
import com.rhyslos.villagers.village.Buildings.Kind;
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
import java.util.HashSet;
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
     * @param stop the point where there's room for a small stop on the way, or -1
     */
    public record Road(Spot from, Spot to, int[] x, int[] z, float[] y, boolean[] open, boolean main, int stop, int minX, int minZ, int maxX, int maxZ) {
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

        /** Where there's room for a small stop on the way, or null. */
        public BlockPos crossroads() {
            return stop < 0 ? null : new BlockPos(x[stop], 64, z[stop]);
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
    private final Map<Long, Inn> inns = new ConcurrentHashMap<>();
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
            int size = placement.spacing() * 16;
            int minX = region(chunk.x) * size;
            int minZ = region(chunk.z) * size;
            Set<Road> found = new LinkedHashSet<>();
            for (Spot spot : around(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 2)) {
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

    /** Every village's shortest road is a main road. The others can join those, which makes real crossroads. */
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
            // One at a time, so nobody does the same long search twice.
            synchronized (drawn) {
                road = drawn.get(key);
                if (road == null) {
                    road = draw(from, to);
                    drawn.put(key, road);
                }
            }
        }
        return road;
    }

    private Road draw(Spot from, Spot to) {
        List<Route.Line> joins = new ArrayList<>();
        Set<Long> easy = new HashSet<>();
        boolean main = isMain(from, to);
        if (!main) {
            for (Spot end : List.of(from, to)) {
                // Main roads never ask about other roads, so this can't go in circles.
                if (!neighbours(end).isEmpty()) {
                    Road other = road(end, neighbours(end).getFirst());
                    if (other.isBuilt()) {
                        joins.add(new Route.Line(other.x, other.z, other.y, other.open));
                        for (int i = 0; i < other.x.length; i++) {
                            easy.add(Route.square(other.x[i], other.z[i]));
                        }
                    }
                }
            }
        }
        BlockPos a = from.center();
        BlockPos b = to.center();
        Route route = new Route(land);
        Route.Line line = route.draw(route.search(a.getX(), a.getZ(), b.getX(), b.getZ(), easy), joins);
        int[] x = line.x();
        int[] z = line.z();
        // Water that's too wide for a bridge. Half a road is worse than none.
        boolean whole = true;
        for (int i = START; i < x.length - START; i++) {
            whole &= line.open()[i];
        }
        boolean[] open = new boolean[x.length];
        Arrays.fill(open, whole);
        return new Road(from, to, x, z, line.y(), open, main, whole ? stop(from, to, x, z) : -1,
                Arrays.stream(x).min().orElse(0), Arrays.stream(z).min().orElse(0), Arrays.stream(x).max().orElse(0), Arrays.stream(z).max().orElse(0));
    }

    /** The flattest dry place near the middle, for the longer roads that have a stop on the way. Otherwise -1. */
    private int stop(Spot from, Spot to, int[] x, int[] z) {
        if (x.length <= 380 || Math.floorMod(from.hash ^ to.hash, 5L) >= 2) {
            return -1;
        }
        int best = -1;
        int least = 14;
        for (int i = x.length / 3; i < x.length * 2 / 3; i += 8) {
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            boolean wet = false;
            for (int dx = -20; dx <= 20; dx += 10) {
                for (int dz = -20; dz <= 20; dz += 10) {
                    int y = land.ground(x[i] + dx, z[i] + dz);
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                    wet |= land.water(x[i] + dx, z[i] + dz) != Route.DRY;
                }
            }
            if (!wet && high - low < least) {
                least = high - low;
                best = i;
            }
        }
        return best;
    }

    /** Works out the roads around here in the background, long before anyone reaches them. */
    public void prepare(ChunkPos chunk) {
        if (placement != null && VillagersConfig.ROADS.get() && prepared.add(ChunkPos.asLong(region(chunk.x), region(chunk.z)))) {
            Util.backgroundExecutor().execute(() -> {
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

    /** A stop along a road, and where its buildings are. */
    public record Inn(BlockPos middle, Map<Kind, BlockPos> buildings) {
    }

    private Inn inn(Road road) {
        return inns.computeIfAbsent(link(road.from, road.to), key -> {
            BlockPos middle = road.crossroads();
            RandomSource random = RandomSource.create(key);
            Map<Kind, BlockPos> places = new EnumMap<>(Kind.class);
            List<BoundingBox> taken = new ArrayList<>(boxes(road, middle, 50));
            for (Kind kind : new Kind[]{Kind.TAVERN, Kind.WATCHTOWER, Kind.FIELD, Kind.HOUSE}) {
                int least = 7;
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
            return new Inn(middle, places);
        });
    }

    private List<Inn> inns(ChunkPos chunk) {
        // Without a tavern it isn't an inn.
        return !VillagersConfig.ROADS.get() ? List.of() : roadsNear(chunk).stream().filter(road -> road.stop >= 0).map(this::inn).filter(inn -> inn.buildings.containsKey(Kind.TAVERN)).toList();
    }

    public List<Inn> innsNear(BlockPos pos, int radius) {
        return inns(new ChunkPos(pos)).stream().filter(inn -> Villages.flatDistance(inn.middle, pos) < radius).toList();
    }

    /** Puts up the parts of inns that are in this chunk. */
    public boolean buildInns(WorldGenLevel level, ChunkPos chunk) {
        boolean placed = false;
        BoundingBox part = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ());
        for (Inn inn : inns(chunk)) {
            for (Map.Entry<Kind, BlockPos> building : inn.buildings.entrySet()) {
                BoundingBox box = Buildings.box(building.getKey(), building.getValue());
                if (box.intersects(part.minX(), part.minZ() - 1, part.maxX(), part.maxZ())) {
                    Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(inn.middle.getX()), QuartPos.fromBlock(land.ground(inn.middle.getX(), inn.middle.getZ())), QuartPos.fromBlock(inn.middle.getZ()), state.sampler());
                    Buildings.buildPart(level, part, building.getKey(), building.getValue(), Buildings.Style.of(biome));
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
