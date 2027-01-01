package com.rhyslos.combat.fight;

/** What makes the two-handed weapons different. They share the same moves, but each has its own timing and look. */
public enum Style {
    SWORD("two_handed_sword", "two_handed", 1, 1, 1, 0.02F, 15, 27, 2.5F),
    /**
     * Slower, and hits harder. It goes through armour and breaks it, and wears down whoever blocks it.
     * If you miss, it takes a while before you can do anything else.
     */
    AXE("battle_axe", "battle_axe", 0.92F, 1.35F, 1.3F, 0.35F, 13, 20, 3.5F);

    /** The file in assets/rhys_combat/fight. */
    public final String moves;
    /** The model in assets/rhys_combat/armour/sword. */
    public final String model;
    public final float reach;
    public final float stamina;
    public final float knockback;
    /** How many seconds after the hit you're stuck when you hit nothing. */
    public final float missed;
    /** Where the white trail starts and ends, in pixels from the hands. */
    public final int trailFrom;
    public final int trailTo;
    /** How much stamina blocking with it costs, for each half heart. */
    public final float blocking;

    Style(String moves, String model, float reach, float stamina, float knockback, float missed, int trailFrom, int trailTo, float blocking) {
        this.moves = moves;
        this.model = model;
        this.reach = reach;
        this.stamina = stamina;
        this.knockback = knockback;
        this.missed = missed;
        this.trailFrom = trailFrom;
        this.trailTo = trailTo;
        this.blocking = blocking;
    }
}
