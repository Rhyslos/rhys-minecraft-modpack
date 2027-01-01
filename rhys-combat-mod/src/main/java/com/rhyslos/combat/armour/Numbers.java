package com.rhyslos.combat.armour;

import com.rhyslos.combat.CombatConfig;
import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.world.item.ArmorItem;

/** What a piece of armour does for you. Armour is in Minecraft's own points, and the rest is from 0 to 1. */
public record Numbers(double armour, double closeCombat, double arrowsAndMagic, double explosions, double speed) {
    public static final Numbers NONE = new Numbers(0, 0, 0, 0, 0);

    public static Numbers of(Part part) {
        ArmorItem.Type type = part.piece().armour;
        Kind kind = part.kind();
        // How much of the whole body it covers.
        double covers = part.share() * ArmourPieces.partOfBody(type);
        double heavy = switch (kind) {
            // Netherite is the heaviest, and mithril is so light that it makes you faster.
            case PLATE, MAIL -> part.metal() == ArmourMetal.NETHERITE ? 0.03 : (kind == Kind.PLATE ? CombatConfig.PLATE_SLOWS.get() : CombatConfig.MAIL_SLOWS.get()) - (part.metal() == ArmourMetal.MITHRIL ? 0.02 : 0);
            case LEATHER -> 0;
        };
        return new Numbers(part.share() * part.metal().defence(type) * kind.strength,
                kind == Kind.MAIL ? covers * CombatConfig.MAIL_BONUS.get() : 0,
                kind == Kind.PLATE ? covers * CombatConfig.PLATE_BONUS.get() : 0,
                part.metal() == ArmourMetal.BLACK_STEEL ? covers * ArmourPieces.blackSteelBonus.get() : 0, -heavy * part.share());
    }

    public Numbers plus(Numbers other) {
        return new Numbers(armour + other.armour, closeCombat + other.closeCombat, arrowsAndMagic + other.arrowsAndMagic, explosions + other.explosions, speed + other.speed);
    }
}
