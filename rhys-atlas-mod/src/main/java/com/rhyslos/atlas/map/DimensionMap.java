package com.rhyslos.atlas.map;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** One world in an atlas. Every change gets a higher number, so a player's game only has to be told what's new. */
public final class DimensionMap {
    /** Drawn from hearsay, and replaced when someone goes there. */
    public static final int SKETCHED = 128;

    /** The number of the change in the upper three bytes, and the tile in the last one. */
    private final Long2IntOpenHashMap tiles = new Long2IntOpenHashMap();
    private final Long2ObjectOpenHashMap<int[]> roads = new Long2ObjectOpenHashMap<>();
    private final Map<String, Mark> marks = new LinkedHashMap<>();
    /** Marks that players have removed, so they don't come back from a friend's map. */
    private final Set<String> removed = new LinkedHashSet<>();
    private int changes;
    private int markChanges;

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

    public static String newKey() {
        return UUID.randomUUID().toString();
    }

    /** Makes a mark, or changes the one with the same key. */
    public boolean mark(Mark mark) {
        Mark old = marks.get(mark.key());
        if (mark.looksLike(old)) {
            return false;
        }
        marks.put(mark.key(), mark.withEdits(old == null ? mark.edits() : old.edits() + 1));
        markChanges++;
        return true;
    }

    public boolean unmark(String key) {
        Mark old = marks.remove(key);
        if (old == null) {
            return false;
        }
        if (old.isOwn()) {
            removed.add(key);
        }
        markChanges++;
        return true;
    }

    /** Copies everything from another map that isn't here yet. */
    public boolean add(DimensionMap other) {
        boolean tiles = addTiles(other, other.changedSince(0), false);
        return addMarks(other) || tiles;
    }

    /** Where something has changed after a change. */
    public long[] changedSince(int since) {
        return tiles.long2IntEntrySet().stream().filter(entry -> entry.getIntValue() >>> 8 > since).mapToLong(Long2IntMap.Entry::getLongKey).toArray();
    }

    /**
     * @param positions the only places to look at in the other map
     * @param onlySeen  leaves out what the other map only has from hearsay
     */
    public boolean addTiles(DimensionMap other, long[] positions, boolean onlySeen) {
        boolean changed = false;
        for (long position : positions) {
            ChunkPos pos = new ChunkPos(position);
            if (onlySeen && !other.isSeen(pos)) {
                continue;
            }
            if (!isSeen(pos)) {
                changed |= draw(pos, other.tile(pos), other.roads(pos), !other.isSeen(pos));
            } else if (roads(pos).length == 0) {
                changed |= drawRoad(pos, other.roads(pos));
            }
        }
        return changed;
    }

    /** The newest version of each mark wins, and what's been removed from one is removed from both. */
    public boolean addMarks(DimensionMap other) {
        boolean changed = false;
        for (String key : other.removed) {
            changed |= removed.add(key) | marks.remove(key) != null;
        }
        for (Mark mark : other.marks.values()) {
            Mark mine = marks.get(mark.key());
            if (!removed.contains(mark.key()) && (mine == null || mine.edits() < mark.edits())) {
                marks.put(mark.key(), mark);
                changed = true;
            }
        }
        if (changed) {
            markChanges++;
        }
        return changed;
    }

    /**
     * Only the marks players chose to share. If someone stops sharing a mark,
     * the others keep the one they have, and it doesn't come back changed.
     */
    public boolean addSharedMarks(DimensionMap other) {
        boolean changed = false;
        for (String key : other.removed) {
            if (marks.containsKey(key) && marks.get(key).shared()) {
                marks.remove(key);
                removed.add(key);
                changed = true;
            }
        }
        for (Mark mark : other.marks.values()) {
            Mark mine = marks.get(mark.key());
            if (mark.isOwn() && mark.shared() && !removed.contains(mark.key()) && (mine == null || mine.shared() && mine.edits() < mark.edits())) {
                marks.put(mark.key(), mark);
                changed = true;
            }
        }
        if (changed) {
            markChanges++;
        }
        return changed;
    }

    /** Villages and other places, but nothing that players have marked themselves. */
    public boolean addPlaces(DimensionMap other) {
        boolean changed = false;
        for (Mark mark : other.marks.values()) {
            Mark mine = marks.get(mark.key());
            if (!mark.isOwn() && (mine == null || mine.edits() < mark.edits())) {
                marks.put(mark.key(), mark);
                changed = true;
            }
        }
        if (changed) {
            markChanges++;
        }
        return changed;
    }

    public boolean hasPlaces() {
        return marks.values().stream().anyMatch(mark -> !mark.isOwn());
    }

    public boolean hasSharedMarks() {
        return marks.values().stream().anyMatch(Mark::shared);
    }

    /** Collects every tile that's newer than a change. */
    public void newerThan(int since, TileOutput output) {
        for (Long2IntMap.Entry entry : tiles.long2IntEntrySet()) {
            if (entry.getIntValue() >>> 8 > since) {
                output.accept(entry.getLongKey(), (byte) entry.getIntValue(), roads.get(entry.getLongKey()));
            }
        }
    }

    public interface TileOutput {
        /**
         * @param tile the number of the tile, and {@link #SKETCHED} if nobody has been there
         * @param road null when there's none
         */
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
        ListTag removedList = new ListTag();
        removed.forEach(key -> removedList.add(StringTag.valueOf(key)));
        tag.put("Removed", removedList);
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
        tag.getList("Removed", Tag.TAG_STRING).forEach(key -> map.removed.add(key.getAsString()));
        return map;
    }
}
