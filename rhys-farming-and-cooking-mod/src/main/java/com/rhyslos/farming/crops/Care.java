package com.rhyslos.farming.crops;

import com.mojang.serialization.Codec;
import com.rhyslos.farming.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.List;

/** Remembers how well each crop in a chunk has been looked after, from the moment it was planted. */
public class Care {
    public static final Codec<Care> CODEC = Codec.LONG.listOf().xmap(Care::read, Care::write);

    /** For each spot, how often it was fine in the upper half, and how often it wasn't in the lower half. */
    private final Long2IntOpenHashMap spots = new Long2IntOpenHashMap();

    private static Care read(List<Long> numbers) {
        Care care = new Care();
        for (int i = 0; i + 1 < numbers.size(); i += 2) {
            care.spots.put(numbers.get(i).longValue(), numbers.get(i + 1).intValue());
        }
        return care;
    }

    private List<Long> write() {
        List<Long> numbers = new ArrayList<>();
        spots.forEach((spot, count) -> {
            numbers.add(spot);
            numbers.add((long) count);
        });
        return numbers;
    }

    public static void remember(Level level, BlockPos pos, boolean good) {
        ChunkAccess chunk = level.getChunk(pos);
        Care care = chunk.getData(ModAttachments.CARE);
        int count = care.spots.get(pos.asLong());
        int fine = count >> 16;
        int bad = count & 0xFFFF;
        if (fine + bad < 5000) {
            care.spots.put(pos.asLong(), good ? fine + 1 << 16 | bad : fine << 16 | bad + 1);
            chunk.setUnsaved(true);
        }
    }

    /** From 0 for neglected to 1 for perfect, and forgets it. Crops nobody has kept an eye on are in the middle. */
    public static float finish(Level level, BlockPos pos) {
        ChunkAccess chunk = level.getChunk(pos);
        int count = chunk.getData(ModAttachments.CARE).spots.remove(pos.asLong());
        chunk.setUnsaved(true);
        int fine = count >> 16;
        int bad = count & 0xFFFF;
        return fine + bad == 0 ? 0.5F : fine / (float) (fine + bad);
    }
}
