package com.rhyslos.villagers.registry;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.village.Ruins;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Villagers.MOD_ID);
    /** What has fallen down in a chunk of an abandoned village. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Ruins.Damage>> DAMAGE = ATTACHMENTS.register("damage",
            () -> AttachmentType.builder(() -> new Ruins.Damage(List.of(), 0)).serialize(Ruins.Damage.CODEC).build());

    private ModAttachments() {
    }
}
