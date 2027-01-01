package com.rhyslos.combat.shield;

import java.util.Locale;

public enum ShieldKind {
    /** Light and quick, and the best one to parry with. It doesn't cover as much. */
    ROUND(300, 12, 1.9F, 0.55F, 0.7F, 0.5F),
    /** A bit of everything. On a horse, blocking with it costs half. */
    KITE(420, 8, 1.5F, 0.5F, 0.5F, 0),
    /** Covers almost all of you and hardly moves when it's hit, but you're slow with it. */
    TOWER(650, 4, 0.9F, 0.25F, 0.25F, 0);

    public final int life;
    /** How many ticks you have to parry. */
    public final int parryTicks;
    /** How much stamina it costs to block, for each half heart. */
    public final float blocking;
    /** How fast you walk while you block. Minecraft's own is 0.2. */
    public final float walk;
    /** How much of a heavy hit gets through. */
    public final float heavy;
    /** How far in front something has to come from, from 0 for everything in front to 1 for straight ahead. */
    public final float covers;

    ShieldKind(int life, int parryTicks, float blocking, float walk, float heavy, float covers) {
        this.life = life;
        this.parryTicks = parryTicks;
        this.blocking = blocking;
        this.walk = walk;
        this.heavy = heavy;
        this.covers = covers;
    }

    public String shape() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String id() {
        return shape() + "_shield";
    }
}
