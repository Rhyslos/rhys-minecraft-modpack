package com.rhyslos.combat.armour;

import com.rhyslos.combat.CombatConfig;
import com.rhyslos.rhylib.RhyMods;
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
        double slower = kind == Kind.PLATE ? CombatConfig.PLATE_SLOWS.get() : kind == Kind.MAIL ? CombatConfig.MAIL_SLOWS.get() : 0;
        double speed = -slower * part.share();
        if (RhyMods.isInstalled(RhyMods.BLACKSMITHING) && kind != Kind.LEATHER) {
            // The Blacksmithing mod makes mithril light and netherite heavy.
            speed = part.metal() == ArmourMetal.NETHERITE ? -0.03 * part.share() : part.metal() == ArmourMetal.MITHRIL ? speed + 0.02 * part.share() : speed;
        }
        return new Numbers(part.share() * part.metal().defence(type) * kind.strength,
                kind == Kind.MAIL ? covers * CombatConfig.MAIL_BONUS.get() : 0,
                kind == Kind.PLATE ? covers * CombatConfig.PLATE_BONUS.get() : 0,
                part.metal() == ArmourMetal.BLACK_STEEL ? covers * ArmourPieces.blackSteelBonus.get() : 0, speed);
    }

    public Numbers plus(Numbers other) {
        return new Numbers(armour + other.armour, closeCombat + other.closeCombat, arrowsAndMagic + other.arrowsAndMagic, explosions + other.explosions, speed + other.speed);
    }
}
