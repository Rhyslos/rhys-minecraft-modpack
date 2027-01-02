package com.rhyslos.rhylib.shared;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lets mods with villages and roads get them onto maps, and lets cartographers work on atlases. */
public final class Cartography {
    /**
     * Something worth drawing on a map.
     *
     * @param key  stays the same for the same place, even if its name changes
     * @param kind which picture it gets: village, ruin, inn or grand_master
     */
    public record Landmark(String key, String kind, String name, BlockPos pos) {
    }

    /** A mod that knows about places in the world. */
    public interface Source {
        List<Landmark> landmarks(ServerLevel level, BlockPos near);

        /** Pieces of road through a chunk, each packed by {@link #piece}. Null if they aren't worked out yet, and then it's fine to ask again later. */
        int[] roads(ServerLevel level, ChunkPos chunk);
    }

    /** What the atlas mod can do for others. */
    public interface Atlases {
        /** How many different maps this player carries. */
        int count(ServerPlayer player);

        /** Whether this server lets atlases be linked. */
        boolean canLink();

        /** Gives the player another atlas with the same content. */
        boolean copy(ServerPlayer player);

        /** Makes every atlas the player carries show the same map from now on. */
        boolean link(ServerPlayer player);

        /** Sketches a stretch of land nobody has walked yet. */
        void sketch(ServerPlayer player, ServerLevel level, Map<ChunkPos, int[]> way, List<Landmark> landmarks);

        void mark(ServerPlayer player, ServerLevel level, Landmark landmark);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();
    private static Atlases atlases;

    private Cartography() {
    }

    public static void add(Source source) {
        SOURCES.add(source);
    }

    public static void setAtlases(Atlases working) {
        atlases = working;
    }

    /** Null when the atlas mod isn't installed. */
    public static Atlases atlases() {
        return atlases;
    }

    public static List<Landmark> landmarks(ServerLevel level, BlockPos near) {
        List<Landmark> all = new ArrayList<>();
        SOURCES.forEach(source -> all.addAll(source.landmarks(level, near)));
        return all;
    }

    public static int[] roads(ServerLevel level, ChunkPos chunk) {
        int[] all = {};
        for (Source source : SOURCES) {
            int[] some = source.roads(level, chunk);
            if (some == null) {
                return null;
            }
            if (some.length > 0) {
                int before = all.length;
                all = Arrays.copyOf(all, before + some.length);
                System.arraycopy(some, 0, all, before, some.length);
            }
        }
        return all;
    }

    /** A straight piece of road inside one chunk, from one spot to another. */
    public static int piece(int fromX, int fromZ, int toX, int toZ) {
        return (fromX & 15) << 12 | (fromZ & 15) << 8 | (toX & 15) << 4 | toZ & 15;
    }
}
