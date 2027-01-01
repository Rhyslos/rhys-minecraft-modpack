package com.rhyslos.combat.fight;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ShieldItem;

import java.util.EnumSet;

/** How a skeleton fights with a two-handed sword, a battle axe or a spear. It does one to three cuts, or a heavy hit, and then it has to get ready again. */
public class SwordFightGoal extends Goal {
    private final PathfinderMob mob;
    private int wait = 10;
    private int cutsLeft;
    private int side = 1;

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
        double reach = spear ? 4.3 : mob.getMainHandItem().getItem() instanceof TwoHanded ? 2.9 : 2.5;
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
        }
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
