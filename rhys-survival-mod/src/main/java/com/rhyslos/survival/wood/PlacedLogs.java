package com.rhyslos.survival.wood;

import com.rhyslos.survival.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** Remembers which logs were placed by players. */
public final class PlacedLogs {
    private PlacedLogs() {
    }

    public static boolean contains(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        return chunk.hasData(ModAttachments.PLACED_LOGS) && chunk.getData(ModAttachments.PLACED_LOGS).contains(pos.asLong());
    }

    public static void add(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getData(ModAttachments.PLACED_LOGS).add(pos.asLong())) {
            chunk.setUnsaved(true);
        }
    }

    public static void remove(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.hasData(ModAttachments.PLACED_LOGS) && chunk.getData(ModAttachments.PLACED_LOGS).remove(pos.asLong())) {
            chunk.setUnsaved(true);
        }
    }
}
