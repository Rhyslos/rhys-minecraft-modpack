package com.rhyslos.villagers.village;

import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.Collection;
import java.util.Locale;

/** Simple stand-in buildings, in the wood or stone that fits the biome. The door always faces south. */
public final class Buildings {
    public enum Kind {
        CHURCH(9, 13, 9, 4, 3), TAVERN(11, 11, 9, 5, 4), FORGE(8, 8, 8, 4, 5), BANK(7, 7, 8, 3, 4), MARKET(11, 6, 5, 5, 3), WATCHTOWER(5, 5, 12, 2, 6),
        GARRISON(9, 9, 8, 4, 5), HOUSE(7, 7, 8, 3, 4), FIELD(9, 9, 2, 4, 4),
        // Only by the roads.
        STABLE(7, 6, 5, 3, 3), WELL(4, 4, 4, 1, 4), CAMP(7, 7, 3, 1, 5), CART(11, 6, 3, 2, 4), LOG_PILE(5, 3, 3, 2, 2), SHRINE(3, 3, 4, 1, 2),
        // Only in a harbour, which puts them up itself.
        PIER, FISH_MARKET, BOATYARD;

        public final int width;
        public final int depth;
        public final int height;
        /** Where its owner works, from the corner. */
        private final BlockPos work;

        Kind() {
            this(0, 0, 0, 0, 0);
        }

        /** Whether this is a part of a harbour. */
        public boolean isByWater() {
            return width == 0;
        }

        Kind(int width, int depth, int height, int workX, int workZ) {
            this.width = width;
            this.depth = depth;
            this.height = height;
            this.work = new BlockPos(workX, 1, workZ);
        }

        public BlockPos workplace(BlockPos origin) {
            return origin.offset(work);
        }

        public BlockPos workplace(BlockPos origin, Rotation turn) {
            return origin.offset(turned(this, turn, work.getX(), work.getY(), work.getZ()));
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("building.rhys_villagers." + id());
        }
    }

    /** @param boat what the boats are made of */
    record Palette(Block planks, Block log, Block stairs, Block slab, Block fence, Block door, Block stone, String boat) {
    }

    private static final Palette WOOD = new Palette(Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_LOG, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_SLAB, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_DOOR, Blocks.SANDSTONE, "jungle");

    /** The wood and stone of a whole village. */
    public enum Style {
        PLAIN(new Palette(Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_FENCE, Blocks.OAK_DOOR, Blocks.COBBLESTONE, "oak")),
        DESERT(new Palette(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_DOOR, Blocks.SANDSTONE, "jungle")),
        SAVANNA(new Palette(Blocks.ACACIA_PLANKS, Blocks.ACACIA_LOG, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_FENCE, Blocks.ACACIA_DOOR, Blocks.TERRACOTTA, "acacia")),
        COLD(new Palette(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_DOOR, Blocks.COBBLESTONE, "spruce"));

        private final Palette palette;

        /** In a harbour everything is wood, also where there are no trees. */
        Palette palette() {
            return this == DESERT ? WOOD : palette;
        }

        public Block fence() {
            return palette.fence;
        }

        Style(Palette palette) {
            this.palette = palette;
        }

        public static Style of(Holder<Biome> biome) {
            if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS)) {
                return DESERT;
            }
            if (biome.is(BiomeTags.IS_SAVANNA)) {
                return SAVANNA;
            }
            return biome.is(BiomeTags.IS_TAIGA) || biome.value().coldEnoughToSnow(BlockPos.ZERO.above(64)) ? COLD : PLAIN;
        }
    }

    /** No checks of what the neighbours think, for beds and doors that come in two halves. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final WorldGenLevel level;
    /** While the world is being made, only this part of it can be changed. Otherwise null. */
    private final BoundingBox part;
    private final BlockPos origin;
    private final Palette palette;
    private final Kind kind;
    private final Rotation turn;

    private Buildings(WorldGenLevel level, BoundingBox part, BlockPos origin, Kind kind, Style style, Rotation turn) {
        this.turn = turn;
        this.level = level;
        this.part = part;
        this.origin = origin;
        this.kind = kind;
        this.palette = style.palette;
    }

    public static BoundingBox box(Kind kind, BlockPos origin) {
        return new BoundingBox(origin.getX(), origin.getY() - 1, origin.getZ(), origin.getX() + kind.width - 1, origin.getY() + kind.height, origin.getZ() + kind.depth - 1);
    }

    public static BoundingBox box(Kind kind, BlockPos origin, Rotation turn) {
        boolean sideways = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
        return new BoundingBox(origin.getX(), origin.getY() - 1, origin.getZ(), origin.getX() + (sideways ? kind.depth : kind.width) - 1, origin.getY() + kind.height, origin.getZ() + (sideways ? kind.width : kind.depth) - 1);
    }

    // Finding room

    /** An open, fairly flat piece of natural ground near the middle, or null. */
    public static BlockPos findSpot(ServerLevel level, Kind kind, BlockPos center, int nearest, int farthest, Collection<BoundingBox> taken) {
        // Even ground close by if there is any, or else whatever can be levelled a bit further out.
        BlockPos spot = search(level, kind, center, nearest, farthest, 3, taken);
        return spot != null ? spot : search(level, kind, center, nearest, farthest + 24, 7, taken);
    }

    private static BlockPos search(ServerLevel level, Kind kind, BlockPos center, int nearest, int farthest, int uneven, Collection<BoundingBox> taken) {
        RandomSource random = RandomSource.create(center.asLong() + kind.ordinal() * 31L + taken.size());
        for (int i = 0; i < 500; i++) {
            double turn = random.nextDouble() * Math.PI * 2;
            // Starts close and slowly looks further away.
            double distance = nearest + (farthest - nearest) * Math.min(i / 400.0 + random.nextDouble() * 0.2, 1);
            BlockPos corner = center.offset((int) (Math.cos(turn) * distance) - kind.width / 2, 0, (int) (Math.sin(turn) * distance) - kind.depth / 2);
            BlockPos spot = level(level, kind, corner, uneven);
            if (spot != null && taken.stream().noneMatch(box -> box.inflatedBy(3).intersects(box(kind, spot)))) {
                return spot;
            }
        }
        return null;
    }

    private static BlockPos level(ServerLevel level, Kind kind, BlockPos corner, int uneven) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        long sum = 0;
        for (int x = -1; x <= kind.width; x++) {
            for (int z = -1; z <= kind.depth; z++) {
                BlockPos column = corner.offset(x, 0, z);
                if (!level.isLoaded(column)) {
                    return null;
                }
                int ground = underTrees(level, column);
                BlockState state = level.getBlockState(column.atY(ground));
                if (!isNatural(state)) {
                    return null;
                }
                low = Math.min(low, ground);
                high = Math.max(high, ground);
                sum += ground;
            }
        }
        return high - low > uneven ? null : corner.atY((int) (sum / ((kind.width + 2L) * (kind.depth + 2L))));
    }

    /** The ground, looking through a tree if one is standing there. */
    private static int underTrees(ServerLevel level, BlockPos column) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
        if (!level.getBlockState(column.atY(top)).is(BlockTags.LOGS) || !level.getBlockState(column.atY(top + 1)).is(BlockTags.LEAVES)) {
            return top;
        }
        int ground = top;
        while (level.getBlockState(column.atY(ground)).is(BlockTags.LOGS) || level.getBlockState(column.atY(ground)).is(BlockTags.LEAVES) || level.getBlockState(column.atY(ground)).isAir()) {
            ground--;
        }
        return ground;
    }

    /** Ground nobody has built on. Paths and fields count as built. */
    public static boolean isNatural(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.GRAVEL) || state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    // Building

    /** Puts up the building and returns the spot inside where its owner works. */
    public static BlockPos build(ServerLevel level, Kind kind, BlockPos origin) {
        return build(level, kind, origin, origin);
    }

    /** @param village decides the style, so every building in a village matches */
    public static BlockPos build(ServerLevel level, Kind kind, BlockPos origin, BlockPos village) {
        grade(level, null, kind, origin, 3);
        new Buildings(level, null, origin, kind, Style.of(level.getBiome(village)), Rotation.NONE).build();
        // Anyone who stood where the walls are now steps inside.
        BlockPos inside = kind.workplace(origin);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.of(box(kind, origin)))) {
            entity.teleportTo(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
        }
        return inside;
    }

    /** Puts up the part of a building that's in the piece of land being made. Called again for the other parts. */
    public static void buildPart(WorldGenLevel level, BoundingBox part, Kind kind, BlockPos origin, Style style, Rotation turn) {
        new Buildings(level, part, origin, kind, style, turn).build();
    }

    /** Blocks around a building where the ground is made to fit it. */
    public static final int SLOPE = 5;

    /**
     * Banks the earth up or digs it away around a building, so it never stands on a pillar or in a hole.
     * Right outside the walls it's level with the floor, and from there it goes at most one block up or down for every step.
     */
    public static void grade(WorldGenLevel level, BoundingBox part, Kind kind, BlockPos origin, int reach) {
        for (int x = -reach; x < kind.width + reach; x++) {
            for (int z = -reach; z < kind.depth + reach; z++) {
                int out = Math.max(Math.max(-x, x - kind.width + 1), Math.max(-z, z - kind.depth + 1));
                BlockPos column = origin.offset(x, 0, z);
                if (out < 1 || part != null && !part.isInside(column)) {
                    continue;
                }
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) - 1;
                int wanted = Math.clamp(ground, origin.getY() - (out - 1), origin.getY() + (out - 1));
                BlockState top = level.getBlockState(column.atY(ground));
                BlockState above = level.getBlockState(column.atY(ground + 1));
                // Roads, other buildings, trees and water stay the way they are.
                if (wanted == ground || Math.abs(wanted - ground) > 9 || !isNatural(top) || !above.getFluidState().isEmpty() || !above.isAir() && !above.canBeReplaced()) {
                    continue;
                }
                for (int y = ground; y < wanted; y++) {
                    level.setBlock(column.atY(y), top.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : top, Block.UPDATE_CLIENTS);
                }
                for (int y = Math.max(ground, wanted) + 2; y > wanted; y--) {
                    level.setBlock(column.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(column.atY(wanted), top, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A spot in the building, counted from its corner as if the door faced south. */
    private BlockPos at(int x, int y, int z) {
        return origin.offset(turned(kind, turn, x, y, z));
    }

    private static BlockPos turned(Kind kind, Rotation turn, int x, int y, int z) {
        return switch (turn) {
            case NONE -> new BlockPos(x, y, z);
            case CLOCKWISE_90 -> new BlockPos(kind.depth - 1 - z, y, x);
            case CLOCKWISE_180 -> new BlockPos(kind.width - 1 - x, y, kind.depth - 1 - z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(z, y, kind.width - 1 - x);
        };
    }

    /** How a building has to be turned for its door to face this way. */
    public static Rotation turnTo(Direction door) {
        return switch (door) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private void put(BlockPos pos, BlockState unturned, int flags) {
        BlockState state = unturned.rotate(turn);
        if (part == null) {
            level.setBlock(pos, state, flags);
        } else if (part.isInside(pos)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof CrossCollisionBlock) {
                // Fences and windows join up with what's beside them when the land is done.
                level.getChunk(pos).markPosForPostprocessing(pos);
            }
        }
    }

    private void set(int x, int y, int z, BlockState state) {
        put(at(x, y, z), state, Block.UPDATE_ALL);
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private void build() {
        // Level the ground: earth below, air above.
        for (int x = 0; x < kind.width; x++) {
            for (int z = 0; z < kind.depth; z++) {
                for (int y = -1; y > (part == null ? -6 : -14) && !level.getBlockState(at(x, y, z)).isCollisionShapeFullBlock(level, at(x, y, z)); y--) {
                    set(x, y, z, Blocks.DIRT);
                }
                for (int y = 1; y <= kind.height + 2; y++) {
                    if (!level.getBlockState(at(x, y, z)).isAir()) {
                        put(at(x, y, z), Blocks.AIR.defaultBlockState(), QUIETLY);
                    }
                }
                // The rest of any trees that stood here. Leaves without a trunk fall off by themselves.
                for (int y = kind.height + 3; y < 32; y++) {
                    if (level.getBlockState(at(x, y, z)).is(BlockTags.LOGS)) {
                        put(at(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        switch (kind) {
            case CHURCH -> church();
            case TAVERN -> tavern();
            case FORGE -> forge();
            case BANK -> bank();
            case MARKET -> market();
            case WATCHTOWER -> watchtower();
            case GARRISON -> garrison();
            case HOUSE -> home();
            case FIELD -> field();
            case STABLE -> stable();
            case WELL -> well();
            case CAMP -> camp();
            case CART -> cart();
            case LOG_PILE -> logPile();
            case SHRINE -> shrine();
            default -> {
            }
        }
    }

    /** Floor, walls, windows, door and a pointed roof. */
    private void house(int wallHeight, Block walls) {
        int w = kind.width;
        int d = kind.depth;
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                boolean edgeX = x == 0 || x == w - 1;
                boolean edgeZ = z == 0 || z == d - 1;
                set(x, 0, z, edgeX || edgeZ ? palette.stone : palette.planks);
                for (int y = 1; y <= wallHeight && (edgeX || edgeZ); y++) {
                    boolean window = y == 2 && !(edgeX && edgeZ) && (edgeX ? z % 3 == 2 && z < d - 1 : x % 3 == 2 && x < w - 1 && Math.abs(x - w / 2) > 1);
                    set(x, y, z, edgeX && edgeZ ? palette.log : window ? Blocks.GLASS_PANE : walls);
                }
            }
        }
        for (int i = 0; i <= w / 2; i++) {
            int y = wallHeight + 1 + i;
            for (int z = 0; z < d; z++) {
                int right = w - 1 - i;
                if (i < right) {
                    set(i, y, z, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                    set(right, y, z, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                } else if (i == right) {
                    set(i, y, z, palette.planks);
                }
                if (z == 0 || z == d - 1) {
                    for (int x = i + 1; x < right; x++) {
                        set(x, y, z, walls);
                    }
                }
            }
        }
        door(w / 2, d - 1);
        for (int z : new int[]{1, d - 2}) {
            set(1, 3, z, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
            set(w - 2, 3, z, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST));
        }
        sign(w / 2 + 1, 2, d);
    }

    private void door(int x, int z) {
        BlockState door = palette.door.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        put(at(x, 1, z), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), QUIETLY);
        put(at(x, 2, z), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), QUIETLY);
        // A step to stand on outside, whatever the ground is like there.
        BlockPos step = at(x, 0, z + 1);
        if (isNatural(level.getBlockState(step)) || level.getBlockState(step).canBeReplaced()) {
            put(step, Blocks.DIRT_PATH.defaultBlockState(), QUIETLY);
            for (int y = 1; y < 3; y++) {
                put(step.above(y), Blocks.AIR.defaultBlockState(), QUIETLY);
            }
        }
    }

    private void sign(int x, int y, int z) {
        BlockPos pos = at(x, y, z);
        if (part != null && !part.isInside(pos) || !level.getBlockState(pos).canBeReplaced()) {
            return;
        }
        put(pos, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            // Like reading it from a file, because a sign in land that's being made can't tell anyone it has changed.
            ListTag messages = new ListTag();
            for (Component line : new Component[]{Component.empty(), kind.title(), Component.empty(), Component.empty()}) {
                messages.add(StringTag.valueOf(Component.Serializer.toJson(line, level.registryAccess())));
            }
            CompoundTag front = new CompoundTag();
            front.put("messages", messages);
            CompoundTag tag = new CompoundTag();
            tag.put("front_text", front);
            sign.loadWithComponents(tag, level.registryAccess());
        }
    }

    /** @param head where the pillow is; the foot points south */
    private void bed(int x, int z) {
        BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        put(at(x, 1, z + 1), bed.setValue(BedBlock.PART, BedPart.FOOT), QUIETLY);
        put(at(x, 1, z), bed.setValue(BedBlock.PART, BedPart.HEAD), QUIETLY);
    }

    private void lantern(int x, int y, int z) {
        set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    /** A block from another of Rhy's mods if it's installed, turned towards the south. */
    private void station(int x, int z, String mod, String name, Block otherwise) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(mod, name));
        BlockState state = (block == Blocks.AIR ? otherwise : block).defaultBlockState();
        set(x, 1, z, state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH) : state);
    }

    private void church() {
        house(5, palette.stone);
        for (int z = 5; z <= 10; z += 2) {
            for (int x : new int[]{2, 3, 5, 6}) {
                set(x, 1, z, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            }
        }
        for (int x = 3; x <= 5; x++) {
            set(x, 1, 1, Blocks.POLISHED_ANDESITE);
        }
        lantern(3, 2, 1);
        lantern(5, 2, 1);
        set(1, 1, 2, Blocks.BREWING_STAND);
        set(4, 1, 0, Blocks.YELLOW_STAINED_GLASS);
        for (int y = 2; y <= 5; y++) {
            set(4, y, 0, Blocks.YELLOW_STAINED_GLASS);
        }
        // The bell that calls everyone in, on a post in front.
        set(kind.width - 2, 1, kind.depth - 3, Blocks.BELL);
    }

    private void tavern() {
        house(4, palette.planks);
        for (int x : new int[]{1, 3, 7, 9}) {
            bed(x, 1);
        }
        for (int x : new int[]{2, 8}) {
            for (int z : new int[]{5, 8}) {
                set(x, 1, z, palette.fence);
                set(x, 2, z, Blocks.BROWN_CARPET);
                set(x - 1, 1, z, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                set(x + 1, 1, z, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            }
        }
        station(5, 1, RhyMods.FARMING, "cooking_oven", Blocks.SMOKER);
        station(6, 1, RhyMods.FARMING, "brewing_barrel", Blocks.BARREL);
        set(4, 1, 1, Blocks.BARREL);
        lantern(4, 2, 1);
    }

    private void forge() {
        house(4, palette.stone);
        station(2, 1, RhyMods.BLACKSMITHING, "brick_forge", Blocks.BLAST_FURNACE);
        station(3, 1, RhyMods.BLACKSMITHING, "bellows", Blocks.SMITHING_TABLE);
        station(5, 1, RhyMods.BLACKSMITHING, "crude_furnace", Blocks.FURNACE);
        set(4, 1, 3, Blocks.ANVIL);
        set(1, 1, 3, Blocks.CAULDRON);
    }

    private void bank() {
        house(4, Blocks.STONE_BRICKS);
        for (int x = 1; x <= 5; x++) {
            set(x, 1, 3, x == 5 ? palette.slab : palette.planks);
        }
        set(2, 1, 1, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        lantern(1, 2, 3);
    }

    /** An open stall that three jobs share. */
    private void market() {
        for (int x = 0; x < kind.width; x++) {
            for (int z = 0; z < kind.depth; z++) {
                set(x, 0, z, Blocks.DIRT_PATH);
                boolean post = (x == 0 || x == 5 || x == kind.width - 1) && (z == 0 || z == kind.depth - 1);
                for (int y = 1; y <= 3 && post; y++) {
                    set(x, y, z, palette.fence);
                }
                set(x, 4, z, x % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.YELLOW_WOOL);
            }
        }
        set(2, 1, 1, Blocks.CARTOGRAPHY_TABLE);
        set(4, 1, 1, Blocks.BARREL);
        set(6, 1, 1, Blocks.BARREL);
        set(8, 1, 1, Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        lantern(4, 2, 1);
        lantern(6, 2, 1);
    }

    private void watchtower() {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                boolean corner = (x == 0 || x == 4) && (z == 0 || z == 4);
                set(x, 0, z, palette.stone);
                for (int y = 1; y <= 8 && edge; y++) {
                    set(x, y, z, corner ? palette.log : y == 5 && (x == 2 || z == 2) ? Blocks.AIR : palette.stone);
                }
                if (!(x == 2 && z == 1)) {
                    set(x, 9, z, palette.planks);
                }
                if (edge) {
                    set(x, 10, z, palette.fence);
                }
            }
        }
        for (int y = 1; y <= 9; y++) {
            set(2, y, 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        set(0, 11, 0, Blocks.TORCH);
        set(4, 11, 4, Blocks.TORCH);
        door(2, 4);
        sign(3, 2, 5);
    }

    private void garrison() {
        house(4, palette.stone);
        for (int x : new int[]{1, 3, 5, 7}) {
            bed(x, 1);
        }
        set(1, 1, 6, Blocks.TARGET);
        set(7, 1, 6, Blocks.GRINDSTONE);
    }

    private void home() {
        house(3, palette.planks);
        bed(1, 1);
        bed(5, 1);
        set(3, 1, 1, Blocks.BARREL);
        lantern(3, 2, 1);
    }

    private void field() {
        RandomSource random = RandomSource.create(origin.asLong());
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                if (x == 0 || x == 8 || z == 0 || z == 8) {
                    set(x, 0, z, palette.log);
                } else if (x == 4) {
                    set(x, 0, z, Blocks.DIRT_PATH);
                } else {
                    set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
                    CropBlock crop = (CropBlock) (z < 4 ? Blocks.WHEAT : x < 4 ? Blocks.POTATOES : Blocks.CARROTS);
                    set(x, 1, z, crop.getStateForAge(random.nextInt(crop.getMaxAge() + 1)));
                }
            }
        }
    }

    /** Three walls and a roof, with hay and something to drink. */
    private void stable() {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 6; z++) {
                boolean post = x % 3 == 0 && (z == 0 || z == 5);
                set(x, 0, z, (x + z) % 4 == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH);
                for (int y = 1; y <= 3; y++) {
                    if (post) {
                        set(x, y, z, palette.log);
                    } else if (z == 0 || (x == 0 || x == 6) && y < 3) {
                        set(x, y, z, y == 3 ? palette.fence : palette.planks);
                    }
                }
                set(x, 4, z, palette.slab);
            }
        }
        set(1, 1, 1, Blocks.HAY_BLOCK);
        set(2, 1, 1, Blocks.HAY_BLOCK);
        set(1, 2, 1, Blocks.HAY_BLOCK);
        set(5, 1, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        set(4, 1, 1, Blocks.BARREL);
        for (int x : new int[]{1, 5}) {
            set(x, 1, 5, palette.fence);
        }
        set(3, 3, 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void well() {
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                boolean edge = x == 0 || x == 3 || z == 0 || z == 3;
                boolean corner = (x == 0 || x == 3) && (z == 0 || z == 3);
                for (int y = -2; y <= 1; y++) {
                    set(x, y, z, edge || y == -2 ? palette.stone : y == 1 ? Blocks.AIR : Blocks.WATER);
                }
                for (int y = 2; y <= 3 && corner; y++) {
                    set(x, y, z, palette.fence);
                }
                set(x, 4, z, palette.slab);
            }
        }
    }

    /** Trampled ground where there's a dip, for the ones without a floor. */
    private void earth() {
        for (int x = 0; x < kind.width; x++) {
            for (int z = 0; z < kind.depth; z++) {
                BlockPos pos = at(x, 0, z);
                if (!level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
                    set(x, 0, z, Blocks.COARSE_DIRT);
                }
            }
        }
    }

    /** Where the fire is in a camp. */
    public static BlockPos campfire(BlockPos origin) {
        return origin.offset(3, 1, 5);
    }

    /** A tent, a fire and a log to sit on. */
    private void camp() {
        earth();
        Block cloth = origin.hashCode() % 2 == 0 ? Blocks.BROWN_WOOL : Blocks.WHITE_WOOL;
        for (int z = 0; z < 3; z++) {
            for (int x = 1; x <= 5; x++) {
                set(x, 3 - Math.abs(x - 3), z, cloth);
            }
            set(3, 1, z, z == 0 ? Blocks.HAY_BLOCK : Blocks.BROWN_CARPET);
        }
        set(3, 1, 5, Blocks.CAMPFIRE);
        for (int z : new int[]{4, 5}) {
            set(5, 1, z, palette.log.defaultBlockState().trySetValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        }
        set(0, 1, 3, Blocks.BARREL);
    }

    /** Someone's wagon, with the goods still on it. */
    /** A wagon to be drawn by a mule, which is tied to a post beside it. Designed by Rhyslos. The front is to the east. */
    private void cart() {
        earth();
        for (int z = 1; z <= 2; z++) {
            for (int x = 2; x <= 6; x++) {
                set(x, 1, z, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP));
            }
            set(4, 2, z, Blocks.HAY_BLOCK);
            // The driver's seat, and the shafts the mule stands between.
            set(5, 2, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            for (int x = 7; x <= 8; x++) {
                set(x, 1, z, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            }
        }
        for (int z : new int[]{0, 3}) {
            Direction out = z == 0 ? Direction.NORTH : Direction.SOUTH;
            for (int x = 2; x <= 4; x++) {
                set(x, 2, z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true).setValue(BlockStateProperties.HORIZONTAL_FACING, out));
            }
            // Wheels, and the sides of the seat.
            for (int x : new int[]{2, 5}) {
                set(x, 1, z, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true).setValue(BlockStateProperties.HORIZONTAL_FACING, out));
            }
            set(5, 2, z, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out));
        }
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        set(3, 2, 1, barrel);
        set(0, 1, 2, barrel);
        set(0, 2, 2, Blocks.LANTERN);
        set(10, 1, 4, Blocks.SPRUCE_FENCE);
        mule(at(8, 1, 4), at(10, 1, 4));
    }

    private void mule(BlockPos pos, BlockPos post) {
        if (part != null && !part.isInside(pos)) {
            return;
        }
        Mule mule = EntityType.MULE.create(level.getLevel());
        if (mule == null) {
            return;
        }
        mule.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 90, 0);
        mule.setTamed(true);
        mule.setPersistenceRequired();
        // The knot on the post can't be made before the land is done, so the mule remembers where it's tied, like after a save.
        CompoundTag saved = mule.saveWithoutId(new CompoundTag());
        saved.put("leash", NbtUtils.writeBlockPos(post));
        mule.load(saved);
        level.addFreshEntity(mule);
    }

    private void logPile() {
        earth();
        for (int x = 0; x < 5; x++) {
            BlockState lying = palette.log.defaultBlockState().trySetValue(BlockStateProperties.AXIS, Direction.Axis.X);
            set(x, 1, 0, lying);
            set(x, 1, 1, lying);
            set(x, 2, 0, lying);
        }
        // A chopping block.
        set(4, 1, 2, palette.log);
    }

    /** A small roof over a light that someone keeps burning. */
    private void shrine() {
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                set(x, 0, z, palette.stone);
            }
            set(x, 3, 0, palette.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            set(x, 3, 1, palette.slab);
        }
        for (int y = 1; y <= 2; y++) {
            set(0, y, 0, palette.log);
            set(2, y, 0, palette.log);
        }
        set(1, 1, 0, Blocks.CHISELED_STONE_BRICKS);
        lantern(1, 2, 0);
        set(0, 1, 2, Blocks.POTTED_POPPY);
        set(2, 1, 2, Blocks.POTTED_OXEYE_DAISY);
    }

    // Empty workplaces

    /** Cobwebs where nobody works any more, and away with them when someone does. */
    public static void setDusty(ServerLevel level, BoundingBox box, boolean dusty) {
        RandomSource random = level.random;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX() + 1, box.minY() + 2, box.minZ() + 1, box.maxX() - 1, box.minY() + 5, box.maxZ() - 1)) {
            BlockState state = level.getBlockState(pos);
            boolean corner = pos.getX() == box.minX() + 1 || pos.getX() == box.maxX() - 1;
            if (dusty && state.isAir() && corner && random.nextInt(4) == 0) {
                level.setBlock(pos.immutable(), Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (!dusty && state.is(Blocks.COBWEB)) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
