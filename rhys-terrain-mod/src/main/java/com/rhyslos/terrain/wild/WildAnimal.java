package com.rhyslos.terrain.wild;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/** All the wild animals on land. What they do depends on what they are: herds, night animals, swimmers and birds. */
public class WildAnimal extends Animal {
    private final WildSpecies species;

    public WildAnimal(EntityType<? extends WildAnimal> type, Level level, WildSpecies species) {
        super(type, level);
        this.species = species;
        if (species.isBird()) {
            moveControl = new FlyingMoveControl(this, 12, false);
            setPathfindingMalus(PathType.DANGER_FIRE, -1);
        } else if (species.swims()) {
            setPathfindingMalus(PathType.WATER, 0);
            setPathfindingMalus(PathType.WATER_BORDER, 0);
        }
        // The goals need to know what it is, and that isn't known yet when Minecraft asks for them.
        if (!level.isClientSide) {
            addGoals();
        }
    }

    public WildSpecies species() {
        return species;
    }

    public static AttributeSupplier.Builder attributes(WildSpecies species) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, species.health).add(Attributes.MOVEMENT_SPEED, species.speed).add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, species == WildSpecies.WILD_BOAR ? 4 : 1).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.WATER_MOVEMENT_EFFICIENCY, species.swims() ? 1 : 0);
    }

    /** On grass like other animals, and for some of them also on a beach. */
    public static boolean canSpawn(EntityType<? extends WildAnimal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        boolean shore = type == ModWild.type(WildSpecies.SEAGULL) && (ground.is(BlockTags.SAND) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.PLANKS));
        return (ground.is(BlockTags.ANIMALS_SPAWNABLE_ON) || shore) && isBrightEnoughToSpawn(level, pos)
                && (type != ModWild.type(WildSpecies.OTTER) || isByWater(level, pos)) && (type != ModWild.type(WildSpecies.BEAVER) || isByWater(level, pos) && isByTrees(level, pos));
    }

    /** Whether there's a river, a stream or a lake a few steps away. The sea doesn't count. */
    public static boolean isByWater(LevelAccessor level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-7, -3, -7), pos.offset(7, 0, 7))) {
            if (isMade(level, near) && level.getFluidState(near).is(FluidTags.WATER)) {
                return !level.getBiome(near).is(BiomeTags.IS_OCEAN) && !level.getBiome(near).is(BiomeTags.IS_BEACH);
            }
        }
        return false;
    }

    /** Whether a few trees are close by. */
    public static boolean isByTrees(LevelAccessor level, BlockPos pos) {
        int leaves = 0;
        for (int x = -12; x <= 12; x += 3) {
            for (int z = -12; z <= 12; z += 3) {
                BlockPos near = pos.offset(x, 0, z);
                if (isMade(level, near) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, near.getX(), near.getZ()) - level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()) > 1) {
                    leaves++;
                }
            }
        }
        return leaves >= 4;
    }

    /** While the world is being made, the land next to this may not be there yet. */
    private static boolean isMade(LevelAccessor level, BlockPos pos) {
        return level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && level.getChunk(pos).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        // Asked for before the species is set, so the type has to do.
        if (!ModWild.isBird(getType())) {
            return super.createNavigation(level);
        }
        FlyingPathNavigation flying = new FlyingPathNavigation(this, level);
        flying.setCanOpenDoors(false);
        flying.setCanFloat(true);
        flying.setCanPassDoors(true);
        return flying;
    }

    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (species == WildSpecies.WILD_BOAR) {
            goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, false));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
        } else if (species != WildSpecies.HEDGEHOG) {
            goalSelector.addGoal(1, new PanicGoal(this, species.isBird() ? 1.6 : 1.7));
        }
        goalSelector.addGoal(2, new BreedGoal(this, 1));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, species.food, species.shy));
        if (species.isBird()) {
            goalSelector.addGoal(4, new FlyOff());
            goalSelector.addGoal(6, new FlyAround());
        } else if (species.shy) {
            goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Player.class, species.isDeer() ? 11 : 6, 1.3, 1.7, person -> !person.isShiftKeyDown() && !person.isSpectator() && !(person instanceof Player player && player.isCreative())));
        }
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.15));
        if (species.isSocial()) {
            goalSelector.addGoal(6, new KeepTogether());
        }
        goalSelector.addGoal(7, species.swims() ? new RandomStrollGoal(this, 1, 60) : new WaterAvoidingRandomStrollGoal(this, 1) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    /** Night animals mostly sit still while it's light. */
    private boolean isAwake() {
        return !species.nightly || !level().isDay() || random.nextInt(12) == 0;
    }

    private Player disturbed(double near) {
        Player person = level().getNearestPlayer(this, near);
        return person == null || person.isShiftKeyDown() || person.isCreative() || person.isSpectator() || species.food.test(person.getMainHandItem()) ? null : person;
    }

    /** A bird that's been disturbed goes up and away, and comes down somewhere else. */
    private final class FlyOff extends Goal {
        private FlyOff() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return tickCount % 5 == 0 && disturbed(species == WildSpecies.SEAGULL ? 4 : 6) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void start() {
            Player from = disturbed(8);
            double turn = (from == null ? random.nextDouble() * Mth.TWO_PI : Mth.atan2(getZ() - from.getZ(), getX() - from.getX())) + random.nextDouble() - 0.5;
            flyTo(turn, 14 + random.nextInt(10), 5 + random.nextInt(6), 1.6);
        }
    }

    /** Now and then to another place, in the air or on top of a tree. */
    private final class FlyAround extends Goal {
        private FlyAround() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isAwake() && random.nextInt(reducedTickDelay(onGround() ? 500 : 20)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void start() {
            double turn = random.nextDouble() * Mth.TWO_PI;
            // Half of the time it lands.
            flyTo(turn, 8 + random.nextInt(14), random.nextBoolean() ? 1 : 4 + random.nextInt(8), 1.1);
        }
    }

    /** @param up blocks above the ground, or above the trees if there are any */
    private void flyTo(double turn, double far, int up, double speed) {
        int x = Mth.floor(getX() + Math.cos(turn) * far);
        int z = Mth.floor(getZ() + Math.sin(turn) * far);
        if (!level().isLoaded(new BlockPos(x, 64, z))) {
            return;
        }
        int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        double y = Math.min(ground + up, getY() + 12);
        getNavigation().moveTo(x + 0.5, Math.max(y, ground), z + 0.5, speed);
    }

    /** Back to the others, when they've come too far apart. */
    private final class KeepTogether extends Goal {
        private WildAnimal other;

        private KeepTogether() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(160)) != 0) {
                return false;
            }
            List<WildAnimal> near = level().getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(24, 8, 24), animal -> animal != WildAnimal.this && isSameKind(animal));
            other = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
            return other != null && distanceToSqr(other) > 64 && near.stream().noneMatch(animal -> distanceToSqr(animal) < 36);
        }

        @Override
        public boolean canContinueToUse() {
            return other.isAlive() && distanceToSqr(other) > 20 && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(other, 1.05);
        }
    }

    private boolean isSameKind(WildAnimal other) {
        return other.species == species || other.species.isDeer() && species.isDeer();
    }

    // Flying

    public boolean isFlying() {
        return species.isBird() && !onGround() && !isInWater() && level().noCollision(this, getBoundingBox().move(0, -0.2, 0));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 speed = getDeltaMovement();
        if (isFlying() && speed.y < 0) {
            // Glides down.
            setDeltaMovement(speed.multiply(1, 0.6, 1));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float much, DamageSource source) {
        return !species.isBird() && super.causeFallDamage(distance, much, source);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (!species.isBird()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    // Families

    @Override
    public boolean isFood(ItemStack stack) {
        return species.food.test(stack);
    }

    @Override
    public boolean canMate(Animal other) {
        if (!species.isDeer()) {
            return super.canMate(other);
        }
        // A stag and a doe, and never two of the same.
        return other instanceof WildAnimal deer && deer.species.isDeer() && deer.species != species && isInLove() && other.isInLove();
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        WildSpecies child = !species.isDeer() ? species : random.nextBoolean() ? WildSpecies.STAG : WildSpecies.DOE;
        return ModWild.type(child).create(level);
    }

    // Being an animal

    @Override
    public float getVoicePitch() {
        float pitch = (random.nextFloat() - random.nextFloat()) * 0.1F;
        return pitch + switch (species) {
            case CROW -> 0.62F;
            case RAVEN -> 0.48F;
            case SEAGULL -> 0.8F;
            case CRANE -> 0.7F;
            case WILD_BOAR -> 0.65F;
            case BADGER, RACCOON, BEAVER -> 0.8F;
            default -> isBaby() ? 1.4F : 1;
        };
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (species) {
            case CROW, RAVEN, SEAGULL, CRANE -> SoundEvents.PARROT_AMBIENT;
            case WILD_BOAR -> SoundEvents.PIG_AMBIENT;
            case RACCOON, BADGER -> level().isDay() ? null : SoundEvents.FOX_SNIFF;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return species.isBird() ? SoundEvents.PARROT_HURT : species == WildSpecies.WILD_BOAR ? SoundEvents.PIG_HURT : species.isDeer() ? SoundEvents.LLAMA_HURT : species.health < 5 ? SoundEvents.RABBIT_HURT : SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species.isBird() ? SoundEvents.PARROT_DEATH : species == WildSpecies.WILD_BOAR ? SoundEvents.PIG_DEATH : species.isDeer() ? SoundEvents.LLAMA_DEATH : species.health < 5 ? SoundEvents.RABBIT_DEATH : SoundEvents.FOX_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Only the large ones are heard.
        if (species.health > 11) {
            playSound(SoundEvents.PIG_STEP, 0.1F, 1);
        }
    }
}
