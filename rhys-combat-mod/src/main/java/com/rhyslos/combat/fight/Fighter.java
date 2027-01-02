package com.rhyslos.combat.fight;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What someone is doing right now. Both sides of the game keep their own, and nothing of it is saved. */
public class Fighter {
    public static final float FULL = 100;
    /** You can follow up this long after it has gone through. */
    private static final float CHAIN = 0.02F;

    private Move move = Move.GUARD;
    /** What they hold, or held last. */
    private Style style = Style.SWORD;
    /** The weapon is in the left hand, and the right one is free. */
    public boolean mirrored;
    /** A single dagger, which is shorter than a sword. */
    public boolean isShort;
    /** Whether this swing hit someone. Then you can go on sooner. */
    public boolean landed;
    /** In ticks, since this move started. */
    private float age;
    private float speed = 1;
    /** Ticks since it changed, for blending in the picture. */
    public int since;
    public boolean struck;
    /** A swing you're too tired for. */
    public boolean weak;

    // Only on the server, and for your own player
    public float stamina = FULL;
    public boolean exhausted;
    int rest;
    int blockedFor;
    /** Ticks since you last let go of a block, so you can't just keep tapping it. */
    int sinceBlock = 100;
    int dodges;
    int sinceDodge = 100;
    public Vec3 dodge = Vec3.ZERO;
    public int sent = -1000;

    // Only for the picture
    /** The game holds its breath for a moment when you hit something. */
    public int freeze;
    public int shake;
    public Moves.Pose body;
    public Moves.Pose hands;

    public Moves.Timing timing() {
        return Moves.timing(style, move);
    }

    public Style style() {
        return style;
    }

    public void hold(Style style) {
        this.style = style;
    }

    public Move move() {
        return move;
    }

    public float time(float partialTick) {
        return (age + partialTick * (freeze > 0 ? 0 : 1)) * speed / 20;
    }

    public float time() {
        return age * speed / 20;
    }

    public float speed() {
        return speed;
    }

    public void set(Move move, float speed) {
        set(move, speed, 0);
    }

    /** @param age how many ticks into it you are already */
    public void set(Move next, float speed, float age) {
        // Where you are now is where the next one starts from.
        body = pose(false, 0).unwound();
        hands = pose(true, 0).unwound();
        move = next;
        this.speed = speed;
        this.age = age;
        since = 0;
        struck = false;
        landed = false;
        weak = false;
        if (next != Move.BLOCK) {
            blockedFor = 0;
        }
    }

    public Moves.Pose pose(boolean firstPerson, float partialTick) {
        Moves.Pose pose = Moves.pose(style, move, time(partialTick), firstPerson);
        Moves.Pose before = firstPerson ? hands : body;
        float u = Math.min((since + partialTick) / 2.5F, 1);
        return before == null || u >= 1 ? pose : before.towards(pose, u * u * (3 - 2 * u));
    }

    /** Whether the sword is still on its way, and you can't do anything else. */
    public boolean isBusy() {
        return move == Move.STAGGER || move == Move.DODGE && time() < (style == Style.DAGGERS ? 0.2F : 0.3F) || move.isSwing() && time() < timing().follow() + (landed ? CHAIN : style.missed);
    }

    public boolean isSwinging() {
        return move.isSwing() && time() < timing().end();
    }

    public boolean isWindingUp() {
        return move.isSwing() && time() < timing().hit();
    }

    public boolean isStaggered() {
        return move == Move.STAGGER;
    }

    /** The first moments of a dodge nothing can hit you. */
    public boolean isDodging() {
        return move == Move.DODGE && age <= 7;
    }

    public void stagger(int ticks) {
        set(Move.STAGGER, Moves.timing(style, Move.STAGGER).end() * 20 / ticks);
    }

    /** Goes on to the next moment. Returns how many blocks the move carries you forward. */
    public float tick() {
        since++;
        sinceBlock++;
        sinceDodge++;
        shake = Math.max(shake - 1, 0);
        if (freeze > 0) {
            freeze--;
            return 0;
        }
        if (move == Move.BLOCK) {
            blockedFor++;
            sinceBlock = 0;
            return 0;
        }
        float before = time();
        age++;
        if (move != Move.GUARD && time() >= timing().end()) {
            set(Move.GUARD, 1);
            return 0;
        }
        return Moves.step(style, move, time()) - Moves.step(style, move, before);
    }

    public int age() {
        return (int) age;
    }

    public static Fighter of(LivingEntity entity) {
        return entity.getData(com.rhyslos.combat.registry.ModAttachments.FIGHTER);
    }

    /** Null for everyone who has never fought. */
    public static Fighter known(LivingEntity entity) {
        return entity.hasData(com.rhyslos.combat.registry.ModAttachments.FIGHTER) ? of(entity) : null;
    }
}
