package com.rhyslos.blacksmithing.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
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

import java.util.Arrays;
import java.util.List;

/**
 * A piece being hammered.
 *
 * @param made   what it turns into
 * @param look   the shape the metal gets, like a blade for a sword
 * @param needed how many hits it takes
 * @param total  all hits added up, each from 0 to 1
 * @param repair whether it's old gear being fixed
 * @param cold   how many hits it got while it was too cold, since it was last heated
 */
public record Work(ItemContainerContents made, Item look, Metal metal, int hits, int needed, float total, boolean repair, int cold) {
    private static final StreamCodec<RegistryFriendlyByteBuf, Item> LOOK = ByteBufCodecs.registry(Registries.ITEM);
    /** How much of the whole a bad hit on cold metal takes away. */
    private static final float COLD_COSTS = 0.15F;
    public static final Codec<Work> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.fieldOf("made").forGetter(Work::made),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("look").forGetter(Work::look),
            Codec.STRING.xmap(Work::readMetal, Metal::name).fieldOf("metal").forGetter(Work::metal),
            Codec.INT.fieldOf("hits").forGetter(Work::hits),
            Codec.INT.optionalFieldOf("needed", 5).forGetter(Work::needed),
            Codec.FLOAT.fieldOf("total").forGetter(Work::total),
            Codec.BOOL.fieldOf("repair").forGetter(Work::repair),
            Codec.INT.optionalFieldOf("cold", 0).forGetter(Work::cold)).apply(instance, Work::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Work> STREAM_CODEC = StreamCodec.of((buffer, work) -> {
        ItemContainerContents.STREAM_CODEC.encode(buffer, work.made);
        LOOK.encode(buffer, work.look);
        buffer.writeEnum(work.metal);
        buffer.writeVarInt(work.hits);
        buffer.writeVarInt(work.needed);
        buffer.writeFloat(work.total);
        buffer.writeBoolean(work.repair);
        buffer.writeVarInt(work.cold);
    }, buffer -> new Work(ItemContainerContents.STREAM_CODEC.decode(buffer), LOOK.decode(buffer), buffer.readEnum(Metal.class),
            buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(), buffer.readBoolean(), buffer.readVarInt()));

    public static ItemStack start(ItemStack made, Item look, Metal metal, int hits, boolean repair, Hot hot) {
        ItemStack piece = new ItemStack(ModItems.UNFINISHED_PIECE.get());
        piece.set(ModComponents.WORK, new Work(ItemContainerContents.fromItems(List.of(made)), look, metal, 0, hits, 0, repair, 0));
        piece.set(ModComponents.HOT, hot);
        return piece;
    }

    /** Bad saved data shouldn't break a whole chunk. */
    private static Metal readMetal(String name) {
        return Arrays.stream(Metal.values()).filter(metal -> metal.name().equals(name)).findFirst().orElse(Metal.IRON);
    }

    public ItemStack result() {
        return made.copyOne();
    }

    /** How many hits something takes with the current settings. */
    public static int withSettings(int hits) {
        return Math.max((int) Math.round(hits * BlacksmithingConfig.HITS_MULTIPLIER.get()), 1);
    }

    public boolean isDone() {
        return hits >= needed();
    }

    public Work hit(float score) {
        return new Work(made, look, metal, hits + 1, needed, total + score, repair, cold);
    }

    /** Whether the next hit on cold metal is forgiven, if it's a perfect one. */
    private boolean isForgiven(float score) {
        return cold < BlacksmithingConfig.FREE_COLD_HITS.get() && score >= Quality.PERFECT;
    }

    /** Cold metal cracks. A couple of perfect hits are fine, and after that each one makes the result a step worse or so. */
    public Work coldHit(float score) {
        return new Work(made, look, metal, hits + 1, needed, total + score - (isForgiven(score) ? 0 : COLD_COSTS * needed()), repair, cold + 1);
    }

    /** Fresh from the fire, the cold hits are forgotten. What they cost isn't. */
    public Work reheated() {
        return cold == 0 ? this : new Work(made, look, metal, hits, needed, total, repair, 0);
    }

    /** The finished thing, still as hot as the piece was. */
    public ItemStack finish(Hot hot) {
        ItemStack stack = result();
        if (repair) {
            return stack;
        }
        if (Shape.isPart(stack) || Metal.ofGear(stack) != null && !stack.is(ModItems.SMITHING_HAMMER)) {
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
