package com.rhyslos.villagers.village;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.villagers.roads.HarbourPlan;
import com.rhyslos.villagers.roads.HarbourPlan.Part;
import com.rhyslos.villagers.roads.HarbourPlan.Type;
import com.rhyslos.villagers.roads.Shore;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Buildings.Palette;
import com.rhyslos.villagers.village.Buildings.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.AquaticFeatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.ArrayList;
import java.util.List;

/**
 * Puts up the harbour of a village, one chunk at a time: a quay that follows the shore, piers, houses on stilts, a fish market, a boatyard and a lighthouse.
 * HarbourPlan decides where everything goes.
 * Everything stands on posts, and the land and the sea floor stay the way they are. Out at sea there's a garden of coral around it.
 * Places are given as blocks along the shore and blocks out from it, whichever way the water is.
 */
public final class Harbour {
    /** The floor everywhere, one block above the water. */
    private static final int DECK = Shore.WATER + 1;
    /** The garden of corals goes this far along the shore to each side, and this far out. */
    private static final int REEF_HALF = 80;
    private static final int REEF_OUT = 84;
    private static final Block[] CORALS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL,
            Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};

    private final WorldGenLevel level;
    private final BoundingBox part;
    private final HarbourPlan plan;
    private final Shore shore;
    private final Palette palette;
    /** Away from the land, back to it, and the two ways along the shore. */
    private final Direction out;
    private final Direction in;
    private final Direction along;
    private final Direction back;
    private final int luck;

    private Harbour(WorldGenLevel level, BoundingBox part, HarbourPlan plan, Style style) {
        this.level = level;
        this.part = part;
        this.plan = plan;
        shore = plan.shore();
        palette = style.palette();
        out = Direction.fromDelta(shore.outX(), 0, shore.outZ());
        in = out.getOpposite();
        along = out.getClockWise();
        back = along.getOpposite();
        luck = Math.floorMod((int) (Mth.getSeed(shore.x(), 3, shore.z()) >> 16), 1000);
    }

    // Where things are

    private static BlockPos at(Shore shore, int along, int y, int out) {
        return new BlockPos(shore.worldX(along, out), y, shore.worldZ(along, out));
    }

    private static BoundingBox box(Shore shore, int fromAlong, int fromOut, int toAlong, int toOut) {
        return BoundingBox.fromCorners(at(shore, fromAlong, DECK, fromOut), at(shore, toAlong, DECK + 12, toOut));
    }

    /** Everything above the water and the buildings along the quay, so nobody else builds there. */
    public static BoundingBox room(HarbourPlan plan) {
        int least = 99;
        int most = -99;
        for (int along = plan.from(); along <= plan.to(); along++) {
            least = Math.min(least, plan.edgeAt(along));
            most = Math.max(most, plan.edgeAt(along) + HarbourPlan.QUAY);
        }
        for (Part part : plan.parts()) {
            least = Math.min(least, part.out());
            most = Math.max(most, part.out() + part.type().deep);
        }
        return box(plan.shore(), plan.from(), least, plan.to(), most);
    }

    /** Where the one with this job stands. */
    public static BlockPos workplace(HarbourPlan plan, Kind kind) {
        Part part = part(plan, kind);
        return switch (kind) {
            case PIER -> at(plan.shore(), part.along() + 9, DECK + 1, part.out() + part.type().deep - 2);
            case FISH_MARKET -> at(plan.shore(), part.along() + 4, DECK + 1, part.out() + 2);
            default -> at(plan.shore(), part.along() + 1, DECK + 1, part.out() + 3);
        };
    }

    public static BoundingBox building(HarbourPlan plan, Kind kind) {
        Part part = part(plan, kind);
        return box(plan.shore(), part.along(), part.out(), part.along() + part.type().wide - 1, part.out() + part.type().deep - 1);
    }

    private static Part part(HarbourPlan plan, Kind kind) {
        return plan.find(kind == Kind.PIER ? Type.PIER : kind == Kind.FISH_MARKET ? Type.FISH_MARKET : Type.BOATYARD);
    }

    /** Whether this harbour has such a place. A short one may not have room for a market. */
    public static boolean has(HarbourPlan plan, Kind kind) {
        return kind.isByWater() && part(plan, kind) != null;
    }

    /** The tavern and the houses on land. They're a part of the village like its other buildings, with the door to the quay. */
    public static List<BuildingPiece> buildings(HarbourPlan plan, Style style) {
        List<BuildingPiece> pieces = new ArrayList<>();
        Direction out = Direction.fromDelta(plan.shore().outX(), 0, plan.shore().outZ());
        for (Part part : plan.parts()) {
            Kind kind = part.type() == Type.TAVERN || part.type() == Type.SEA_TAVERN ? Kind.TAVERN : part.type() == Type.HOUSE ? Kind.HOUSE : null;
            if (kind != null) {
                BlockPos one = at(plan.shore(), part.along(), part.y(), part.out());
                BlockPos other = at(plan.shore(), part.along() + part.type().wide - 1, part.y(), part.out() + part.type().deep - 1);
                // Over the water the quay is behind it.
                pieces.add(new BuildingPiece(kind, new BlockPos(Math.min(one.getX(), other.getX()), part.y(), Math.min(one.getZ(), other.getZ())), style,
                        Buildings.turnTo(part.type() == Type.SEA_TAVERN ? out.getOpposite() : out)));
            }
        }
        return pieces;
    }

    /** Whether the land here was made with the harbour in it. Worlds from before there were harbours don't have them. */
    public static boolean isBuilt(LevelReader level, HarbourPlan plan) {
        return level.getBlockState(at(plan.shore(), 0, DECK, plan.edgeAt(0) + HarbourPlan.QUAY)).is(BlockTags.PLANKS);
    }

    public static boolean isSea(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_OCEAN);
    }

    /** Far enough out that the beach doesn't count. */
    public static BlockPos openWater(Shore shore) {
        return at(shore, 0, Shore.WATER, Shore.PIER + 12);
    }

    /** The floor of quays and piers, and of everything that stands on posts. */
    private boolean isDeck(int along, int out) {
        // The street goes on over the beach until the ground is high enough.
        return plan.isQuay(along, out) || Math.abs(along) <= 1 && out > plan.edgeAt(0) - 12 && out <= plan.edgeAt(along) || isCovered(along, out) || isBetween(along, out);
    }

    /** What lies between the quay and something outside it, where the shore bends away. */
    private boolean isBetween(int along, int out) {
        for (Part part : plan.parts()) {
            if (part.type().overWater && along >= part.along() && along < part.along() + part.type().wide && out < part.out() && out > plan.edgeAt(along) + HarbourPlan.QUAY) {
                return part.type() != Type.PIER && part.type() != Type.JETTY || Math.abs(along - walk(part)) <= 1;
            }
        }
        return false;
    }

    /** The middle of the walkway on a pier. */
    private static int walk(Part part) {
        return part.along() + (part.type() == Type.PIER ? 6 : 2);
    }

    /** Where there has to be a floor, also if the ground is high enough to walk on. */
    private boolean isCovered(int along, int out) {
        for (Part part : plan.parts()) {
            if (!part.covers(along, out)) {
                continue;
            }
            int deep = part.type().deep;
            return switch (part.type()) {
                // A wide end to fish from.
                case PIER -> Math.abs(along - walk(part)) <= 1 || out >= part.out() + deep - 4 && along >= part.along() + 1 && along <= part.along() + 11;
                case JETTY -> Math.abs(along - walk(part)) <= 1;
                case STILT_HOUSE, BOATYARD, SEA_TAVERN, FISH_MARKET, RACKS -> true;
                default -> false;
            };
        }
        return false;
    }

    private static boolean isPost(int along, int out) {
        return Math.floorMod(along, 4) == 2 && Math.floorMod(out, 4) == 2;
    }

    // Building

    /** Puts up what's in this piece of land. Returns false if nothing is. */
    public static boolean build(WorldGenLevel level, BoundingBox part, ChunkGenerator generator, HarbourPlan plan, Style style, boolean sea) {
        BoundingBox all = box(plan.shore(), -REEF_HALF, -34, REEF_HALF, REEF_OUT);
        if (!all.intersects(part.minX(), part.minZ(), part.maxX(), part.maxZ())) {
            return false;
        }
        Harbour harbour = new Harbour(level, part, plan, style);
        harbour.decks();
        harbour.quay();
        for (Part thing : plan.parts()) {
            switch (thing.type()) {
                case PIER -> harbour.pier(thing);
                case JETTY -> harbour.jetty(thing);
                case STILT_HOUSE -> harbour.house(thing.along(), thing.out());
                case BOATYARD -> harbour.yard(thing.along(), thing.out());
                case FISH_MARKET -> harbour.market(thing.along(), thing.out());
                case RACKS -> harbour.racks(thing.along(), thing.out());
                case LIGHTHOUSE -> harbour.lighthouse(thing.along(), thing.out(), thing.y());
                default -> {
                }
            }
        }
        if (sea) {
            harbour.coral(generator);
        }
        return true;
    }

    private void put(BlockPos pos, BlockState state) {
        if (part.isInside(pos)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof CrossCollisionBlock) {
                level.getChunk(pos).markPosForPostprocessing(pos);
            }
        }
    }

    private void set(int along, int up, int out, BlockState state) {
        put(at(shore, along, DECK + up, out), state);
    }

    private void set(int along, int up, int out, Block block) {
        set(along, up, out, block.defaultBlockState());
    }

    private BlockState stairs(Direction up) {
        return palette.stairs().defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static BlockState facing(Block block, Direction direction) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction)
                : state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, direction) : state;
    }

    private int floor(int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    private void decks() {
        for (int along = plan.from(); along <= plan.to() + 2; along++) {
            for (int out = plan.edgeAt(along) - 14; out <= plan.edgeAt(along) + Shore.PIER + 12; out++) {
                BlockPos deck = at(shore, along, DECK, out);
                if (!isDeck(along, out) || !part.isInside(deck)) {
                    continue;
                }
                int floor = floor(deck.getX(), deck.getZ());
                // The quay ends where the ground is high enough to walk on.
                if (floor >= DECK && !isCovered(along, out)) {
                    continue;
                }
                // The tavern stands here already, since the buildings come first.
                boolean built = plan.find(Type.SEA_TAVERN) != null && plan.find(Type.SEA_TAVERN).covers(along, out);
                if (built) {
                    BlockPos under = deck.below();
                    while (under.getY() > DECK - 40 && !level.getFluidState(under).isEmpty()) {
                        if (isPost(along, out)) {
                            put(under, palette.log().defaultBlockState());
                        }
                        under = under.below();
                    }
                    continue;
                }
                for (int up = 1; up <= Math.max(7, floor - DECK + 1); up++) {
                    if (!level.getBlockState(deck.above(up)).isAir()) {
                        set(along, up, out, Blocks.AIR);
                    }
                }
                // Trees that stood here.
                for (int up = 8; up < 30; up++) {
                    if (level.getBlockState(deck.above(up)).is(BlockTags.LOGS)) {
                        set(along, up, out, Blocks.AIR);
                    }
                }
                set(along, 0, out, palette.planks());
                if (isPost(along, out)) {
                    post(along, out, floor, -1);
                }
            }
        }
    }

    private void post(int along, int out, int floor, int top) {
        for (int y = DECK + top; y > floor && y > DECK - 40; y--) {
            set(along, y - DECK, out, palette.log());
        }
    }

    /** A post with a light on it, outside the edge of a pier. */
    private void lamp(int along, int out) {
        BlockPos pos = at(shore, along, DECK, out);
        if (part.isInside(pos)) {
            post(along, out, floor(pos.getX(), pos.getZ()), 1);
            set(along, 2, out, Blocks.LANTERN);
        }
    }

    /** Lights and goods along the inner side of the quay, where nobody trips over them. */
    private void quay() {
        for (int along = plan.from(); along <= plan.to(); along++) {
            int out = plan.edgeAt(along) + 1;
            BlockPos pos = at(shore, along, DECK + 1, out);
            if (!part.isInside(pos) || Math.abs(along) < 4 || plan.parts().stream().anyMatch(thing -> isDoor(thing, pos))) {
                continue;
            }
            if (Math.floorMod(along, 11) == 5 || along == plan.from() || along == plan.to()) {
                post(along, out, floor(pos.getX(), pos.getZ()), 1);
                set(along, 2, out, Blocks.LANTERN);
                continue;
            }
            long thing = Math.floorMod(Mth.getSeed(shore.x() + along, 5, shore.z()) >> 16, 100L);
            if (thing < 9) {
                set(along, 1, out, facing(Blocks.BARREL, Direction.UP));
                if (thing < 4) {
                    set(along, 2, out, facing(Blocks.BARREL, this.out));
                }
            } else if (thing < 13) {
                set(along, 1, out, Blocks.HAY_BLOCK);
            } else if (thing < 16) {
                set(along, 1, out, Blocks.COMPOSTER);
            } else if (thing < 19) {
                chest(along, out);
            }
        }
    }

    /** In front of the doors on land, and the side of the market people buy from. */
    private boolean isDoor(Part thing, BlockPos pos) {
        int along = (pos.getX() - shore.x()) * -shore.outZ() + (pos.getZ() - shore.z()) * shore.outX();
        return !thing.type().overWater && along >= thing.along() && along < thing.along() + thing.type().wide && (thing.type() == Type.FISH_MARKET || Math.abs(along - thing.along() - thing.type().wide / 2) <= 1);
    }

    /** What Minecraft's own fishers keep in their chests. */
    private void chest(int along, int out) {
        BlockPos chest = at(shore, along, DECK + 1, out);
        set(along, 1, out, facing(Blocks.CHEST, this.out));
        if (part.isInside(chest)) {
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(chest.asLong()), chest, BuiltInLootTables.VILLAGE_FISHER);
        }
    }

    private void pier(Part pier) {
        int middle = walk(pier);
        int end = pier.out() + pier.type().deep - 1;
        for (int out = pier.out() + 3; out < end - 4; out += 6) {
            lamp(middle + (out % 12 < 6 ? 2 : -2), out);
        }
        lamp(middle - 6, end);
        lamp(middle + 6, end);
        set(middle - 5, 1, end - 3, Blocks.BARREL);
        set(middle - 5, 1, end - 2, Blocks.BARREL);
        set(middle - 5, 2, end - 3, facing(Blocks.BARREL, Direction.UP));
        // Somewhere to sit and look out.
        for (int along = -3; along <= -1; along++) {
            set(middle + along, 1, end - 3, stairs(in));
        }
        chest(middle + 5, end - 3);
        ship(middle + 5, pier.out() + 3);
        boat(middle - 4, end - 8, 20);
    }

    private void jetty(Part jetty) {
        int middle = walk(jetty);
        int end = jetty.out() + jetty.type().deep - 1;
        lamp(middle + 2, end);
        set(middle - 1, 1, end, Blocks.BARREL);
        boat(middle - 3, end - 3, -12);
        boat(middle + 3, end - 5, 8);
    }

    /** Only to be seen from far away. Some steps, a room at the top, and a light that always burns. */
    private void lighthouse(int first, int from, int floor) {
        int up0 = floor - DECK;
        Block white = Blocks.CALCITE;
        Block band = luck % 2 == 0 ? Blocks.RED_TERRACOTTA : Blocks.BLUE_TERRACOTTA;
        for (int i = -1; i <= 5; i++) {
            for (int j = -1; j <= 5; j++) {
                boolean outside = i == -1 || i == 5 || j == -1 || j == 5;
                boolean corner = (i == 0 || i == 4) && (j == 0 || j == 4);
                boolean wall = !outside && (i == 0 || i == 4 || j == 0 || j == 4);
                int a = first + i;
                int o = from + j;
                if (!outside) {
                    // A foot of stone, down to solid ground.
                    BlockPos base = at(shore, a, floor, o);
                    for (int down = 0; down < 12 && part.isInside(base) && (down == 0 || !level.getBlockState(base.below(down)).blocksMotion()); down++) {
                        set(a, up0 - down, o, palette.stone());
                    }
                }
                for (int up = 1; up <= 15 && !outside; up++) {
                    if (corner && up > 3) {
                        // Rounder than a box.
                        set(a, up0 + up, o, Blocks.AIR);
                    } else if (wall) {
                        boolean window = i == 2 && up % 5 == 0;
                        set(a, up0 + up, o, window ? Blocks.GLASS_PANE : up <= 3 ? palette.stone() : (up - 4) / 3 % 2 == 0 ? white : band);
                    } else {
                        set(a, up0 + up, o, Blocks.AIR);
                    }
                }
                boolean round = Math.abs(i - 2) + Math.abs(j - 2) <= 4;
                if (round) {
                    set(a, up0 + 16, o, i == 2 && j == 1 ? Blocks.AIR : palette.planks());
                    boolean rail = outside || Math.abs(i - 2) + Math.abs(j - 2) == 4;
                    if (rail) {
                        set(a, up0 + 17, o, palette.fence());
                    }
                }
                if (!outside && !corner && wall) {
                    for (int up = 17; up <= 19; up++) {
                        set(a, up0 + up, o, (i == 2 || j == 2) ? j == 4 && up < 19 ? Blocks.AIR : Blocks.GLASS : palette.log());
                    }
                }
                if (!outside) {
                    set(a, up0 + 20, o, corner ? Blocks.AIR.defaultBlockState() : palette.slab().defaultBlockState());
                }
            }
        }
        for (int i = 1; i <= 3; i++) {
            for (int j = 1; j <= 3; j++) {
                set(first + i, up0 + 20, from + j, palette.planks());
            }
        }
        set(first + 2, up0 + 21, from + 2, palette.slab());
        set(first + 2, up0 + 17, from + 2, palette.stone());
        set(first + 2, up0 + 18, from + 2, Blocks.SHROOMLIGHT);
        for (int up = 1; up <= 16; up++) {
            set(first + 2, up0 + up, from + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out));
        }
        BlockState door = palette.door().defaultBlockState().setValue(DoorBlock.FACING, in);
        set(first + 2, up0 + 1, from + 4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(first + 2, up0 + 2, from + 4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(first + 3, up0 + 1, from + 3, Blocks.BARREL);
        set(first + 1, up0 + 1, from + 3, Blocks.LANTERN);
    }

    /** A small house over the water, with the door to the quay and a balcony on the other side. */
    private void house(int first, int start) {
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 7; j++) {
                int a = first + i;
                int o = start + j;
                boolean side = i == 0 || i == 6;
                boolean end = j == 0 || j == 6;
                for (int up = 1; up <= 3 && (side || end); up++) {
                    boolean window = up == 2 && (side ? j == 2 || j == 4 : (i == 1 || i == 5) && !side);
                    set(a, up, o, side && end ? palette.log() : window ? Blocks.GLASS_PANE : palette.planks());
                }
            }
        }
        for (int j = -1; j <= 7; j++) {
            int o = start + j;
            for (int i = -1; i <= 3; i++) {
                if (i == 3) {
                    set(first + 3, 4 + 3, o, palette.slab());
                    if (j == 0 || j == 6) {
                        set(first + 3, 4 + 2, o, palette.planks());
                    }
                    continue;
                }
                set(first + i, 4 + i, o, stairs(along));
                set(first + 6 - i, 4 + i, o, stairs(back));
                for (int k = i + 1; k < 6 - i && (j == 0 || j == 6) && i >= 0; k++) {
                    set(first + k, 4 + i, o, palette.planks());
                }
            }
        }
        for (int o : new int[]{start, start + 6}) {
            BlockState door = palette.door().defaultBlockState().setValue(DoorBlock.FACING, o == start ? out : in);
            set(first + 3, 1, o, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(first + 3, 2, o, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        for (int i = 0; i < 7; i++) {
            set(first + i, 1, start + 7, palette.fence());
        }
        BlockState bed = (luck % 2 == 0 ? Blocks.LIGHT_BLUE_BED : Blocks.WHITE_BED).defaultBlockState().setValue(BedBlock.FACING, along);
        for (int j : new int[]{1, 5}) {
            set(first + 4, 1, start + j, bed.setValue(BedBlock.PART, BedPart.FOOT));
            set(first + 5, 1, start + j, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        set(first + 1, 1, start + 5, Blocks.BARREL);
        set(first + 1, 2, start + 5, Blocks.LANTERN);
        set(first + 1, 1, start + 1, Blocks.CRAFTING_TABLE);
    }

    /** A stall with a striped cloth over it, and the catch of the day on the counter. */
    private void market(int first, int start) {
        Block stripe = luck % 3 == 0 ? Blocks.RED_WOOL : luck % 3 == 1 ? Blocks.BLUE_WOOL : Blocks.CYAN_WOOL;
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 6; j++) {
                if (i % 4 == 0 && (j == 0 || j == 5)) {
                    for (int up = 1; up <= 3; up++) {
                        set(first + i, up, start + j, palette.fence());
                    }
                }
                set(first + i, 4, start + j, i % 2 == 0 ? stripe : Blocks.WHITE_WOOL);
            }
        }
        Item[] catches = {Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH, Items.COD};
        for (int i = 2; i <= 6; i++) {
            set(first + i, 1, start + 4, facing(Blocks.BARREL, Direction.UP));
            BlockPos top = at(shore, first + i, DECK + 2, start + 4);
            if (part.isInside(top)) {
                ItemFrame frame = new ItemFrame(level.getLevel(), top, Direction.UP);
                frame.setItem(new ItemStack(catches[i - 2]), false);
                frame.setInvisible(true);
                level.addFreshEntity(frame);
            }
        }
        set(first + 1, 1, start + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        set(first + 7, 1, start + 1, facing(Blocks.SMOKER, out));
        set(first + 6, 1, start + 1, Blocks.BARREL);
        set(first + 4, 3, start + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Where the catch dries in the wind. */
    private void racks(int first, int start) {
        Block rack = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "food_drying_rack"));
        for (int j : new int[]{1, 4}) {
            for (int i = 1; i <= 7; i++) {
                if (rack != Blocks.AIR) {
                    // Seen from the middle, between the rows.
                    if (i % 2 == 1) {
                        set(first + i, 1, start + j, facing(rack, j == 1 ? out : in));
                    }
                    continue;
                }
                if (i % 3 == 1) {
                    set(first + i, 1, start + j, palette.fence());
                }
                set(first + i, 2, start + j, palette.fence());
            }
        }
        set(first, 1, start + 3, Blocks.DRIED_KELP_BLOCK);
        set(first, 1, start + 2, Blocks.DRIED_KELP_BLOCK);
        set(first, 2, start + 3, Blocks.DRIED_KELP_BLOCK);
        set(first + 8, 1, start, Blocks.BARREL);
    }

    /** The boatyard: a hull that's only half done, and the tools and timber for it. */
    private void yard(int first, int start) {
        hull(first + 7, start + 1, 1, 9, false);
        // A roof over the workbench.
        for (int out : new int[]{start + 1, start + 5}) {
            for (int up = 1; up <= 3; up++) {
                set(first, up, out, palette.log());
                set(first + 3, up, out, palette.fence());
            }
        }
        for (int out = start; out <= start + 6; out++) {
            for (int along = first - 1; along <= first + 4; along++) {
                set(along, 4, out, palette.slab());
            }
        }
        set(first, 1, start + 2, facing(Blocks.STONECUTTER, along));
        set(first, 1, start + 3, Blocks.CRAFTING_TABLE);
        set(first, 1, start + 4, Blocks.SMITHING_TABLE);
        set(first + 2, 3, start + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockState lying = palette.log().defaultBlockState().trySetValue(BlockStateProperties.AXIS, out.getAxis());
        for (int out = start + 1; out <= start + 5; out++) {
            set(first + 12, 1, out, lying);
            set(first + 13, 1, out, lying);
            set(first + 13, 2, out, lying);
        }
        set(first + 11, 1, start + 8, Blocks.BARREL);
        lamp(first + 14, start + 9);
    }

    /**
     * The hull of a boat that points out from the land.
     *
     * @param up how far its bottom is above the deck
     * @param done whether it's finished, or only has planks on the first half
     */
    private void hull(int middle, int first, int up, int length, boolean done) {
        BlockState rail = palette.slab().defaultBlockState();
        for (int i = 0; i < length; i++) {
            int out = first + i;
            // Narrow in front, and a little narrower at the back.
            int half = i >= length - 1 ? 0 : i >= length - 3 || i == 0 ? 1 : 2;
            boolean planked = done || i < length / 2;
            for (int side = -half; side <= half; side++) {
                boolean edge = Math.abs(side) == half && half > 0;
                if (!planked) {
                    // The keel, and ribs where there are no planks yet.
                    if (side == 0) {
                        set(middle, up, out, i == length - 1 ? palette.log() : palette.planks());
                    } else if (i % 2 == 0) {
                        set(middle + side, up, out, palette.fence());
                        if (edge) {
                            set(middle + side, up + 1, out, palette.fence());
                        }
                    }
                    continue;
                }
                // The sides lean out from the bottom, with a low rail on top that rises in front.
                set(middle + side, up, out, edge ? stairs(side < 0 ? along : back).setValue(BlockStateProperties.HALF, Half.TOP) : palette.planks().defaultBlockState());
                if (edge || i == 0) {
                    set(middle + side, up + 1, out, i >= length - 3 || i == 0 ? palette.planks().defaultBlockState() : rail);
                }
            }
            if (i == length - 1) {
                set(middle, up + 1, out, palette.log());
                set(middle, up + 2, out, done ? rail : Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** A sailing boat moored beside the pier. */
    private void ship(int middle, int first) {
        int length = 10;
        for (int i = 0; i < length; i++) {
            BlockPos below = at(shore, middle, DECK - 2, first + i);
            if (part.isInside(below) && level.getBlockState(below).getFluidState().isEmpty()) {
                // Too shallow for a boat this size.
                return;
            }
        }
        hull(middle, first, -1, length, true);
        int mast = first + 4;
        for (int up = 0; up <= 8; up++) {
            set(middle, up, mast, palette.log());
        }
        Block cloth = luck % 4 == 0 ? Blocks.ORANGE_WOOL : luck % 4 == 1 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
        for (int up = 2; up <= 7; up++) {
            for (int out = mast + 1; out <= mast + 1 + (7 - up) * 4 / 5; out++) {
                set(middle, up, out, cloth);
            }
        }
        set(middle + 1, 0, first + 1, Blocks.BARREL);
        set(middle, 0, first + 1, Blocks.LANTERN);
    }

    private void boat(int along, int out, int turned) {
        BlockPos pos = at(shore, along, DECK, out);
        if (part.isInside(pos) && !level.getBlockState(pos.below()).getFluidState().isEmpty()) {
            Boat boat = new Boat(level.getLevel(), pos.getX() + 0.5, pos.getY() - 0.1, pos.getZ() + 0.5);
            boat.setVariant(Boat.Type.byName(palette.boat()));
            boat.setYRot(this.out.toYRot() + turned);
            level.addFreshEntity(boat);
        }
    }

    // Under water

    /** Corals in every colour, and sea pickles that glow between them. Live coral only needs water, so it's here in cold seas too. */
    private void coral(ChunkGenerator generator) {
        var reef = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(AquaticFeatures.WARM_OCEAN_VEGETATION);
        for (int x = part.minX(); x <= part.maxX(); x++) {
            for (int z = part.minZ(); z <= part.maxZ(); z++) {
                int dx = x - shore.x();
                int dz = z - shore.z();
                int outside = dx * shore.outX() + dz * shore.outZ();
                int beside = dz * shore.outX() - dx * shore.outZ();
                if (outside < -30 || outside > REEF_OUT || Math.abs(beside) > REEF_HALF) {
                    continue;
                }
                // Thick around the piers, and thinner towards the edge of the garden, which goes in and out.
                double uneven = 0.16 * Math.sin(x / 9.0 + Math.sin(z / 14.0) * 2) + 0.14 * Math.cos(z / 7.0 + Math.cos(x / 17.0) * 2);
                double near = 1.1 - Math.hypot(beside / (double) REEF_HALF, Math.max(0, outside - 14) / (double) (REEF_OUT - 14)) + uneven;
                if (near <= 0) {
                    continue;
                }
                int floor = floor(x, z);
                if (isDeck(beside, outside)) {
                    // The deck hides the floor, so look for it under there.
                    floor = DECK - 2;
                    while (floor > DECK - 40 && !level.getBlockState(new BlockPos(x, floor, z)).getFluidState().isEmpty()) {
                        floor--;
                    }
                }
                BlockPos pos = new BlockPos(x, floor + 1, z);
                if (floor > Shore.WATER - 3 || !level.getBlockState(pos).is(Blocks.WATER) && !level.getBlockState(pos).canBeReplaced()) {
                    continue;
                }
                RandomSource random = RandomSource.create(Mth.getSeed(x, 29, z));
                double chance = random.nextDouble();
                if (chance < 0.06 * near && floor < Shore.WATER - 5) {
                    reef.place(level, generator, random, pos);
                } else if (chance < 0.36 * near) {
                    boolean pickle = random.nextInt(4) == 0;
                    put(pos, pickle ? Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(4)).setValue(SeaPickleBlock.WATERLOGGED, true)
                            : CORALS[random.nextInt(CORALS.length)].defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
                } else if (chance < 0.5 * near) {
                    put(pos.below(), Blocks.SAND.defaultBlockState());
                }
            }
        }
    }
}
