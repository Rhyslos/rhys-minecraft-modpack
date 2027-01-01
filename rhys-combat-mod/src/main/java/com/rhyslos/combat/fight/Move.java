package com.rhyslos.combat.fight;

import java.util.Locale;

/** Everything you can do with a two-handed weapon. How each looks, and its timing, is in assets/rhys_combat/fight. */
public enum Move {
    GUARD(0, 0, 0), CUT1(1, 3.4F, 0.35F), CUT2(1, 3.4F, 0.35F), CUT3(1.25F, 3.4F, 0.5F), HEAVY(1.9F, 3.6F, 0.9F), STAB(0.9F, 4.6F, 0.2F),
    BLOCK(0, 0, 0), PARRY(0, 0, 0), DODGE(0, 0, 0), STAGGER(0, 0, 0),
    /** Only for the spear. */
    THROW(1.6F, 0, 0),
    /** Only for daggers, right after a dodge. */
    DASH(1.5F, 3, 0.3F);

    public final float damage;
    public final float reach;
    public final float knockback;

    Move(float damage, float reach, float knockback) {
        this.damage = damage;
        this.reach = reach;
        this.knockback = knockback;
    }

    public boolean isSwing() {
        return damage > 0;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What comes after this one when you keep clicking. */
    public Move next() {
        return this == CUT1 ? CUT2 : this == CUT2 ? CUT3 : CUT1;
    }
}
