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

    public static final ModConfigSpec.DoubleValue CUT_STAMINA = BUILDER
            .comment("How much of your 100 stamina a cut with a two-handed sword costs.")
            .defineInRange("cutCostsStamina", 12.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue HEAVY_STAMINA = BUILDER
            .comment("How much stamina a heavy hit costs.")
            .defineInRange("heavyHitCostsStamina", 26.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue DODGE_STAMINA = BUILDER
            .comment("How much stamina a dodge costs when you do too many in a row.")
            .defineInRange("dodgeSpamCostsStamina", 22.0, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue STAMINA_BACK = BUILDER
            .comment("How much stamina you get back each second.")
            .defineInRange("staminaPerSecond", 32.0, 1.0, 1000.0);
    public static final ModConfigSpec.DoubleValue BLOCK_LETS_THROUGH = BUILDER
            .comment("How much of a hit still gets through when you block it. 0.2 is a fifth.")
            .defineInRange("blockLetsThrough", 0.2, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue STAGGER_BONUS = BUILDER
            .comment("How much harder you hit someone who is off balance.")
            .defineInRange("hitsOnStaggered", 1.5, 1.0, 10.0);
    public static final ModConfigSpec.DoubleValue SKELETON_DAMAGE = BUILDER
            .comment("How hard skeletons with a two-handed sword hit, compared to you.")
            .defineInRange("skeletonSwordDamage", 0.75, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue SKELETON_MELEE = BUILDER
            .comment("How many normal skeletons fight up close instead of with a bow. They have a two-handed sword, a battle axe, a spear, two daggers or a sword and shield.")
            .defineInRange("skeletonsUpClose", 0.6, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue WITHER_SWORDS = BUILDER
            .comment("How many wither skeletons carry one of our weapons.")
            .defineInRange("witherSkeletonsWithSwords", 0.5, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue SKELETON_DROPS = BUILDER
            .comment("The chance that a normal skeleton drops its weapon.")
            .defineInRange("skeletonDropsWeapon", 0.08, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue STRAY_DROPS = BUILDER
            .comment("The chance that a stray drops its weapon.")
            .defineInRange("strayDropsWeapon", 0.06, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue BOGGED_DROPS = BUILDER
            .comment("The chance that a bogged drops its weapon.")
            .defineInRange("boggedDropsWeapon", 0.12, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue WITHER_DROPS = BUILDER
            .comment("The chance that a wither skeleton drops its two-handed sword.")
            .defineInRange("witherSkeletonDropsWeapon", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue ZOMBIE_SWARMS = BUILDER
            .comment("Whether zombies call each other, surround you, hit at the same time and hold on to you.")
            .define("zombieSwarms", true);
    public static final ModConfigSpec.BooleanValue NO_EXPERIENCE = BUILDER
            .comment("Whether experience is removed. Your stamina is always shown where its bar was, and enchanting only costs lapis.")
            .define("removeExperience", true);

    public static final ModConfigSpec.DoubleValue AXE_THROUGH_ARMOUR = BUILDER
            .comment("How much of someone's armour a battle axe goes straight through.")
            .defineInRange("battleAxeThroughArmour", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SPEAR_TOO_CLOSE = BUILDER
            .comment("How hard a spear hits someone who's too close for the point. 0.5 is half.")
            .defineInRange("spearUpClose", 0.5, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue SPEAR_CHARGE = BUILDER
            .comment("How much harder a spear hits from a galloping horse. 1 is twice as hard.")
            .defineInRange("spearCharge", 1.0, 0.0, 10.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private CombatConfig() {
    }
}
