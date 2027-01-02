package com.rhyslos.combat.enemies;

import com.rhyslos.combat.CombatConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** With three or more, each zombie walks around to its own side of you instead of standing in line. */
public class SurroundGoal extends Goal {
    private final Zombie zombie;
    private Path path;
    private int left;

    public SurroundGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFarEnough() {
        LivingEntity target = zombie.getTarget();
        return target instanceof Player && target.isAlive() && zombie.distanceToSqr(target) > 2.6 * 2.6 && zombie.distanceToSqr(target) < 9 * 9;
    }

    private static double direction(LivingEntity target, LivingEntity other) {
        return Math.toDegrees(Mth.atan2(other.getZ() - target.getZ(), other.getX() - target.getX()));
    }

    @Override
    public boolean canUse() {
        if (zombie.getRandom().nextInt(reducedTickDelay(8)) != 0 || !isFarEnough() || !CombatConfig.ZOMBIE_SWARMS.get()) {
            return false;
        }
        LivingEntity target = zombie.getTarget();
        List<Zombie> group = Swarm.around(target).stream().sorted(Comparator.comparingDouble(other -> direction(target, other))).toList();
        int place = group.indexOf(zombie);
        if (group.size() < 3 || place < 0) {
            return false;
        }
        double own = direction(target, zombie);
        double around = Mth.wrapDegrees(direction(target, group.getFirst()) + 360.0 * place / group.size() - own);
        if (Math.abs(around) < 35) {
            return false;
        }
        double side = Math.toRadians(own + Math.clamp(around, -100, 100));
        Vec3 spot = target.position().add(Math.cos(side) * 2.3, 0, Math.sin(side) * 2.3);
        path = zombie.getNavigation().createPath(spot.x, spot.y, spot.z, 0);
        return path != null && path.canReach();
    }

    @Override
    public void start() {
        left = 30;
        zombie.setAggressive(true);
        zombie.getNavigation().moveTo(path, 1.1);
    }

    @Override
    public boolean canContinueToUse() {
        return left > 0 && isFarEnough() && !zombie.getNavigation().isDone();
    }

    @Override
    public void tick() {
        left--;
        if (zombie.getTarget() != null) {
            zombie.getLookControl().setLookAt(zombie.getTarget(), 30, 30);
        }
    }
}
