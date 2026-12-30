package com.rhyslos.villagers.dialogue;

import com.rhyslos.villagers.Villagers;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.function.Consumer;

/**
 * What a villager says, and what can be answered. With an empty text the conversation is over.
 *
 * @param step goes up each time, so an answer to something older is ignored
 */
public record DialoguePayload(int villager, String about, String text, List<String> replies, int step) implements CustomPacketPayload {
    public static final Type<DialoguePayload> TYPE = new Type<>(Villagers.id("dialogue"));
    public static final StreamCodec<ByteBuf, DialoguePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DialoguePayload::villager, ByteBufCodecs.STRING_UTF8, DialoguePayload::about, ByteBufCodecs.STRING_UTF8, DialoguePayload::text,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DialoguePayload::replies, ByteBufCodecs.VAR_INT, DialoguePayload::step, DialoguePayload::new);

    /** Set by the player's own game, to open the screen. */
    public static Consumer<DialoguePayload> onReceived = payload -> {
    };

    @Override
    public Type<DialoguePayload> type() {
        return TYPE;
    }
}
