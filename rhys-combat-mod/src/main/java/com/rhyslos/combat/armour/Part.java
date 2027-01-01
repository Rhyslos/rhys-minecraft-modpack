package com.rhyslos.combat.armour;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** One piece of a suit of armour: what it is, its shape and its metal. */
public record Part(Piece piece, String shape, ArmourMetal metal) {
    public static final Codec<Part> CODEC = RecordCodecBuilder.create(part -> part.group(
            Piece.CODEC.fieldOf("piece").forGetter(Part::piece),
            Codec.STRING.fieldOf("shape").forGetter(Part::shape),
            ArmourMetal.CODEC.fieldOf("metal").forGetter(Part::metal)).apply(part, Part::new));
    public static final StreamCodec<ByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
            Piece.STREAM_CODEC, Part::piece, ByteBufCodecs.STRING_UTF8, Part::shape, ArmourMetal.STREAM_CODEC, Part::metal, Part::new);

    public Kind kind() {
        return Piece.kindOf(shape);
    }

    public static Component shapeName(Piece piece, String shape) {
        return Component.translatable("shape.rhys_combat." + piece.getSerializedName() + "." + shape);
    }

    public Component title() {
        return Component.translatable("armour.rhys_combat.part", shapeName(piece, shape), metal.title());
    }
}
