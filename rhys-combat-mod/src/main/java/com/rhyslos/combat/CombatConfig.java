package com.rhyslos.combat;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Balance numbers that can be changed per world, in serverconfig/rhys_combat-server.toml. */
public final class CombatConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue PLATE_BONUS = BUILDER
            .comment("How much less arrows and magic hurt in a full set of plate. 0.2 is 20 percent less.")
            .defineInRange("plateAgainstArrowsAndMagic", 0.2, 0.0, 0.9);
    public static final ModConfigSpec.DoubleValue MAIL_BONUS = BUILDER
            .comment("How much less close combat hurts in a full set of chainmail.")
            .defineInRange("chainmailAgainstCloseCombat", 0.2, 0.0, 0.9);
    public static final ModConfigSpec.DoubleValue PLATE_SLOWS = BUILDER
            .comment("How much slower each piece of plate makes you. 0.015 is 1.5 percent. Netherite is always 3 percent.")
            .defineInRange("plateSlowsPerPiece", 0.015, 0.0, 0.2);
    public static final ModConfigSpec.DoubleValue MAIL_SLOWS = BUILDER
            .comment("How much slower each piece of chainmail makes you.")
            .defineInRange("chainmailSlowsPerPiece", 0.01, 0.0, 0.2);

    public static final ModConfigSpec.DoubleValue HUNTING_BONUS = BUILDER
            .comment("How much more hunting arrows hurt animals.")
            .defineInRange("huntingArrowsAgainstAnimals", 0.6, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue BODKIN_THROUGH_ARMOUR = BUILDER
            .comment("How much of someone's armour a bodkin arrow goes straight through. 0.5 is half of it.")
            .defineInRange("bodkinThroughArmour", 0.5, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue ARROWS_BACK = BUILDER
            .comment("The chance that an arrow which hit someone can be picked up again. Arrows that hit the ground always can.")
            .defineInRange("arrowsBackFromCreatures", 0.75, 0.0, 1.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private CombatConfig() {
    }
}
