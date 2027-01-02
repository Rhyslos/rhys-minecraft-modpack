package com.rhyslos.villagers.village;

import com.rhyslos.rhylib.RhyMods;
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

/**
 * Puts up the harbour of a village, one chunk at a time: a quay along the shore, a pier, houses on stilts, a fish market and a boatyard.
 * Everything stands on posts, and the land and the sea floor stay the way they are. Out at sea there's a garden of coral around it.
 * Places are given as blocks along the shore and blocks out from it, whichever way the water is.
 */
public final class Harbour {
    /** The floor everywhere, one block above the water. */
    private static final int DECK = Shore.WATER + 1;
    private static final int QUAY = 24;
    private static final int QUAY_IN = 2;
    private static final int QUAY_OUT = 5;
    /** Where the first house on stilts starts along the shore, and where the other one does. They're 7 blocks wide. */
    private static final int[] HOUSES = {-23, -14};
    private static final int HOUSE_OUT = QUAY_OUT + 1;
    private static final int REEF_HALF = 36;
    private static final int REEF_OUT = Shore.PIER + 24;
    private static final Block[] CORALS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL,
            Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};

    private final WorldGenLevel level;
    private final BoundingBox part;
    private final Shore shore;
    private final Palette palette;
    /** Away from the land, back to it, and the two ways along the shore. */
    private final Direction out;
    private final Direction in;
    private final Direction along;
    private final Direction back;
    private final int luck;

    private Harbour(WorldGenLevel level, BoundingBox part, Shore shore, Style style) {
        this.level = level;
        this.part = part;
        this.shore = shore;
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

    /** Everything above the water, so nobody else builds there. */
    public static BoundingBox room(Shore shore) {
        return box(shore, -Shore.HALF, -6, Shore.HALF, Shore.PIER + 3);
    }

    /** Where the one with this job stands. */
    public static BlockPos workplace(Shore shore, Kind kind) {
        return switch (kind) {
            case PIER -> at(shore, 3, DECK + 1, Shore.PIER - 1);
            case FISH_MARKET -> at(shore, 9, DECK + 1, -2);
            default -> at(shore, 11, DECK + 1, 9);
        };
    }

    public static BoundingBox building(Shore shore, Kind kind) {
        return switch (kind) {
            case PIER -> box(shore, -5, QUAY_OUT + 1, 5, Shore.PIER);
            case FISH_MARKET -> box(shore, 5, -4, 13, 1);
            default -> box(shore, 10, QUAY_OUT + 1, 23, 15);
        };
    }

    /** Whether the land here was made with the harbour in it. Worlds from before there were harbours don't have them. */
    public static boolean isBuilt(LevelReader level, Shore shore) {
        return level.getBlockState(at(shore, 0, DECK, QUAY_OUT)).is(BlockTags.PLANKS);
    }

    public static boolean isSea(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_OCEAN);
    }

    /** Far enough out that the beach doesn't count. */
    public static BlockPos openWater(Shore shore) {
        return at(shore, 0, Shore.WATER, Shore.PIER + 12);
    }

    /** The floor of houses, quays and piers. Everywhere else there's nothing. */
    private static boolean isDeck(int along, int out) {
        boolean quay = Math.abs(along) <= QUAY && out >= QUAY_IN && out <= QUAY_OUT;
        boolean pier = Math.abs(along) <= 1 && out >= -10 && out <= Shore.PIER || Math.abs(along) <= 5 && out >= Shore.PIER - 3 && out <= Shore.PIER;
        return quay || pier || isCovered(along, out);
    }

    /** Where there has to be a floor, also if the ground is high enough to walk on. */
    private static boolean isCovered(int along, int out) {
        boolean market = along >= 5 && along <= 13 && out >= -4 && out <= 1;
        boolean racks = along >= -13 && along <= -5 && out >= -4 && out <= 1;
        boolean yard = along >= 10 && along <= 23 && out > QUAY_OUT && out <= 15;
        boolean house = false;
        for (int first : HOUSES) {
            house |= along >= first && along <= first + 6 && out >= HOUSE_OUT && out <= HOUSE_OUT + 7;
        }
        return market || racks || yard || house;
    }

    private static boolean isPost(int along, int out) {
        if (out > QUAY_OUT && Math.abs(along) <= 1 && out < Shore.PIER - 3) {
            return along != 0 && out % 5 == 0;
        }
        return Math.floorMod(along, 4) == 2 && Math.floorMod(out, 4) == 2 || Math.abs(along) == 5 && out >= Shore.PIER - 3 && out % 3 == Shore.PIER % 3;
    }

    // Building

    /** Puts up what's in this piece of land. Returns false if nothing is. */
    public static boolean build(WorldGenLevel level, BoundingBox part, ChunkGenerator generator, Shore shore, Style style, boolean sea) {
        BoundingBox all = box(shore, -REEF_HALF, -12, REEF_HALF, REEF_OUT);
        if (!all.intersects(part.minX(), part.minZ(), part.maxX(), part.maxZ())) {
            return false;
        }
        Harbour harbour = new Harbour(level, part, shore, style);
        harbour.decks();
        for (int first : HOUSES) {
            harbour.house(first);
        }
        harbour.pier();
        harbour.market();
        harbour.racks();
        harbour.yard();
        harbour.ship(5, 10);
        harbour.boats();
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
        for (int along = -Shore.HALF; along <= Shore.HALF; along++) {
            for (int out = -10; out <= Shore.PIER; out++) {
                BlockPos deck = at(shore, along, DECK, out);
                if (!isDeck(along, out) || !part.isInside(deck)) {
                    continue;
                }
                int floor = floor(deck.getX(), deck.getZ());
                // The quay ends where the ground is high enough to walk on.
                if (floor >= DECK && !isCovered(along, out)) {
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

    private void pier() {
        for (int out = QUAY_OUT + 4; out < Shore.PIER - 4; out += 6) {
            lamp(out % 12 < 6 ? 2 : -2, out);
        }
        for (int side : new int[]{-1, 1}) {
            lamp(side * 6, Shore.PIER);
            lamp(side * QUAY, QUAY_IN - 1);
        }
        set(-5, 1, Shore.PIER - 3, Blocks.BARREL);
        set(-5, 1, Shore.PIER - 2, Blocks.BARREL);
        set(-5, 2, Shore.PIER - 3, facing(Blocks.BARREL, Direction.UP));
        // Somewhere to sit and look out.
        for (int along = -3; along <= -1; along++) {
            set(along, 1, Shore.PIER - 3, stairs(in));
        }
        set(5, 1, Shore.PIER - 3, Blocks.COMPOSTER);
        // Lights and goods along the quay.
        lamp(-17, QUAY_IN - 1);
        lamp(17, QUAY_IN - 1);
        lamp(-3, QUAY_IN - 1);
        int[][] goods = {{-4, 0}, {-5, 1}, {-15, 0}, {-22, 2}, {-21, 0}, {15, 0}, {16, 2}, {20, 1}, {21, 0}};
        for (int[] thing : goods) {
            set(thing[0], 1, QUAY_IN, thing[1] == 0 ? facing(Blocks.BARREL, Direction.UP) : thing[1] == 1 ? Blocks.HAY_BLOCK.defaultBlockState() : facing(Blocks.CHEST, out));
        }
        set(-15, 2, QUAY_IN, facing(Blocks.BARREL, out));
        for (int[] thing : goods) {
            // What Minecraft's own fishers keep in their chests.
            BlockPos chest = at(shore, thing[0], DECK + 1, QUAY_IN);
            if (thing[1] == 2 && part.isInside(chest)) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(chest.asLong()), chest, BuiltInLootTables.VILLAGE_FISHER);
            }
        }
    }

    /** A small house over the water, with the door to the quay and a balcony on the other side. */
    private void house(int first) {
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 7; j++) {
                int a = first + i;
                int o = HOUSE_OUT + j;
                boolean side = i == 0 || i == 6;
                boolean end = j == 0 || j == 6;
                for (int up = 1; up <= 3 && (side || end); up++) {
                    boolean window = up == 2 && (side ? j == 2 || j == 4 : (i == 1 || i == 5) && !side);
                    set(a, up, o, side && end ? palette.log() : window ? Blocks.GLASS_PANE : palette.planks());
                }
            }
        }
        for (int j = -1; j <= 7; j++) {
            int o = HOUSE_OUT + j;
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
        for (int o : new int[]{HOUSE_OUT, HOUSE_OUT + 6}) {
            BlockState door = palette.door().defaultBlockState().setValue(DoorBlock.FACING, o == HOUSE_OUT ? out : in);
            set(first + 3, 1, o, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(first + 3, 2, o, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        for (int i = 0; i < 7; i++) {
            set(first + i, 1, HOUSE_OUT + 7, palette.fence());
        }
        BlockState bed = (luck % 2 == 0 ? Blocks.LIGHT_BLUE_BED : Blocks.WHITE_BED).defaultBlockState().setValue(BedBlock.FACING, along);
        for (int j : new int[]{1, 5}) {
            set(first + 4, 1, HOUSE_OUT + j, bed.setValue(BedBlock.PART, BedPart.FOOT));
            set(first + 5, 1, HOUSE_OUT + j, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        set(first + 1, 1, HOUSE_OUT + 5, Blocks.BARREL);
        set(first + 1, 2, HOUSE_OUT + 5, Blocks.LANTERN);
        set(first + 1, 1, HOUSE_OUT + 1, Blocks.CRAFTING_TABLE);
    }

    /** A stall with a striped cloth over it, and the catch of the day on the counter. */
    private void market() {
        Block stripe = luck % 3 == 0 ? Blocks.RED_WOOL : luck % 3 == 1 ? Blocks.BLUE_WOOL : Blocks.CYAN_WOOL;
        for (int along = 5; along <= 13; along++) {
            for (int out = -4; out <= 1; out++) {
                if ((along - 5) % 4 == 0 && (out == -4 || out == 1)) {
                    for (int up = 1; up <= 3; up++) {
                        set(along, up, out, palette.fence());
                    }
                }
                set(along, 4, out, along % 2 == 0 ? Blocks.WHITE_WOOL : stripe);
            }
        }
        Item[] catches = {Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH, Items.COD};
        for (int along = 7; along <= 11; along++) {
            set(along, 1, 0, facing(Blocks.BARREL, Direction.UP));
            BlockPos top = at(shore, along, DECK + 2, 0);
            if (part.isInside(top)) {
                ItemFrame frame = new ItemFrame(level.getLevel(), top, Direction.UP);
                frame.setItem(new ItemStack(catches[along - 7]), false);
                frame.setInvisible(true);
                level.addFreshEntity(frame);
            }
        }
        set(6, 1, -3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        set(12, 1, -3, facing(Blocks.SMOKER, out));
        set(11, 1, -3, Blocks.BARREL);
        set(9, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Where the catch dries in the wind. */
    private void racks() {
        Block rack = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "food_drying_rack"));
        for (int out : new int[]{-3, 0}) {
            for (int along = -12; along <= -6; along++) {
                if (rack != Blocks.AIR) {
                    // Seen from the middle, between the rows.
                    if (along % 2 == 0) {
                        set(along, 1, out, facing(rack, out < -1 ? this.out : in));
                    }
                    continue;
                }
                if (along == -12 || along == -9 || along == -6) {
                    set(along, 1, out, palette.fence());
                }
                set(along, 2, out, palette.fence());
            }
        }
        set(-13, 1, -1, Blocks.DRIED_KELP_BLOCK);
        set(-13, 1, -2, Blocks.DRIED_KELP_BLOCK);
        set(-13, 2, -1, Blocks.DRIED_KELP_BLOCK);
        set(-5, 1, -4, Blocks.BARREL);
    }

    /** The boatyard: a hull that's only half done, and the tools and timber for it. */
    private void yard() {
        hull(17, 7, 1, 9, false);
        // A roof over the workbench.
        for (int out : new int[]{7, 11}) {
            for (int up = 1; up <= 3; up++) {
                set(10, up, out, palette.log());
                set(13, up, out, palette.fence());
            }
        }
        for (int out = 6; out <= 12; out++) {
            for (int along = 9; along <= 14; along++) {
                set(along, 4, out, palette.slab());
            }
        }
        set(10, 1, 8, facing(Blocks.STONECUTTER, along));
        set(10, 1, 9, Blocks.CRAFTING_TABLE);
        set(10, 1, 10, Blocks.SMITHING_TABLE);
        set(12, 3, 9, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockState lying = palette.log().defaultBlockState().trySetValue(BlockStateProperties.AXIS, out.getAxis());
        for (int out = 7; out <= 11; out++) {
            set(22, 1, out, lying);
            set(23, 1, out, lying);
            set(23, 2, out, lying);
        }
        set(21, 1, 14, Blocks.BARREL);
        lamp(24, 15);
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

    private void boats() {
        int[][] places = {{-4, 13}, {-8, Shore.PIER - 1}};
        for (int[] place : places) {
            BlockPos pos = at(shore, place[0], DECK, place[1]);
            if (part.isInside(pos) && !level.getBlockState(pos.below()).getFluidState().isEmpty()) {
                Boat boat = new Boat(level.getLevel(), pos.getX() + 0.5, pos.getY() - 0.1, pos.getZ() + 0.5);
                boat.setVariant(Boat.Type.byName(palette.boat()));
                boat.setYRot(out.toYRot() + place[0] * 5);
                level.addFreshEntity(boat);
            }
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
                if (outside < 4 || outside > REEF_OUT || Math.abs(beside) > REEF_HALF) {
                    continue;
                }
                // Thick around the pier, and thinner towards the edge of the garden.
                double near = 1 - Math.max(Math.abs(beside) / (double) REEF_HALF, Math.abs(outside - Shore.PIER * 0.6) / (REEF_OUT - Shore.PIER * 0.6));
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
                if (chance < 0.055 * (near + 0.25) && floor < Shore.WATER - 5) {
                    reef.place(level, generator, random, pos);
                } else if (chance < 0.34 * (near + 0.15)) {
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
