package com.rhyslos.survival.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.food.Diet;
import com.rhyslos.survival.temperature.BodyTemperature;
import com.rhyslos.survival.water.Thirst;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Survival.MOD_ID);

    private static final Codec<LongOpenHashSet> POSITIONS = Codec.LONG.listOf()
            .xmap(list -> new LongOpenHashSet(list), set -> new ArrayList<>(set));

    /** The positions in a chunk where a player placed a log, so buildings are never treated as trees. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LongOpenHashSet>> PLACED_LOGS = ATTACHMENTS.register("placed_logs",
            () -> AttachmentType.<LongOpenHashSet>builder(() -> new LongOpenHashSet()).serialize(POSITIONS).build());

    /** Not kept after death, so you come back comfortable and dry. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BodyTemperature>> BODY_TEMPERATURE = ATTACHMENTS.register("body_temperature",
            () -> AttachmentType.<BodyTemperature>builder(() -> new BodyTemperature(0, 0)).serialize(BodyTemperature.CODEC).build());

    /** Not kept after death either. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Thirst>> THIRST = ATTACHMENTS.register("thirst",
            () -> AttachmentType.<Thirst>builder(() -> new Thirst(Thirst.MAX, 0)).serialize(Thirst.CODEC).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Diet>> DIET = ATTACHMENTS.register("diet",
            () -> AttachmentType.<Diet>builder(() -> new Diet(List.of())).serialize(Diet.CODEC).copyOnDeath().build());

    /** The backpack and pouch a player wears. Emptied when they drop on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Bags>> BAGS = ATTACHMENTS.register("bags",
            () -> AttachmentType.<Bags>builder(() -> new Bags(ItemStack.EMPTY, ItemStack.EMPTY)).serialize(Bags.CODEC).copyOnDeath().build());

    private ModAttachments() {
    }
}
