package com.rhyslos.atlas.map;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Something drawn on top of the land.
 *
 * @param key   unique for the ones players make, and the name of the place for the others
 * @param kind  which picture it has
 * @param edits how many times it has been changed, so the newest one wins when maps are put together
 * @param shared whether the party gets it too, also when they don't share the rest of the map
 */
public record Mark(String key, String kind, String name, int x, int z, int edits, boolean shared) {
    /** The ones players can choose between. The order is the same as in gui/map/marks.png, which has the others after them. */
    public static final List<String> KINDS = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question");
    public static final List<String> PICTURES = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question", "village", "ruin", "inn", "grand_master", "player");
    public static final int LONGEST_NAME = 32;

    public static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Mark::key, ByteBufCodecs.STRING_UTF8, Mark::kind, ByteBufCodecs.STRING_UTF8, Mark::name,
            Place.CODEC, Mark::place, ByteBufCodecs.VAR_INT, Mark::edits, ByteBufCodecs.BOOL, Mark::shared,
            (key, kind, name, place, edits, shared) -> new Mark(key, kind, name, place.x, place.z, edits, shared));

    /** Only here because a message can't have more than six parts. */
    private record Place(int x, int z) {
        static final StreamCodec<ByteBuf, Place> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Place::x, ByteBufCodecs.VAR_INT, Place::z, Place::new);
    }

    private Place place() {
        return new Place(x, z);
    }

    public Mark(String key, String kind, String name, int x, int z) {
        this(key, kind, name, x, z, 0, false);
    }

    Mark withEdits(int edits) {
        return new Mark(key, kind, name, x, z, edits, shared);
    }

    public Mark withKey(String key) {
        return new Mark(key, kind, name, x, z, edits, shared);
    }

    public Mark withKind(String kind) {
        return new Mark(key, kind, name, x, z, edits, shared);
    }

    public Mark withName(String name) {
        return new Mark(key, kind, name, x, z, edits, shared);
    }

    public Mark withShared(boolean shared) {
        return new Mark(key, kind, name, x, z, edits, shared);
    }

    boolean looksLike(Mark other) {
        return other != null && withEdits(0).equals(other.withEdits(0));
    }

    /** Made by a player, so players can also remove it. */
    public boolean isOwn() {
        return KINDS.contains(kind);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Key", key);
        tag.putString("Kind", kind);
        tag.putString("Name", name);
        tag.putInt("X", x);
        tag.putInt("Z", z);
        tag.putInt("Edits", edits);
        tag.putBoolean("Shared", shared);
        return tag;
    }

    static Mark load(CompoundTag tag) {
        String key = tag.getString("Key");
        Mark mark = new Mark(key, tag.getString("Kind"), tag.getString("Name"), tag.getInt("X"), tag.getInt("Z"), tag.getInt("Edits"), tag.getBoolean("Shared"));
        // The first atlases only counted their marks, so different ones could end up with the same number.
        return key.chars().allMatch(Character::isDigit) ? mark.withKey("old " + mark.kind + " " + mark.name + " " + mark.x + " " + mark.z) : mark;
    }
}
