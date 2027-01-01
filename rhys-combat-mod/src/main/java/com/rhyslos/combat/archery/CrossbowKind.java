package com.rhyslos.combat.archery;

import java.util.Locale;

/** A crossbow stays loaded and hits hard, but takes long to reload. Minecraft's own takes 25 ticks and shoots at a speed of 3.15. */
public enum CrossbowKind {
    /** A solid one for everything. */
    LIGHT(30, 1, 1.15F, 0.8F, 520, 0),
    /** Small enough for one hand, so you can hold a shield or a torch in the other. The only one you can load on a horse. */
    HAND(22, 0.78F, 0.8F, 1.2F, 380, 0),
    /** Goes through armour. You have to stand still to load it. */
    HEAVY(58, 1.3F, 1.6F, 0.4F, 800, 0.35F);

    /** How many ticks it takes to load. */
    public final int load;
    /** How fast the bolt is, compared to Minecraft's own. */
    public final float speed;
    public final float damage;
    public final float spread;
    public final int life;
    /** How much armour it goes through by itself. Bodkins add to it. */
    public final float throughArmour;

    CrossbowKind(int load, float speed, float damage, float spread, int life, float throughArmour) {
        this.load = load;
        this.speed = speed;
        this.damage = damage;
        this.spread = spread;
        this.life = life;
        this.throughArmour = throughArmour;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_crossbow";
    }
}
