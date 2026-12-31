package com.rhyslos.blacksmithing.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/**
 * A piece being hammered.
 *
 * @param made   what it turns into
 * @param look   the shape the metal gets, like a blade for a sword
 * @param total  all hits added up, each from 0 to 1
 * @param repair whether it's old gear being fixed
 */
public record Work(ItemContainerContents made, Item look, Metal metal, int hits, float total, boolean repair) {
    public static final Codec<Work> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.fieldOf("made").forGetter(Work::made),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("look").forGetter(Work::look),
            Codec.STRING.xmap(name -> Metal.valueOf(name), Metal::name).fieldOf("metal").forGetter(Work::metal),
            Codec.INT.fieldOf("hits").forGetter(Work::hits),
            Codec.FLOAT.fieldOf("total").forGetter(Work::total),
            Codec.BOOL.fieldOf("repair").forGetter(Work::repair)).apply(instance, Work::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Work> STREAM_CODEC = StreamCodec.composite(
            ItemContainerContents.STREAM_CODEC, Work::made,
            ByteBufCodecs.registry(Registries.ITEM), Work::look,
            ByteBufCodecs.VAR_INT.map(i -> Metal.values()[i], Metal::ordinal), Work::metal,
            ByteBufCodecs.VAR_INT, Work::hits,
            ByteBufCodecs.FLOAT, Work::total,
            ByteBufCodecs.BOOL, Work::repair,
            Work::new);

    public static ItemStack start(ItemStack made, Item look, Metal metal, boolean repair, Hot hot) {
        ItemStack piece = new ItemStack(ModItems.UNFINISHED_PIECE.get());
        piece.set(ModComponents.WORK, new Work(ItemContainerContents.fromItems(List.of(made)), look, metal, 0, 0, repair));
        piece.set(ModComponents.HOT, hot);
        return piece;
    }

    public ItemStack result() {
        return made.copyOne();
    }

    public int needed() {
        return repair ? BlacksmithingConfig.REPAIR_HITS.get() : BlacksmithingConfig.HITS.get();
    }

    public boolean isDone() {
        return hits >= needed();
    }

    public Work hit(float score) {
        return new Work(made, look, metal, hits + 1, total + score, repair);
    }

    /** The finished thing, still as hot as the piece was. */
    public ItemStack finish(Hot hot) {
        ItemStack stack = result();
        if (repair) {
            return stack;
        }
        if (Metal.ofGear(stack) != null && !stack.is(ModItems.SMITHING_HAMMER)) {
            Quality quality = Quality.fromHits(total / needed());
            stack.set(ModComponents.QUALITY, hot == null ? quality.worse() : quality);
        }
        if (hot == null) {
            Hot.settle(stack);
        } else {
            stack.set(ModComponents.HOT, hot);
        }
        return stack;
    }
}
