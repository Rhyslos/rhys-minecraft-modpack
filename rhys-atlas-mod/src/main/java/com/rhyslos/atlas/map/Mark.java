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
 */
public record Mark(String key, String kind, String name, int x, int z, int edits) {
    /** The ones players can choose between. The order is the same as in gui/map/marks.png, which has the others after them. */
    public static final List<String> KINDS = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question");
    public static final List<String> PICTURES = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question", "village", "ruin", "inn", "grand_master", "player");
    public static final int LONGEST_NAME = 32;

    public static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Mark::key, ByteBufCodecs.STRING_UTF8, Mark::kind, ByteBufCodecs.STRING_UTF8, Mark::name,
            ByteBufCodecs.VAR_INT, Mark::x, ByteBufCodecs.VAR_INT, Mark::z, ByteBufCodecs.VAR_INT, Mark::edits, Mark::new);

    public Mark(String key, String kind, String name, int x, int z) {
        this(key, kind, name, x, z, 0);
    }

    Mark withEdits(int edits) {
        return new Mark(key, kind, name, x, z, edits);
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
        return tag;
    }

    static Mark load(CompoundTag tag) {
        String key = tag.getString("Key");
        Mark mark = new Mark(key, tag.getString("Kind"), tag.getString("Name"), tag.getInt("X"), tag.getInt("Z"), tag.getInt("Edits"));
        // The first atlases only counted their marks, so different ones could end up with the same number.
        return key.chars().allMatch(Character::isDigit) ? new Mark("old " + mark.kind + " " + mark.name + " " + mark.x + " " + mark.z, mark.kind, mark.name, mark.x, mark.z, mark.edits) : mark;
    }
}
