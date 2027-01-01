package com.rhyslos.combat.armour;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ArmorItem;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The pieces that armour is made of, and the shapes each of them can have. The first shape is the one anybody can make. */
public enum Piece implements StringRepresentable {
    HELMET(ArmorItem.Type.HELMET, 0.75F, "nasal_helm", "mail_coif", "rangers_hood"),
    /** Strapped to a metal helmet. It doesn't show, because every shape already has what it needs. */
    VISOR(ArmorItem.Type.HELMET, 0.25F, "visor", "visor", "visor"),
    BREASTPLATE(ArmorItem.Type.CHESTPLATE, 0.5F, "plain", "mail_shirt", "brigandine"),
    PAULDRONS(ArmorItem.Type.CHESTPLATE, 0.25F, "round", "mail_sleeves", "archers_caps"),
    GAUNTLETS(ArmorItem.Type.CHESTPLATE, 0.25F, "plain", "mail_gloves", "bracers"),
    CUISSES(ArmorItem.Type.LEGGINGS, 0.6F, "plain", "mail_leggings", "leather_and_plates"),
    GREAVES(ArmorItem.Type.LEGGINGS, 0.4F, "plain", "mail_stockings", "leather_wraps"),
    BOOTS(ArmorItem.Type.BOOTS, 1, "round", "round", "soft_boots");

    private static final List<String> MAIL = List.of("mail_coif", "mail_shirt", "mail_sleeves", "mail_gloves", "mail_leggings", "mail_stockings");
    private static final List<String> LEATHER = List.of("rangers_hood", "brigandine", "one_shouldered", "lamellar", "hardened_leather", "archers_caps", "one_shoulder", "bracers", "leather_and_plates", "leather_wraps", "soft_boots");

    public static final Codec<Piece> CODEC = StringRepresentable.fromEnum(Piece::values);
    public static final StreamCodec<ByteBuf, Piece> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Piece::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), Piece::ordinal);

    public final ArmorItem.Type armour;
    /** How big a part of the whole armour it is. */
    public final float share;
    private final String plate;
    private final String mail;
    private final String leather;

    Piece(ArmorItem.Type armour, float share, String plate, String mail, String leather) {
        this.armour = armour;
        this.share = share;
        this.plate = plate;
        this.mail = mail;
        this.leather = leather;
    }

    public static List<Piece> of(ArmorItem.Type armour) {
        return Arrays.stream(values()).filter(piece -> piece.armour == armour).toList();
    }

    /** The one nothing holds together without. */
    public boolean isMain() {
        return of(armour).getFirst() == this;
    }

    public String basicShape(Kind kind) {
        return kind == Kind.MAIL ? mail : kind == Kind.LEATHER ? leather : plate;
    }

    public static Kind kindOf(String shape) {
        return MAIL.contains(shape) ? Kind.MAIL : LEATHER.contains(shape) ? Kind.LEATHER : Kind.PLATE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
