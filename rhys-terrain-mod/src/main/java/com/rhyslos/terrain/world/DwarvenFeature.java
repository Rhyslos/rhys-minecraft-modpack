package com.rhyslos.terrain.world;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Plan.Dwarven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * What the dwarves left behind in the great halls: a street between rows of pillars up to the roof, houses behind them, statues
 * and a throne. Nobody has lived there for a very long time, so a lot of it has fallen down. Built one column at a time, and every
 * column only depends on where it is, so it doesn't matter which chunk is made first.
 */
public class DwarvenFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<LootTable> TREASURE = ResourceKey.create(Registries.LOOT_TABLE, Terrain.id("chests/dwarven"));
    /** Blocks between two pillars along the street. */
    private static final int PILLARS = 14;
    /** How far the pillars and the first row of houses are from the middle of the street. */
    private static final int PILLAR = 8;
    private static final int HOUSE = 12;
    private static final int DEPTH = 8;
    private static final int WIDTH = 9;
    private static final int HEIGHT = 5;

    public DwarvenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Plan plan = WorldPlan.of(level);
        if (plan == null) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        boolean placed = false;
        for (Dwarven hall : plan.dwarves(chunk.getMinBlockX(), chunk.getMinBlockZ())) {
            Builder builder = new Builder(level, plan, hall);
            for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
                for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                    placed |= builder.column(x, z);
                }
            }
        }
        return placed;
    }

    private static final class Builder {
        private final WorldGenLevel level;
        private final Plan plan;
        private final Dwarven hall;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        /** Half of how long and how wide the built part is. */
        private final int half;
        private final int side;
        /** Along the street, and across it. */
        private final Direction ahead;
        private final Direction across;
        private int x;
        private int z;

        private Builder(WorldGenLevel level, Plan plan, Dwarven hall) {
            this.level = level;
            this.plan = plan;
            this.hall = hall;
            half = hall.city() ? (int) (hall.longest() * 0.8) : 19;
            side = hall.city() ? (int) (hall.wide() * 0.72) : 15;
            ahead = hall.alongX() ? Direction.EAST : Direction.SOUTH;
            across = hall.alongX() ? Direction.SOUTH : Direction.EAST;
        }

        private static int luck(int x, int y, int z, int kind) {
            return (int) Math.floorMod(Mth.getSeed(x, y * 37 + kind, z) >> 16, 100L);
        }

        /** Whether this block has fallen down. Larger pieces at a time, and more in a small ruin. */
        private boolean isGone(int y) {
            boolean hole = luck(x >> 2, y >> 2, z >> 2, 61) < (hall.city() ? 13 : 36);
            return luck(x, y, z, 62) < (hole ? 80 : 5);
        }

        private void set(int up, BlockState state) {
            level.setBlock(pos.set(x, hall.floor() + up, z), state, Block.UPDATE_CLIENTS);
        }

        private void set(int up, Block block) {
            set(up, block.defaultBlockState());
        }

        private boolean isOpen(int up) {
            BlockState state = level.getBlockState(pos.set(x, hall.floor() + up, z));
            return state.isAir() || state.canBeReplaced() || state.is(Blocks.LAVA);
        }

        private BlockState brick(int y) {
            int luck = luck(x, y, z, 63);
            return (luck < 68 ? Blocks.DEEPSLATE_BRICKS : luck < 88 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
        }

        private boolean column(int x, int z) {
            this.x = x;
            this.z = z;
            int a = hall.alongX() ? x - hall.x() : z - hall.z();
            int b = hall.alongX() ? z - hall.z() : x - hall.x();
            if (Math.abs(a) > half || Math.abs(b) > side || plan.hall(plan.finished(x, z), x, hall.floor() + 4, z) > 0.5) {
                return false;
            }
            ground(a, b);
            if (hall.city() && throne(a, b) || hall.city() && statue(a, b)) {
                return true;
            }
            if (!pillar(a, b)) {
                house(a, b);
            }
            return true;
        }

        private void ground(int a, int b) {
            int out = Math.abs(b);
            BlockState floor;
            int luck = luck(x, 0, z, 64);
            if (out <= 4) {
                floor = (out == 4 ? Blocks.DEEPSLATE_TILES : out == 0 && Math.floorMod(a, 7) == 0 ? Blocks.CHISELED_DEEPSLATE : luck < 80 ? Blocks.POLISHED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_TILES).defaultBlockState();
            } else {
                floor = (luck < 50 ? Blocks.DEEPSLATE_BRICKS : luck < 72 ? Blocks.CRACKED_DEEPSLATE_BRICKS : luck < 88 ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAVEL).defaultBlockState();
            }
            // Low bumps in the rock are cut away.
            for (int up = 1; up <= 5; up++) {
                if (!isOpen(up)) {
                    set(up, Blocks.AIR);
                }
            }
            if (!hall.city() && isGone(0)) {
                return;
            }
            set(0, floor);
            for (int down = 1; down < 9 && isOpen(-down); down++) {
                set(-down, Blocks.COBBLED_DEEPSLATE);
            }
        }

        /** Where the pillar that this could be a part of stands, along the street. */
        private static int nearest(int a) {
            return Math.floorDiv(a + PILLARS / 2, PILLARS) * PILLARS;
        }

        private boolean pillar(int a, int b) {
            int middle = nearest(a);
            int da = Math.abs(a - middle);
            int db = Math.abs(Math.abs(b) - PILLAR);
            int out = Math.max(da, db);
            if (out > 2) {
                return false;
            }
            int row = b > 0 ? 1 : 0;
            int fate = luck(hall.x() + middle, row, hall.z(), 65);
            // Some of them have broken, and lie in pieces around their foot.
            int tall = fate < (hall.city() ? 18 : 60) ? 2 + fate % 9 : 60;
            int roof = 1;
            while (roof < 56 && isOpen(roof)) {
                roof++;
            }
            for (int up = 1; up < Math.min(roof, tall + 1); up++) {
                boolean foot = up <= 2 || tall == 60 && up >= roof - 3;
                if (out == 2 && (!foot || da == 2 && db == 2)) {
                    continue;
                }
                boolean band = up == 3 || up == roof - 4 || up % 9 == 0;
                boolean corner = da == 1 && db == 1;
                if (up > tall - 2 && tall < 60 && luck(x, up, z, 66) < 50) {
                    continue;
                }
                set(up, band ? (corner ? Blocks.POLISHED_DEEPSLATE : Blocks.CHISELED_DEEPSLATE).defaultBlockState() : foot ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : brick(up));
            }
            if (out == 2 && tall < 60 && luck(x, 9, z, 67) < 35) {
                set(1, Blocks.COBBLED_DEEPSLATE);
            }
            // Lanterns towards the street. Only a few of them still burn.
            if (tall == 60 && da == 0 && Math.abs(b) == PILLAR - 2 && roof > 8) {
                set(5, Blocks.POLISHED_DEEPSLATE_SLAB);
                if (fate % 3 == 0) {
                    set(4, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
            return true;
        }

        /** Between the pillars, with the door to the street. In a wide city there's another row behind the first. */
        private void house(int a, int b) {
            int out = Math.abs(b) - HOUSE;
            int row = out >= DEPTH + 3 ? 1 : 0;
            int deep = out - row * (DEPTH + 3);
            int slot = Math.floorDiv(a, PILLARS);
            int i = Math.floorMod(a, PILLARS) - (PILLARS - WIDTH + 1) / 2;
            if (deep < 0 || deep >= DEPTH || i < 0 || i >= WIDTH || HOUSE + row * (DEPTH + 3) + DEPTH > side || row > 1) {
                return;
            }
            int fate = luck(hall.x() + slot, row * 2 + (b > 0 ? 1 : 0), hall.z(), 68);
            if (fate < (hall.city() ? 12 : 50)) {
                // Nothing is left here but stones.
                if (luck(x, 1, z, 69) < 22) {
                    set(1, luck(x, 2, z, 69) < 50 ? Blocks.COBBLED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_BRICKS);
                }
                return;
            }
            boolean wallA = i == 0 || i == WIDTH - 1;
            boolean wallB = deep == 0 || deep == DEPTH - 1;
            // Out of the front door, and towards the back of the house.
            Direction back = b > 0 ? across : across.getOpposite();
            for (int up = 1; up <= HEIGHT; up++) {
                if (!wallA && !wallB || isGone(up)) {
                    continue;
                }
                boolean door = deep == 0 && Math.abs(i - WIDTH / 2) <= (up < 3 ? 0 : -1);
                boolean window = up == 3 && (deep == 0 && (i == 2 || i == WIDTH - 3) || wallA && deep == DEPTH / 2);
                if (door || window) {
                    continue;
                }
                set(up, wallA && wallB ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : deep == 0 && up == 3 && i == WIDTH / 2 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : brick(up));
            }
            if (!isGone(HEIGHT + 1)) {
                set(HEIGHT + 1, wallA || wallB ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_TILE_SLAB);
            }
            if (!wallA && !wallB) {
                furnish(i, deep, fate % 5, back, fate);
            }
        }

        private void put(Block block, Direction facing) {
            BlockState state = block.defaultBlockState();
            set(1, state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                    : state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, facing) : state);
        }

        /** A home, a smithy, a store, a library or a brewery. */
        private void furnish(int i, int deep, int kind, Direction back, int fate) {
            boolean last = deep == DEPTH - 2;
            Direction front = back.getOpposite();
            int middle = WIDTH / 2;
            switch (kind) {
                case 0 -> {
                    if (last && (i == 1 || i == WIDTH - 2)) {
                        put(Blocks.BARREL, Direction.UP);
                    } else if (deep == 3 && i == middle) {
                        set(1, Blocks.POLISHED_DEEPSLATE_WALL);
                        set(2, Blocks.POLISHED_DEEPSLATE_SLAB);
                    } else if (deep == 3 && Math.abs(i - middle) == 1) {
                        set(1, Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, i < middle ? ahead.getOpposite() : ahead));
                    } else if (last && i == middle) {
                        put(Blocks.FURNACE, front);
                    }
                }
                case 1 -> {
                    if (last && i >= 2 && i <= 4) {
                        put(i == 3 ? Blocks.LAVA_CAULDRON : Blocks.BLAST_FURNACE, front);
                    } else if (deep == 3 && i == middle) {
                        put(fate % 2 == 0 ? Blocks.CHIPPED_ANVIL : Blocks.DAMAGED_ANVIL, ahead);
                    } else if (last && i == WIDTH - 2) {
                        chest(front);
                    } else if (deep == 1 && i == 1) {
                        put(Blocks.GRINDSTONE, front);
                    }
                }
                case 2 -> {
                    if ((last || deep == 2) && i != middle && luck(x, 3, z, 70) < 60) {
                        put(Blocks.BARREL, Direction.UP);
                        if (luck(x, 4, z, 70) < 40) {
                            set(2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, front));
                        }
                    } else if (last && i == middle) {
                        chest(front);
                    } else if (deep == 4 && i == middle && hall.city() && fate > 60) {
                        spawner();
                    }
                }
                case 3 -> {
                    if (last) {
                        for (int up = 1; up <= 3; up++) {
                            if (luck(x, up, z, 71) < 75) {
                                set(up, luck(x, up, z, 72) < 20 ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF);
                            }
                        }
                    } else if (deep == 3 && i == middle) {
                        put(Blocks.LECTERN, front);
                    } else if (deep == 1 && i == WIDTH - 2) {
                        chest(back);
                    }
                }
                default -> {
                    if (last && i % 2 == 1) {
                        set(1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, front));
                        set(2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, front));
                    } else if (deep == 2 && i >= 2 && i <= WIDTH - 3) {
                        set(1, Blocks.POLISHED_DEEPSLATE_SLAB);
                    } else if (deep == 1 && i == 1) {
                        put(Blocks.BREWING_STAND, front);
                    }
                }
            }
        }

        private void chest(Direction facing) {
            put(Blocks.CHEST, facing);
            BlockPos at = new BlockPos(x, hall.floor() + 1, z);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(at.asLong()), at, TREASURE);
        }

        private void spawner() {
            set(1, Blocks.SPAWNER);
            BlockPos at = new BlockPos(x, hall.floor() + 1, z);
            if (level.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) {
                spawner.setEntityId(EntityType.SKELETON, RandomSource.create(at.asLong()));
            }
        }

        /** At one end of the street, three steps up, with a wall behind it. */
        private boolean throne(int a, int b) {
            int from = half - 15;
            int in = a - from;
            int out = Math.abs(b);
            if (in < 0 || out > 9) {
                return false;
            }
            int steps = Math.min(3, Math.min(in, 9 - out) / 2 + (in >= 6 && out <= 5 ? 1 : 0));
            for (int up = 1; up <= steps; up++) {
                set(up, up == steps ? (out % 3 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_DEEPSLATE).defaultBlockState() : brick(up));
            }
            if (in == 11 && out <= 1) {
                // The throne itself.
                set(steps + 1, out == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
                if (out == 1) {
                    set(steps + 2, Blocks.POLISHED_BLACKSTONE_SLAB);
                }
            } else if (in == 12 && out <= 1) {
                for (int up = 1; up <= (out == 0 ? 5 : 4); up++) {
                    set(steps + up, out == 0 && up == 4 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE);
                }
            } else if (in == 14 && out <= 8) {
                for (int up = 1; up <= 11 - out / 2; up++) {
                    if (!isGone(steps + up)) {
                        set(steps + up, out % 4 == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : up == 7 ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : brick(up));
                    }
                }
            } else if (in == 8 && out == 5) {
                // Two fires that never went out.
                set(steps + 1, Blocks.POLISHED_BLACKSTONE_WALL);
                set(steps + 2, Blocks.SOUL_CAMPFIRE);
            } else if (in == 10 && out == 4) {
                treasure(steps + 1);
            }
            return true;
        }

        private void treasure(int up) {
            BlockPos at = new BlockPos(x, hall.floor() + up, z);
            set(up, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, ahead.getOpposite()));
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(at.asLong()), at, TREASURE);
        }

        /** Two stone dwarves that keep watch at the other end, leaning on their hammers. Their beards reach down to the belt. */
        private boolean statue(int a, int b) {
            int in = a + half - 5;
            int out = Math.abs(Math.abs(b) - 9);
            if (Math.abs(in) > 2 || out > 3) {
                return in < -2 && Math.abs(b) < 13;
            }
            for (int up = 1; up <= 15; up++) {
                Block block = null;
                if (up <= 2) {
                    // What they stand on.
                    block = Blocks.POLISHED_DEEPSLATE;
                } else if (up <= 5) {
                    block = (out == 1 || out == 2) && Math.abs(in) <= 1 ? Blocks.POLISHED_TUFF : null;
                } else if (up <= 10) {
                    block = Math.abs(in) <= 1 && out <= 3 - (up == 10 ? 1 : 0) && (out < 3 || up > 6) ? (up == 6 ? Blocks.GILDED_BLACKSTONE : out == 3 ? Blocks.CHISELED_TUFF : Blocks.POLISHED_TUFF) : null;
                } else if (up <= 13) {
                    block = Math.abs(in) <= 1 && out <= 1 ? (up == 13 ? Blocks.CHISELED_DEEPSLATE : Blocks.TUFF_BRICKS) : null;
                } else if (up == 14) {
                    // The helmet.
                    block = Math.abs(in) <= 1 && out <= 1 ? Blocks.POLISHED_BLACKSTONE : null;
                } else if (up == 15) {
                    block = in == 0 && out <= 1 ? Blocks.POLISHED_BLACKSTONE_SLAB : null;
                }
                if (in == 2) {
                    // In front: the beard, and the hammer with its head on the ground.
                    block = up >= 7 && up <= 11 && out <= (up - 6) / 2 ? Blocks.CALCITE : up <= 2 ? block : up <= 4 && out <= 1 ? Blocks.POLISHED_BLACKSTONE : up == 5 && out == 0 ? Blocks.DARK_OAK_LOG : up == 6 && out == 0 ? Blocks.DARK_OAK_LOG : null;
                }
                if (block != null && !(up > 10 && luck(hall.x(), b > 0 ? 1 : 0, hall.z(), 73) < 35)) {
                    set(up, block);
                }
            }
            return true;
        }
    }
}
