package com.rhyslos.combat.fight;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** How a skeleton fights with any of our weapons. It does one to three cuts, or a heavy hit, and then it has to get ready again. With daggers it jumps back in between, and dashes in once more. */
public class SwordFightGoal extends Goal {
    private final PathfinderMob mob;
    private int wait = 10;
    private int cutsLeft;
    private int side = 1;
    // Only with daggers
    /** You see it jump back, and this many ticks later it comes. */
    private static final int LUNGE = 15;
    private int lunge;
    private int dodgeAgain;
    private boolean mayJumpBack;
    private boolean noticed;

    public SwordFightGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && Weapons.isHeldBy(mob);
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        wait = 5;
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
        mob.stopUsingItem();
        cutsLeft = 0;
        lunge = 0;
        mayJumpBack = false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        Fighter fighter = Fighter.of(mob);
        if (target == null) {
            return;
        }
        double distance = mob.distanceTo(target);
        boolean spear = mob.getMainHandItem().getItem() instanceof Spear;
        // With a spear it stays further away.
        boolean daggers = Weapons.style(mob) == Style.DAGGERS;
        double reach = daggers ? 2.1 : spear ? 4.3 : mob.getMainHandItem().getItem() instanceof TwoHanded ? 2.9 : 2.5;
        // Once the sword comes, it can't turn after you any more. That's when to dodge.
        boolean committed = fighter.move().isSwing() && fighter.time() > fighter.timing().wind() && fighter.isBusy();
        if (!committed && !fighter.isStaggered()) {
            mob.getLookControl().setLookAt(target, 30, 30);
            face(target);
        }
        if (fighter.isBusy()) {
            mob.getNavigation().stop();
            return;
        }
        if (daggers && cutsLeft <= 0 && dance(target, fighter, distance)) {
            return;
        }
        if (cutsLeft > 0) {
            cutsLeft--;
            if (distance < reach + 1.2) {
                swing(fighter, false);
                return;
            }
            cutsLeft = 0;
        }
        if (wait > 0) {
            wait--;
            if (mob.getOffhandItem().getItem() instanceof ShieldItem && distance < reach + 2 && !mob.isUsingItem() && wait > 6) {
                // It hides behind its shield while it gets ready.
                mob.startUsingItem(InteractionHand.OFF_HAND);
            }
            if (distance < reach + 0.7) {
                // Backs off a little and goes around you while it gets ready.
                mob.getNavigation().stop();
                mob.getMoveControl().strafe(-0.35F, side * 0.35F);
                return;
            }
        }
        if (distance > reach || !Fight.canCutThrough(mob, target)) {
            mob.getNavigation().moveTo(target, 1.1);
        } else if (wait <= 0 && turnTo(target) < 20) {
            mob.getNavigation().stop();
            boolean heavy = mob.getRandom().nextFloat() < 0.25F;
            cutsLeft = heavy ? 0 : mob.getRandom().nextInt(3);
            side = mob.getRandom().nextBoolean() ? 1 : -1;
            wait = 22 + mob.getRandom().nextInt(20);
            swing(fighter, heavy);
            mayJumpBack = !heavy;
        }
    }

    /** In and out with daggers. Returns whether that's what it's doing now. */
    private boolean dance(LivingEntity target, Fighter fighter, double distance) {
        dodgeAgain--;
        if (lunge > 0) {
            lunge--;
            mob.getNavigation().stop();
            if (lunge > 0) {
                mob.getMoveControl().strafe(0, side * 0.25F);
                return true;
            }
            // Long enough after it that you can hit back.
            wait = 30 + mob.getRandom().nextInt(15);
            if (distance > 1.5 && distance < 4.3 && turnTo(target) < 20 && Fight.canCutThrough(mob, target)) {
                swing(fighter, false);
            }
            return true;
        }
        Fighter theirs = Fighter.known(target);
        boolean swinging = theirs != null && theirs.isWindingUp();
        // It only gets one chance to see each swing, and it usually doesn't.
        boolean sees = swinging && !noticed && distance < 3.5 && dodgeAgain <= 0 && mob.getRandom().nextFloat() < 0.3F;
        noticed = swinging;
        boolean after = mayJumpBack && distance < 3.2 && mob.getRandom().nextFloat() < 0.6F;
        mayJumpBack = false;
        if (!sees && !after || !jumpBack(fighter)) {
            return false;
        }
        lunge = LUNGE;
        dodgeAgain = 70;
        return true;
    }

    private boolean jumpBack(Fighter fighter) {
        if (!mob.onGround() || mob.isPassenger()) {
            return false;
        }
        int direction = 180 + side * mob.getRandom().nextInt(50);
        Vec3 way = Vec3.directionFromRotation(0, mob.getYRot() + direction).scale(2);
        AABB there = mob.getBoundingBox().move(way);
        // Not into a wall, off a cliff or into lava.
        if (!mob.level().noCollision(mob, mob.getBoundingBox().expandTowards(way).deflate(0.05)) || mob.level().noCollision(mob, there.expandTowards(0, -1.2, 0)) || mob.level().containsAnyLiquid(there.expandTowards(0, -1, 0))) {
            return false;
        }
        Fight.dodge(mob, direction);
        Fight.tell(mob, fighter, false);
        return true;
    }

    /** How many degrees it still has to turn. */
    private float turnTo(LivingEntity target) {
        return Math.abs(Mth.wrapDegrees(direction(target) - mob.getYRot()));
    }

    private float direction(LivingEntity target) {
        return (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** Turns the whole body. Only looking isn't enough, because a head can't turn all the way around. */
    private void face(LivingEntity target) {
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), direction(target), 20));
        mob.yBodyRot = mob.getYRot();
    }

    private void swing(Fighter fighter, boolean heavy) {
        mob.stopUsingItem();
        Fight.cut(mob, false);
        if (heavy) {
            Fight.heavy(mob);
            mob.playSound(SoundEvents.TRIDENT_RETURN, 1, 0.8F);
        }
        Fight.tell(mob, fighter, false);
    }
}
