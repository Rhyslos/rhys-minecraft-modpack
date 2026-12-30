package com.rhyslos.survival.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.survival.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * How fresh something is. Two of them count as equal when the stage is the same, whatever the time says, so food in
 * the same stage still stacks.
 *
 * @param time    when this stage started, or how old it is in this stage if it's stopped
 * @param stopped whether it's kept somewhere it doesn't get older
 */
public record Freshness(Stage stage, long time, boolean stopped) {
    public static final Codec<Freshness> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Stage.CODEC.fieldOf("stage").forGetter(Freshness::stage),
            Codec.LONG.optionalFieldOf("time", 0L).forGetter(Freshness::time),
            Codec.BOOL.optionalFieldOf("stopped", false).forGetter(Freshness::stopped)
    ).apply(instance, Freshness::new));
    public static final StreamCodec<ByteBuf, Freshness> STREAM_CODEC = StreamCodec.composite(
            Stage.STREAM_CODEC, Freshness::stage,
            ByteBufCodecs.VAR_LONG, Freshness::time,
            ByteBufCodecs.BOOL, Freshness::stopped,
            Freshness::new);

    public enum Stage implements StringRepresentable {
        FRESH, STALE, ROTTEN,
        // These never rot.
        SALTED, SMOKED, DRIED;

        public static final Codec<Stage> CODEC = StringRepresentable.fromEnum(Stage::values);
        public static final StreamCodec<ByteBuf, Stage> STREAM_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Stage::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Stage::ordinal);

        public boolean isPreserved() {
            return this == SALTED || this == SMOKED || this == DRIED;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static Stage stageOf(ItemStack stack) {
        Freshness freshness = stack.get(ModComponents.FRESHNESS);
        return freshness == null ? Stage.FRESH : freshness.stage;
    }

    public static boolean isRotten(ItemStack stack) {
        return stageOf(stack) == Stage.ROTTEN;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Freshness freshness && freshness.stage == stage;
    }

    @Override
    public int hashCode() {
        return stage.hashCode();
    }
}
