package com.rhyslos.atlas.map;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Something drawn on top of the land.
 *
 * @param key  a number for the ones players make, and the name of the place for the others
 * @param kind which picture it has
 */
public record Mark(String key, String kind, String name, int x, int z) {
    /** The ones players can choose between. The order is the same as in gui/map/marks.png, which has the others after them. */
    public static final List<String> KINDS = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question");
    public static final List<String> PICTURES = List.of("cross", "house", "flag", "star", "skull", "chest", "pickaxe", "anchor", "heart", "question", "village", "ruin", "inn", "grand_master", "player");
    public static final int LONGEST_NAME = 32;

    public static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Mark::key, ByteBufCodecs.STRING_UTF8, Mark::kind, ByteBufCodecs.STRING_UTF8, Mark::name,
            ByteBufCodecs.VAR_INT, Mark::x, ByteBufCodecs.VAR_INT, Mark::z, Mark::new);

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
        return tag;
    }

    static Mark load(CompoundTag tag) {
        return new Mark(tag.getString("Key"), tag.getString("Kind"), tag.getString("Name"), tag.getInt("X"), tag.getInt("Z"));
    }
}
