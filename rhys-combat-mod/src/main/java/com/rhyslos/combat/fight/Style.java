package com.rhyslos.combat.fight;

/** What makes the weapons different. They share the same moves, but each has its own timing and look. */
public enum Style {
    SWORD("two_handed_sword", "two_handed", 1, 1, 1, 0.02F, 15, 27, 2.5F),
    /**
     * Slower, and hits harder. It goes through armour and breaks it, and wears down whoever blocks it.
     * If you miss, it takes a while before you can do anything else.
     */
    AXE("battle_axe", "battle_axe", 0.92F, 1.35F, 1.3F, 0.35F, 13, 20, 3.5F),
    /**
     * Keeps them away. Two long sweeps and a deep lunge, and a whole turn for the heavy hit. It reaches the furthest, but
     * the shaft does little to someone who's already close. Only the turn pushes them away. Made for riding.
     */
    SPEAR("spear", "spear", 1.35F, 0.85F, 1, 0.05F, 24, 33, 3),
    /** A normal sword with a shield. Quick, and made for staying alive. The shield stops everything, and it's easier to parry with. The third hit is a punch with it. */
    SHIELD("sword_and_shield", "", 0.9F, 0.75F, 0.8F, 0.02F, 11, 20, 1.5F),
    /** A normal sword and nothing else. The third hit is a punch with the other fist. You can block with the blade, as long as that hand is empty. */
    ONE_HANDED("sword", "", 0.9F, 0.65F, 0.8F, 0.02F, 11, 20, 3),
    /** One in each hand. Little damage, but very quick. You can slip out of an attack with a dodge, and dash back in after it. */
    DAGGERS("daggers", "", 0.82F, 0.42F, 0.45F, 0.02F, 3, 11, 4),
    /** A normal sword in each hand, or a sword and a dagger. Quick, and it keeps the pressure on, but it's hard to block with. */
    DUAL("dual_swords", "", 0.92F, 0.6F, 0.7F, 0.02F, 11, 20, 4.5F);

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

    /** Held in both hands, so there's no room for anything else. */
    public boolean isTwoHanded() {
        return this == SWORD || this == AXE || this == SPEAR;
    }

    /** One weapon in each hand. */
    public boolean isPair() {
        return this == DAGGERS || this == DUAL;
    }

    /** Which hands this move hits with. */
    public boolean usesLeft(Move move) {
        return isPair() && move != Move.CUT1;
    }

    public boolean usesRight(Move move) {
        return !isPair() || move != Move.CUT2;
    }

    /** How many seconds you have to hold the button before it's a heavy hit. */
    public float heavyFrom() {
        return this == DAGGERS ? 0.2F : 0.25F;
    }

    /** Whether this goes straight ahead, and hits everyone in a line. */
    public boolean thrusts(Move move) {
        return move == Move.STAB || this == SPEAR && move == Move.CUT3;
    }

    /** Whether this hits everyone around you, also those behind you. */
    public boolean goesAround(Move move) {
        return this == SPEAR && move == Move.HEAVY;
    }

    /** A punch with the shield, or with the fist of the free hand. It hurts little, but knocks them off balance. */
    public boolean isPunch(Move move) {
        return (this == SHIELD || this == ONE_HANDED) && move == Move.CUT3;
    }

    public float reach(Move move) {
        if (isPunch(move)) {
            return 2.7F;
        }
        if (this == DAGGERS && (move == Move.STAB || move == Move.DASH)) {
            return 3.1F;
        }
        return this == SPEAR && thrusts(move) ? 5.2F : move.reach * reach;
    }

    public float damage(Move move) {
        if (this == DAGGERS) {
            return switch (move) {
                case CUT1, CUT2 -> 0.7F;
                // Both at once.
                case CUT3, STAB -> 1.3F;
                case DASH -> 1.8F;
                case HEAVY -> 2.2F;
                default -> move.damage;
            };
        }
        if (this == DUAL) {
            return switch (move) {
                case CUT1, CUT2 -> 0.8F;
                case CUT3, STAB -> 1.35F;
                default -> move.damage;
            };
        }
        if (this != SPEAR) {
            return isPunch(move) ? 0.4F : move.damage;
        }
        return switch (move) {
            case CUT1, CUT2 -> 0.85F;
            case CUT3, STAB -> 1.15F;
            case HEAVY -> 1.5F;
            default -> move.damage;
        };
    }

    public float knockback(Move move) {
        return goesAround(move) ? 1.1F : isPunch(move) ? 0.8F : move.knockback * knockback;
    }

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
