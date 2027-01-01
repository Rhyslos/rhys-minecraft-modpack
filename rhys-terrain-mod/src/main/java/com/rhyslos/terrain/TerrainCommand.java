package com.rhyslos.terrain;

import com.mojang.brigadier.CommandDispatcher;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** /terrain peak and /terrain waterfall find the best places nearby, also where nobody has been. For operators. */
final class TerrainCommand {
    private TerrainCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("terrain").requires(source -> source.hasPermission(2))
                .then(Commands.literal("peak").executes(context -> find(context.getSource(), true)))
                .then(Commands.literal("waterfall").executes(context -> find(context.getSource(), false))));
    }

    private static int find(CommandSourceStack source, boolean peak) {
        WorldPlan world = WorldPlan.current();
        if (world == null) {
            source.sendFailure(Component.translatable("commands.rhys_terrain.other_world"));
            return 0;
        }
        BlockPos from = BlockPos.containing(source.getPosition());
        Util.backgroundExecutor().execute(() -> {
            BlockPos found = peak ? peak(world.plan(), from) : waterfall(world.plan(), from);
            source.getServer().execute(() -> {
                if (found == null) {
                    source.sendFailure(Component.translatable("commands.rhys_terrain.nothing"));
                } else {
                    source.sendSuccess(() -> Component.translatable(peak ? "commands.rhys_terrain.peak" : "commands.rhys_terrain.waterfall", found.getX(), found.getY(), found.getZ()), false);
                }
            });
        });
        return 1;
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
