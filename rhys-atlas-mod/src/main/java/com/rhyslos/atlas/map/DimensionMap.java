package com.rhyslos.atlas.map;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** One world in an atlas. Every change gets a higher number, so a player's game only has to be told what's new. */
public final class DimensionMap {
    /** Drawn from hearsay, and replaced when someone goes there. */
    private static final int SKETCHED = 128;

    /** The number of the change in the upper three bytes, and the tile in the last one. */
    private final Long2IntOpenHashMap tiles = new Long2IntOpenHashMap();
    private final Long2ObjectOpenHashMap<int[]> roads = new Long2ObjectOpenHashMap<>();
    private final Map<String, Mark> marks = new LinkedHashMap<>();
    private int changes;
    private int markChanges;
    private int nextMark = 1;

    public int changes() {
        return changes;
    }

    public int markChanges() {
        return markChanges;
    }

    public int size() {
        return tiles.size();
    }

    public MapTile tile(ChunkPos pos) {
        return MapTile.of(tiles.get(pos.toLong()) & 127);
    }

    /** Whether someone has really been here. */
    public boolean isSeen(ChunkPos pos) {
        int value = tiles.get(pos.toLong());
        return value != 0 && (value & SKETCHED) == 0;
    }

    public int[] roads(ChunkPos pos) {
        return roads.getOrDefault(pos.toLong(), new int[0]);
    }

    public Map<String, Mark> marks() {
        return marks;
    }

    /** Returns whether anything changed. */
    public boolean draw(ChunkPos pos, MapTile tile, int[] road, boolean sketched) {
        if (sketched && isSeen(pos)) {
            return drawRoad(pos, road);
        }
        int value = tile.ordinal() | (sketched ? SKETCHED : 0);
        // A road that's drawn stays, even if the land around it changes.
        int[] both = road.length == 0 ? roads(pos) : road;
        if (tiles.containsKey(pos.toLong()) && (tiles.get(pos.toLong()) & 255) == value && Arrays.equals(both, roads(pos))) {
            return false;
        }
        changes++;
        tiles.put(pos.toLong(), changes << 8 | value);
        if (both.length > 0) {
            roads.put(pos.toLong(), both);
        }
        return true;
    }

    private boolean drawRoad(ChunkPos pos, int[] road) {
        if (road.length == 0 || Arrays.equals(road, roads(pos))) {
            return false;
        }
        changes++;
        tiles.put(pos.toLong(), changes << 8 | tiles.get(pos.toLong()) & 255);
        roads.put(pos.toLong(), road);
        return true;
    }

    public String newKey() {
        return String.valueOf(nextMark++);
    }

    public boolean mark(Mark mark) {
        if (mark.equals(marks.put(mark.key(), mark))) {
            return false;
        }
        markChanges++;
        return true;
    }

    public boolean unmark(String key) {
        if (marks.remove(key) == null) {
            return false;
        }
        markChanges++;
        return true;
    }

    /** Copies everything from another map that isn't here yet. */
    public void add(DimensionMap other) {
        for (Long2IntMap.Entry entry : other.tiles.long2IntEntrySet()) {
            ChunkPos pos = new ChunkPos(entry.getLongKey());
            if (!isSeen(pos)) {
                draw(pos, MapTile.of(entry.getIntValue() & 127), other.roads(pos), (entry.getIntValue() & SKETCHED) != 0);
            } else {
                drawRoad(pos, roads(pos).length == 0 ? other.roads(pos) : new int[0]);
            }
        }
        for (Mark mark : other.marks.values()) {
            if (!mark.isOwn()) {
                mark(mark);
            } else if (marks.values().stream().noneMatch(mine -> mine.kind().equals(mark.kind()) && mine.name().equals(mark.name()) && mine.x() == mark.x() && mine.z() == mark.z())) {
                mark(new Mark(newKey(), mark.kind(), mark.name(), mark.x(), mark.z()));
            }
        }
    }

    /** Collects every tile that's newer than a change. */
    public void newerThan(int since, TileOutput output) {
        for (Long2IntMap.Entry entry : tiles.long2IntEntrySet()) {
            if (entry.getIntValue() >>> 8 > since) {
                output.accept(entry.getLongKey(), (byte) (entry.getIntValue() & 127), roads.get(entry.getLongKey()));
            }
        }
    }

    public interface TileOutput {
        /** @param road null when there's none */
        void accept(long pos, byte tile, int[] road);
    }

    // Saving

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        long[] positions = new long[tiles.size()];
        int[] values = new int[tiles.size()];
        int i = 0;
        for (Long2IntMap.Entry entry : tiles.long2IntEntrySet()) {
            positions[i] = entry.getLongKey();
            values[i++] = entry.getIntValue();
        }
        tag.putLongArray("Positions", positions);
        tag.putIntArray("Tiles", values);
        ListTag roadList = new ListTag();
        for (Long2ObjectMap.Entry<int[]> entry : roads.long2ObjectEntrySet()) {
            CompoundTag road = new CompoundTag();
            road.putLong("Pos", entry.getLongKey());
            road.putIntArray("Pieces", entry.getValue());
            roadList.add(road);
        }
        tag.put("Roads", roadList);
        ListTag markList = new ListTag();
        marks.values().forEach(mark -> markList.add(mark.save()));
        tag.put("Marks", markList);
        tag.putInt("Changes", changes);
        tag.putInt("MarkChanges", markChanges);
        tag.putInt("NextMark", nextMark);
        return tag;
    }

    static DimensionMap load(CompoundTag tag) {
        DimensionMap map = new DimensionMap();
        long[] positions = tag.getLongArray("Positions");
        int[] values = tag.getIntArray("Tiles");
        for (int i = 0; i < Math.min(positions.length, values.length); i++) {
            map.tiles.put(positions[i], values[i]);
        }
        tag.getList("Roads", Tag.TAG_COMPOUND).forEach(entry -> map.roads.put(((CompoundTag) entry).getLong("Pos"), ((CompoundTag) entry).getIntArray("Pieces")));
        tag.getList("Marks", Tag.TAG_COMPOUND).forEach(entry -> {
            Mark mark = Mark.load((CompoundTag) entry);
            map.marks.put(mark.key(), mark);
        });
        map.changes = tag.getInt("Changes");
        map.markChanges = tag.getInt("MarkChanges");
        map.nextMark = tag.getInt("NextMark");
        return map;
    }
}
