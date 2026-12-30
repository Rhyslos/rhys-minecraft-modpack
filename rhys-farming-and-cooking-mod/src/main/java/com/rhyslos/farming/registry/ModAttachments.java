package com.rhyslos.farming.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.farming.Farming;
import com.rhyslos.farming.crops.Care;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Farming.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Care>> CARE = ATTACHMENTS.register("care", () -> AttachmentType.<Care>builder(() -> new Care()).serialize(Care.CODEC).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> DRUNK = ATTACHMENTS.register("drunk", () -> AttachmentType.<Float>builder(() -> 0F).serialize(Codec.FLOAT).build());

    private ModAttachments() {
    }
}
