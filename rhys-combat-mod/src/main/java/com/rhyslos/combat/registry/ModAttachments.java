package com.rhyslos.combat.registry;

import com.mojang.serialization.Codec;
import com.rhyslos.combat.Combat;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Combat.MOD_ID);

    /** Which patterns a player has studied, one bit for each. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> PATTERNS = ATTACHMENTS.register("patterns",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    /** The quiver a player wears. Emptied when it drops on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemStackHandler>> QUIVER = ATTACHMENTS.register("quiver",
            () -> AttachmentType.serializable(() -> new ItemStackHandler(1)).copyOnDeath().build());

    private ModAttachments() {
    }
}
