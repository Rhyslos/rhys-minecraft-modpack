package com.rhyslos.combat.armour;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.registry.ModAttachments;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.rhyslos.combat.armour.Piece.BOOTS;
import static com.rhyslos.combat.armour.Piece.BREASTPLATE;
import static com.rhyslos.combat.armour.Piece.CUISSES;
import static com.rhyslos.combat.armour.Piece.GAUNTLETS;
import static com.rhyslos.combat.armour.Piece.GREAVES;
import static com.rhyslos.combat.armour.Piece.HELMET;
import static com.rhyslos.combat.armour.Piece.PAULDRONS;

/** Drawings of armour. Study one and you can make the shapes on it, and then give it to a friend. */
public enum Pattern {
    SOLDIERS(Map.of(HELMET, List.of("kettle_hat", "barbute"), PAULDRONS, List.of("layered"), GAUNTLETS, List.of("layered"), GREAVES, List.of("splinted"), BOOTS, List.of("layered"))),
    NORTHERN(Map.of(HELMET, List.of("spectacle_helm"), BREASTPLATE, List.of("scale"), PAULDRONS, List.of("scale"), CUISSES, List.of("scale"), GREAVES, List.of("scale"))),
    KNIGHTS(Map.of(HELMET, List.of("great_helm", "bascinet"), BREASTPLATE, List.of("ridged"), GAUNTLETS, List.of("hourglass"), CUISSES, List.of("winged_knees"), GREAVES, List.of("ridged"), BOOTS, List.of("pointed", "spurred"))),
    HEAVY_KNIGHTS(Map.of(HELMET, List.of("sallet"), BREASTPLATE, List.of("round_belly"), PAULDRONS, List.of("great", "spiked"), GAUNTLETS, List.of("clawed"))),
    GRAND_MASTERS(Map.of(HELMET, List.of("grand_master"), BREASTPLATE, List.of("grand_master"), PAULDRONS, List.of("grand_master"), GAUNTLETS, List.of("grand_master"), CUISSES, List.of("grand_master"), GREAVES, List.of("grand_master"), BOOTS, List.of("grand_master"))),
    // These are for leather, which isn't hammered. They're put in the crafting grid together with the piece.
    ONE_SHOULDERED(Map.of(BREASTPLATE, List.of("one_shouldered"), PAULDRONS, List.of("one_shoulder"))),
    LAMELLAR(Map.of(BREASTPLATE, List.of("lamellar"), PAULDRONS, List.of("lamellar"))),
    HARDENED_LEATHER(Map.of(BREASTPLATE, List.of("hardened_leather"), PAULDRONS, List.of("hardened_leather"), GAUNTLETS, List.of("hardened_leather"), CUISSES, List.of("hardened_leather"), GREAVES, List.of("hardened_leather")));

    /** Tells a player's game which ones they know. */
    private static final ResourceLocation KNOWN = Combat.id("patterns");

    public final Map<Piece, List<String>> shapes;

    Pattern(Map<Piece, List<String>> shapes) {
        this.shapes = shapes;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Kind kind() {
        return this == ONE_SHOULDERED || this == LAMELLAR || this == HARDENED_LEATHER ? Kind.LEATHER : Kind.PLATE;
    }

    /** Every shape on it, by name. */
    public List<Component> names() {
        List<Component> names = new ArrayList<>();
        for (Piece piece : Piece.values()) {
            shapes.getOrDefault(piece, List.of()).forEach(shape -> names.add(Part.shapeName(piece, shape)));
        }
        return names;
    }

    private static int known(Player player) {
        return player instanceof ServerPlayer ? player.getData(ModAttachments.PATTERNS) : (int) PlayerStats.received(KNOWN, 0);
    }

    public boolean isKnown(Player player) {
        return player.hasInfiniteMaterials() || (known(player) >> ordinal() & 1) == 1;
    }

    /** @return false when they knew it already */
    public boolean study(ServerPlayer player) {
        int known = known(player);
        if ((known >> ordinal() & 1) == 1) {
            return false;
        }
        player.setData(ModAttachments.PATTERNS, known | 1 << ordinal());
        tell(player);
        return true;
    }

    /** Every shape this player can hammer a piece into, with the basic one first. */
    public static List<String> shapes(Player player, Piece piece) {
        List<String> found = new ArrayList<>();
        found.add(piece.basicShape(Kind.PLATE));
        for (Pattern pattern : values()) {
            if (pattern.kind() == Kind.PLATE && pattern.isKnown(player)) {
                found.addAll(pattern.shapes.getOrDefault(piece, List.of()));
            }
        }
        return found;
    }

    private static void tell(ServerPlayer player) {
        PlayerStats.send(player, KNOWN, known(player));
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
        }
    }
}
