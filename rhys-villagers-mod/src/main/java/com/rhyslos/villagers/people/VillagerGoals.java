package com.rhyslos.villagers.people;

import com.mojang.datafixers.util.Pair;
import com.rhyslos.villagers.village.Buildings.Kind;
import com.rhyslos.villagers.village.Village;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

/** What villagers do all day. The first thing on the list that makes sense right now wins. */
final class VillagerGoals {
    private VillagerGoals() {
    }

    static void add(RhyVillager villager, GoalSelector goals, GoalSelector targets) {
        goals.addGoal(2, new MeleeAttackGoal(villager, 1.15, true) {
            @Override
            public boolean canUse() {
                return villager.job() != Job.ARCHER && super.canUse();
            }
        });
        goals.addGoal(2, new RangedAttackGoal(villager, 1.0, 30, 18) {
            @Override
            public boolean canUse() {
                return villager.job() == Job.ARCHER && super.canUse();
            }
        });
        goals.addGoal(3, new PanicGoal(villager, 1.3) {
            @Override
            protected boolean shouldPanic() {
                return !villager.job().fights() && super.shouldPanic();
            }
        });
        goals.addGoal(3, new AvoidEntityGoal<>(villager, Mob.class, 10, 1.1, 1.3, other -> !villager.job().fights() && RhyVillager.isEnemy(other)));
        // During a raid everyone hurries to the church, and the guards stand in front of it.
        goals.addGoal(4, new GoTo(villager, 1.25, 3, VillagerGoals::shelter, v -> v.village() != null && v.village().isUnderAttack()));
        goals.addGoal(5, new Follow(villager));
        goals.addGoal(6, new GoTo(villager, 1.0, 2, v -> workplace(v, Kind.CHURCH), v -> v.getHealth() < v.getMaxHealth() * 0.6F && v.job() != Job.PRIEST && v.village() != null && v.village().has(Job.PRIEST)));
        goals.addGoal(7, new Sleep(villager));
        goals.addGoal(8, new TendField(villager));
        goals.addGoal(8, new Fish(villager));
        goals.addGoal(9, new GoTo(villager, 0.8, 5, VillagerGoals::whereToBe, v -> v.getRandom().nextInt(60) == 0));
        goals.addGoal(9, new RandomStrollGoal(villager, 0.7, 160) {
            @Override
            public boolean canUse() {
                return !villager.isTalking() && super.canUse();
            }
        });
        targets.addGoal(1, new HurtByTargetGoal(villager) {
            @Override
            public boolean canUse() {
                return (villager.job().fights() || villager.job() == Job.HUNTER || villager.job() == Job.BLACKSMITH) && super.canUse();
            }
        });
        targets.addGoal(2, new NearestAttackableTargetGoal<>(villager, Mob.class, 5, true, false, other -> villager.job().fights() && RhyVillager.isEnemy(other) && !(other instanceof Creeper)));
    }

    private static BlockPos workplace(RhyVillager villager, Kind building) {
        Village village = villager.village();
        return village == null ? null : village.placeFor(building);
    }

    private static BlockPos shelter(RhyVillager villager) {
        BlockPos church = workplace(villager, Kind.CHURCH);
        // Guards wait outside the door.
        return church != null && villager.job().fights() ? church.south(9) : church;
    }

    /** Work in the morning and afternoon, and company in the evening. */
    private static BlockPos whereToBe(RhyVillager villager) {
        Village village = villager.village();
        if (village == null) {
            return null;
        }
        long time = villager.level().getDayTime() % 24000;
        if (villager.job().fights()) {
            // On patrol, day and night.
            double turn = villager.getRandom().nextDouble() * Math.PI * 2;
            return village.center().offset((int) (Math.cos(turn) * 28), 0, (int) (Math.sin(turn) * 28));
        }
        if (time > 9500 && time < 13000) {
            BlockPos tavern = village.placeFor(Kind.TAVERN);
            return tavern == null || villager.getRandom().nextBoolean() ? village.center() : tavern;
        }
        // Out on the pier while the fish bite, and then back to sell the catch.
        if (villager.job() == Job.FISHER && time < 5500 && village.hasBuilding(Kind.PIER)) {
            return village.placeFor(Kind.PIER);
        }
        return villager.job().building == null ? village.center() : village.placeFor(villager.job().building);
    }

    /** Walks to a place and stays around there. */
    private static class GoTo extends Goal {
        private final RhyVillager villager;
        private final double speed;
        private final int close;
        private final Function<RhyVillager, BlockPos> place;
        private final Predicate<RhyVillager> when;
        private BlockPos target;
        private int stuck;

        GoTo(RhyVillager villager, double speed, int close, Function<RhyVillager, BlockPos> place, Predicate<RhyVillager> when) {
            this.villager = villager;
            this.speed = speed;
            this.close = close;
            this.place = place;
            this.when = when;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (villager.isTalking() || villager.isSleeping() || !when.test(villager)) {
                return false;
            }
            target = place.apply(villager);
            return target != null && villager.blockPosition().distManhattan(target) > close;
        }

        @Override
        public boolean canContinueToUse() {
            return stuck < 20 && !villager.isTalking() && villager.blockPosition().distManhattan(target) > close;
        }

        @Override
        public void start() {
            stuck = 0;
            walk();
        }

        @Override
        public void tick() {
            if (villager.getNavigation().isDone()) {
                stuck++;
                walk();
            }
        }

        private void walk() {
            Vec3 to = target.getBottomCenter();
            if (villager.blockPosition().distManhattan(target) > 28) {
                // Too far for one path, so take it bit by bit.
                Vec3 step = DefaultRandomPos.getPosTowards(villager, 16, 7, to, Math.PI / 3);
                to = step == null ? to : step;
            }
            villager.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }

        @Override
        public void stop() {
            villager.getNavigation().stop();
        }
    }

    private static class Follow extends Goal {
        private final RhyVillager villager;

        Follow(RhyVillager villager) {
            this.villager = villager;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player player = villager.followed();
            return player != null && !villager.isTalking() && player.level() == villager.level();
        }

        @Override
        public void tick() {
            Player player = villager.followed();
            if (player == null) {
                return;
            }
            double distance = villager.distanceToSqr(player);
            villager.getLookControl().setLookAt(player, 10, 30);
            if (distance > 30 * 30 && player.onGround()) {
                // Nobody gets lost on the way.
                villager.moveTo(player.getX(), player.getY(), player.getZ());
            } else if (distance > 16 && villager.tickCount % 10 == 0) {
                villager.getNavigation().moveTo(player, 1.2);
            } else if (distance < 9) {
                villager.getNavigation().stop();
            }
        }
    }

    /** Goes home at night. Guards stay awake. */
    private static class Sleep extends Goal {
        private final RhyVillager villager;

        Sleep(RhyVillager villager) {
            this.villager = villager;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        private boolean isBedtime() {
            long time = villager.level().getDayTime() % 24000;
            Village village = villager.village();
            return time > 13000 && time < 23400 && !villager.job().fights() && !villager.isTalking() && villager.hurtTime == 0 && (village == null || !village.isUnderAttack());
        }

        @Override
        public boolean canUse() {
            if (!isBedtime() || villager.getRandom().nextInt(20) != 0 || !(villager.level() instanceof ServerLevel level)) {
                return false;
            }
            Village village = villager.village();
            if (villager.bed() == null || !(level.getBlockState(villager.bed()).getBlock() instanceof BedBlock)) {
                villager.setBed(village == null ? null : level.getPoiManager()
                        .findAllClosestFirstWithType(type -> type.is(PoiTypes.HOME), pos -> village.isBedFree(level, pos, villager), village.center(), 72, PoiManager.Occupancy.ANY)
                        .map(Pair::getSecond).findFirst().orElse(null));
            }
            return villager.bed() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isBedtime() && villager.bed() != null;
        }

        @Override
        public void tick() {
            BlockPos bed = villager.bed();
            if (bed == null || villager.isSleeping()) {
                return;
            }
            if (villager.blockPosition().distManhattan(bed) <= 2) {
                BlockState state = villager.level().getBlockState(bed);
                if (state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED)) {
                    villager.startSleeping(bed);
                }
            } else if (villager.getNavigation().isDone()) {
                villager.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 0.9);
            }
        }

        @Override
        public void stop() {
            if (villager.isSleeping()) {
                villager.stopSleeping();
            }
        }
    }

    /** Stands at the end of the pier and looks out over the water, and now and then there's a fish. */
    private static class Fish extends Goal {
        private final RhyVillager villager;
        private BlockPos water;
        private int left;

        Fish(RhyVillager villager) {
            this.villager = villager;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Village village = villager.job() == Job.FISHER && villager.getRandom().nextInt(20) == 0 ? villager.village() : null;
            if (village == null || villager.isTalking() || villager.followed() != null || villager.level().getDayTime() % 24000 > 9500 || !village.hasBuilding(Kind.PIER) || !villager.blockPosition().closerThan(village.placeFor(Kind.PIER), 5)) {
                return false;
            }
            for (int i = 0; i < 12; i++) {
                BlockPos spot = villager.blockPosition().offset(villager.getRandom().nextInt(13) - 6, -2, villager.getRandom().nextInt(13) - 6);
                if (villager.level().getBlockState(spot).is(Blocks.WATER) && villager.level().getBlockState(spot.above()).isAir()) {
                    water = spot;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && !villager.isTalking() && villager.hurtTime == 0;
        }

        @Override
        public void start() {
            left = 400;
            villager.getNavigation().stop();
            villager.swing(InteractionHand.MAIN_HAND);
            villager.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.4F, 0.5F);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            left--;
            villager.getLookControl().setLookAt(water.getX() + 0.5, water.getY(), water.getZ() + 0.5);
            if (villager.level() instanceof ServerLevel level && left % 20 == 0) {
                level.sendParticles(ParticleTypes.FISHING, water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5, left == 20 ? 12 : 2, 0.2, 0, 0.2, 0.02);
            }
            if (left == 20) {
                villager.swing(InteractionHand.MAIN_HAND);
                villager.level().playSound(null, water, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.3F, 1);
                villager.addSupplies(villager.getRandom().nextInt(4) == 0 ? 1 : 0);
            }
        }
    }

    /** Farmers harvest and replant what's ripe, and water dry soil. What they harvest is what they have to sell. */
    private static class TendField extends MoveToBlockGoal {
        private final RhyVillager villager;

        TendField(RhyVillager villager) {
            super(villager, 0.9, 20, 3);
            this.villager = villager;
        }

        @Override
        public boolean canUse() {
            long time = villager.level().getDayTime() % 24000;
            return villager.job() == Job.FARMER && time < 12500 && !villager.isTalking() && villager.followed() == null && super.canUse();
        }

        @Override
        protected int nextStartTick(PathfinderMob mob) {
            return reducedTickDelay(60 + mob.getRandom().nextInt(80));
        }

        @Override
        public double acceptedDistance() {
            return 1.8;
        }

        @Override
        protected boolean isValidTarget(LevelReader level, BlockPos pos) {
            BlockState soil = level.getBlockState(pos);
            if (!(soil.getBlock() instanceof FarmBlock)) {
                return false;
            }
            BlockState crop = level.getBlockState(pos.above());
            return crop.getBlock() instanceof CropBlock block && (block.isMaxAge(crop) || soil.getValue(FarmBlock.MOISTURE) == 0);
        }

        @Override
        public void tick() {
            super.tick();
            if (isReachedTarget() && villager.level() instanceof ServerLevel level && isValidTarget(level, blockPos)) {
                tend(level, blockPos, villager);
                nextStartTick = 20;
            }
        }
    }

    static void tend(ServerLevel level, BlockPos soil, RhyVillager farmer) {
        BlockState crop = level.getBlockState(soil.above());
        level.setBlock(soil, level.getBlockState(soil).setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
        if (crop.getBlock() instanceof CropBlock block && block.isMaxAge(crop)) {
            level.setBlock(soil.above(), block.getStateForAge(0), Block.UPDATE_ALL);
            level.playSound(null, soil, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            Village village = farmer.village();
            if (village != null) {
                village.addFood(1);
            }
            farmer.addSupplies(1);
        }
    }
}
