package com.rhyslos.terrain;

import com.mojang.brigadier.CommandDispatcher;
import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** /terrain peak, waterfall, harbour, mega and city find places nearby, also where nobody has been. For operators. */
final class TerrainCommand {
    private TerrainCommand() {
    }

    private enum Kind {
        PEAK, WATERFALL, HARBOUR, MEGA, CITY;

        private final String key = name().toLowerCase(Locale.ROOT);
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var command = Commands.literal("terrain").requires(source -> source.hasPermission(2));
        for (Kind kind : Kind.values()) {
            command.then(Commands.literal(kind.key).executes(context -> find(context.getSource(), kind)));
        }
        dispatcher.register(command);
    }

    private static int find(CommandSourceStack source, Kind kind) {
        WorldPlan world = WorldPlan.current();
        if (world == null) {
            source.sendFailure(Component.translatable("commands.rhys_terrain.other_world"));
            return 0;
        }
        BlockPos from = BlockPos.containing(source.getPosition());
        Util.backgroundExecutor().execute(() -> {
            BlockPos found = switch (kind) {
                case PEAK -> peak(world.plan(), from);
                case WATERFALL -> waterfall(world.plan(), from);
                case HARBOUR -> harbour(world.plan(), from);
                case MEGA -> mega(world.plan(), from);
                case CITY -> city(world.plan(), from);
            };
            source.getServer().execute(() -> {
                if (found == null) {
                    source.sendFailure(Component.translatable("commands.rhys_terrain.nothing"));
                } else {
                    source.sendSuccess(() -> Component.translatable("commands.rhys_terrain." + kind.key, found.getX(), found.getY(), found.getZ()), false);
                }
            });
        });
        return 1;
    }

    /** The nearest village with a harbour. Needs the mod that builds them. */
    private static BlockPos harbour(Plan plan, BlockPos from) {
        Landscape.Roads roads = Landscape.roads();
        BlockPos best = null;
        for (int far = 0; roads != null && best == null && far <= 12; far++) {
            for (int dx = -far; dx <= far; dx++) {
                for (int dz = -far; dz <= far; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != far) {
                        continue;
                    }
                    int[] shore = roads.harbour(from.getX() + dx * 400, from.getZ() + dz * 400);
                    if (shore != null && (best == null || Math.hypot(shore[0] - from.getX(), shore[1] - from.getZ()) < Math.hypot(best.getX() - from.getX(), best.getZ() - from.getZ()))) {
                        best = new BlockPos(shore[0], plan.ground(shore[0], shore[1]) + 1, shore[1]);
                    }
                }
            }
        }
        return best;
    }

    /** The middle of the nearest dwarven city, far down. */
    private static BlockPos city(Plan plan, BlockPos from) {
        int[] found = plan.nearestCity(from.getX(), from.getZ(), 12);
        return found == null ? null : new BlockPos(found[0], found[1] + 2, found[2]);
    }

    /** The top of the nearest mega mountain. */
    private static BlockPos mega(Plan plan, BlockPos from) {
        int apart = plan.shape().megaApart();
        BlockPos best = null;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int[] middle = plan.megaMountain(from.getX() + dx * apart, from.getZ() + dz * apart);
                if (middle != null && (best == null || Math.hypot(middle[0] - from.getX(), middle[1] - from.getZ()) < Math.hypot(best.getX() - from.getX(), best.getZ() - from.getZ()))) {
                    best = new BlockPos(middle[0], plan.groundQuick(middle[0], middle[1]), middle[1]);
                }
            }
        }
        if (best == null) {
            return null;
        }
        BlockPos top = best;
        for (int x = -240; x <= 240; x += 8) {
            for (int z = -240; z <= 240; z += 8) {
                int y = plan.groundQuick(best.getX() + x, best.getZ() + z);
                top = y > top.getY() ? new BlockPos(best.getX() + x, y, best.getZ() + z) : top;
            }
        }
        return top;
    }

    /** The highest land within 4000 blocks. */
    private static BlockPos peak(Plan plan, BlockPos from) {
        BlockPos best = null;
        for (int x = -4000; x <= 4000; x += 32) {
            for (int z = -4000; z <= 4000; z += 32) {
                int y = plan.groundQuick(from.getX() + x, from.getZ() + z);
                if (best == null || y > best.getY()) {
                    best = new BlockPos(from.getX() + x, y, from.getZ() + z);
                }
            }
        }
        return best;
    }

    /** The nearest place where water drops at least 15 blocks. */
    private static BlockPos waterfall(Plan plan, BlockPos from) {
        for (int far = 0; far < 2500; far += Tile.SIZE) {
            for (int side = -far; side <= far; side += Tile.SIZE) {
                int[][] places = {{side, -far}, {side, far}, {-far, side}, {far, side}};
                for (int[] place : places) {
                    int[] found = plan.waterfall(from.getX() + place[0], from.getZ() + place[1], 15);
                    if (found != null) {
                        return new BlockPos(found[0], found[1], found[2]);
                    }
                }
            }
        }
        return null;
    }
}
