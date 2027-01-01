package com.rhyslos.combat.armour;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ArmorItem;

import java.util.List;
import java.util.Locale;

/** What a piece of armour is made of. The numbers are the same as for whole armour in Minecraft and in the Blacksmithing mod. */
public enum ArmourMetal implements StringRepresentable {
    COPPER(1, 4, 3, 1, 0, 11, 0xF58F66), BRONZE(2, 5, 4, 2, 0, 14, 0xE8AD4B), IRON(2, 6, 5, 2, 0, 15, 0xEFEFF1), STEEL(3, 7, 5, 3, 1, 26, 0xB6C3D2),
    /** Only in leather, where it's the best there is. It's too brittle for a whole plate. */
    RHYCORIUM(3, 8, 6, 3, 2.5F, 42, 0x565964),
    MITHRIL(3, 8, 6, 3, 2, 45, 0xD4EEFF), SINANITE(3, 8, 6, 3, 2, 110, 0x64CBA1), NETHERITE(3, 8, 6, 3, 3, 37, 0x776669),
    /** Only found as whole armour. */
    GOLDEN(2, 5, 3, 1, 0, 7, 0xFFDF62), DIAMOND(3, 8, 6, 3, 2, 33, 0x7FF0E4);

    public static final Codec<ArmourMetal> CODEC = StringRepresentable.fromEnum(ArmourMetal::values);
    public static final StreamCodec<ByteBuf, ArmourMetal> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(ArmourMetal::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), ArmourMetal::ordinal);
    public static final List<ArmourMetal> FOR_MAIL = List.of(COPPER, BRONZE, IRON, STEEL, MITHRIL, SINANITE, NETHERITE);
    public static final List<ArmourMetal> FOR_LEATHER = List.of(COPPER, BRONZE, IRON, STEEL, RHYCORIUM, MITHRIL, SINANITE, NETHERITE);

    private final int helmet;
    private final int chest;
    private final int legs;
    private final int boots;
    public final float toughness;
    /** How long armour of it lasts, like in Minecraft's own numbers. */
    public final int life;
    /** Gives grey pictures their colour. */
    public final int colour;

    ArmourMetal(int helmet, int chest, int legs, int boots, float toughness, int life, int colour) {
        this.helmet = helmet;
        this.chest = chest;
        this.legs = legs;
        this.boots = boots;
        this.toughness = toughness;
        this.life = life;
        this.colour = 0xFF000000 | colour;
    }

    public int defence(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case LEGGINGS -> legs;
            case BOOTS -> boots;
            default -> chest;
        };
    }

    public boolean isFireproof() {
        return this == MITHRIL || this == SINANITE || this == NETHERITE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public Component title() {
        return Component.translatable("metal.rhys_combat." + id());
    }

    /** The metal that a name starts with, or null. */
    static ArmourMetal startOf(String path) {
        for (ArmourMetal metal : values()) {
            if (path.startsWith(metal.id() + "_")) {
                return metal;
            }
        }
        return null;
    }
}
