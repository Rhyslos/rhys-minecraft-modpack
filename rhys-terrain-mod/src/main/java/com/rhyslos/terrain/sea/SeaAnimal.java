package com.rhyslos.terrain.sea;

import com.rhyslos.terrain.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * All the animals in the sea. They don't look for paths like land animals do. Each one just has somewhere it's going, and turns
 * away when something is in front of it. That's so little work that there can be a lot of them.
 */
public class SeaAnimal extends WaterAnimal {
    /** Ticks between two times it thinks about where to go. */
    private static final int THINKS = 10;
    private final Species species;
    private Vec3 target;
    private BlockPos home;
    /** Ticks left of being scared. */
    private int scared;
    private boolean resting = true;

    public SeaAnimal(EntityType<? extends SeaAnimal> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        setNoGravity(species.life != Species.Life.CRAWLS);
    }

    public Species species() {
        return species;
    }

    public static AttributeSupplier.Builder attributes(Species species) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, species.health).add(Attributes.MOVEMENT_SPEED, species.speed).add(Attributes.STEP_HEIGHT, 1).add(Attributes.FOLLOW_RANGE, 8);
    }

    /** Anywhere with enough water, however deep it is. Crabs can also be on a beach. */
    public static boolean canSpawn(EntityType<? extends SeaAnimal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (type == ModSea.type(Species.CRAB) && level.getBlockState(pos.below()).is(Blocks.SAND) && level.getBlockState(pos).isAir()) {
            return level.getRawBrightness(pos, 0) > 7;
        }
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos.above()).is(Blocks.WATER)) {
            return false;
        }
        boolean floor = type == ModSea.type(Species.CRAB) || type == ModSea.type(Species.LOBSTER) || type == ModSea.type(Species.STINGRAY);
        return !floor || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    // Thinking

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        scared = Math.max(0, scared - 1);
        if ((tickCount + getId()) % THINKS == 0) {
            think();
        }
        boolean wet = isInWater();
        if (!wet && species.life != Species.Life.CRAWLS) {
            // Flops around on land like any other fish.
            if (onGround() && random.nextInt(12) == 0) {
                setDeltaMovement(getDeltaMovement().add((random.nextFloat() - 0.5) * 0.2, 0.35, (random.nextFloat() - 0.5) * 0.2));
            }
            return;
        }
        steer(wet);
    }

    private void think() {
        Player near = species.isShy() ? level().getNearestPlayer(this, species == Species.STINGRAY ? 3.5 : 2.5) : null;
        if (near != null && !near.isShiftKeyDown() && !near.isSpectator()) {
            flee(near.position());
        }
        boolean there = target == null || target.distanceToSqr(position()) < 1.2 + species.wide * species.wide;
        switch (species.life) {
            case RESTS -> {
                if (scared == 0 && (there || random.nextInt(30) == 0)) {
                    // Down to the sand again.
                    resting = random.nextInt(40) > 0;
                    target = resting ? null : around(position(), 9, 1);
                }
            }
            case CRAWLS -> {
                if (scared == 0 && (there || random.nextInt(12) == 0)) {
                    target = random.nextInt(3) > 0 ? null : around(position(), 5, 0);
                }
            }
            case STAYS_HOME -> {
                if (home == null || random.nextInt(40) == 0 && distanceToSqr(Vec3.atCenterOf(home)) > 150) {
                    home = findHome();
                }
                if (there || random.nextInt(10) == 0) {
                    target = around(Vec3.atCenterOf(home).add(0, 0.7, 0), species == Species.SEAHORSE ? 1.5 : 2.2, 0.8);
                }
            }
            case DRIFTS -> {
                if (there || random.nextInt(60) == 0) {
                    target = inWater(around(position(), 6, 5));
                }
            }
            default -> {
                if (scared == 0) {
                    SeaAnimal leader = species.group > 1 ? leader() : null;
                    if (leader != null) {
                        // Everyone has their own place in the group, so they don't end up inside each other.
                        double turn = getId() * 2.4;
                        double out = 0.5 + getId() % 5 * species.wide * 0.8;
                        target = leader.position().add(Math.cos(turn) * out, (getId() % 7 - 3) * 0.3, Math.sin(turn) * out).add(leader.getDeltaMovement().scale(12));
                    } else if (there || random.nextInt(species.life == Species.Life.GLIDES ? 60 : 35) == 0) {
                        double far = species.life == Species.Life.GLIDES ? 22 : 7 + species.speed * 60;
                        target = inWater(around(position(), far, species == Species.SEA_BASS ? 2 : 4));
                    }
                }
            }
        }
        if (target != null && !level().getFluidState(BlockPos.containing(target)).is(FluidTags.WATER) && species.life != Species.Life.CRAWLS) {
            target = null;
        }
    }

    private void flee(Vec3 from) {
        Vec3 away = position().subtract(from);
        if (away.horizontalDistanceSqr() < 0.01) {
            away = new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
        }
        target = position().add(away.normalize().scale(7)).add(0, species.life == Species.Life.CRAWLS ? 0 : random.nextDouble() * 1.5, 0);
        scared = 30;
        resting = false;
    }

    private Vec3 around(Vec3 middle, double far, double high) {
        double turn = random.nextDouble() * Mth.TWO_PI;
        double out = far * (0.3 + 0.7 * random.nextDouble());
        return middle.add(Math.cos(turn) * out, (random.nextDouble() * 2 - 1) * high, Math.sin(turn) * out);
    }

    /** Neither up at the surface nor down in the sand. */
    private Vec3 inWater(Vec3 spot) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(spot).mutable();
        int floor = level().getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
        int top = level().getSeaLevel() - 2;
        double low = floor + 1 + species.tall;
        // The large ones like to have some water under them.
        low = Math.min(top, species.health > 12 ? Math.max(low, Math.min(floor + 5, top - 2)) : low);
        return new Vec3(spot.x, Mth.clamp(spot.y, low, Math.max(low, top)), spot.z);
    }

    /** Whoever in the group has the lowest number, so they all agree. */
    private SeaAnimal leader() {
        List<SeaAnimal> others = level().getEntitiesOfClass(SeaAnimal.class, getBoundingBox().inflate(9, 5, 9), other -> other.species == species && other.getId() < getId());
        SeaAnimal first = null;
        for (SeaAnimal other : others) {
            first = first == null || other.getId() < first.getId() ? other : first;
        }
        return first;
    }

    /** The nearest anemone for a clownfish, and the nearest coral for the others. */
    private BlockPos findHome() {
        BlockPos here = blockPosition();
        for (int i = 0; i < 80; i++) {
            BlockPos pos = here.offset(random.nextInt(13) - 6, random.nextInt(7) - 4, random.nextInt(13) - 6);
            BlockState state = level().getBlockState(pos);
            if (species == Species.CLOWNFISH ? state.is(ModBlocks.SEA_ANEMONE) : !state.is(Blocks.WATER) && state.getFluidState().is(FluidTags.WATER)) {
                return pos;
            }
        }
        return home != null ? home : here;
    }

    // Moving

    private void steer(boolean wet) {
        Vec3 speed = getDeltaMovement();
        if (species.life == Species.Life.CRAWLS) {
            crawl(speed, wet);
            return;
        }
        if (target == null) {
            setDeltaMovement(speed.scale(0.85).add(0, species.life == Species.Life.RESTS && resting ? -0.03 : 0, 0));
            return;
        }
        Vec3 way = target.subtract(position());
        double far = way.length();
        if (far < 0.05) {
            return;
        }
        double wanted = species.speed * (scared > 0 ? 2.4 : 1) * Math.min(1, 0.35 + far * 0.3);
        if (species.life == Species.Life.DRIFTS) {
            // Up in pulses, and slowly down in between.
            wanted *= 0.4 + 1.2 * Math.max(0, Mth.sin((tickCount + getId() * 7) * 0.12F));
        }
        // Large ones turn slowly.
        double turning = species.life == Species.Life.GLIDES ? 0.035 : species.health > 12 ? 0.06 : 0.14;
        speed = speed.add(way.scale(wanted / far).subtract(speed).scale(turning));
        if (ahead(speed)) {
            target = null;
            speed = speed.scale(0.5).add(0, 0.02, 0);
        }
        setDeltaMovement(speed);
        if (speed.horizontalDistanceSqr() > 1e-5) {
            float yaw = (float) (Mth.atan2(speed.z, speed.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, scared > 0 ? 24 : species.health > 12 ? 4 : 11));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
        float pitch = (float) -(Mth.atan2(speed.y, Math.max(0.02, speed.horizontalDistance())) * Mth.RAD_TO_DEG);
        setXRot(Mth.approachDegrees(getXRot(), Mth.clamp(pitch, -40, 40), 4));
    }

    /** Whether there's something in the way a little further on. */
    private boolean ahead(Vec3 speed) {
        if (horizontalCollision) {
            return true;
        }
        Vec3 next = position().add(speed.normalize().scale(0.6 + species.wide * 0.7));
        BlockPos pos = BlockPos.containing(next.x, next.y + species.tall * 0.5, next.z);
        return !level().getFluidState(pos).is(FluidTags.WATER) || !level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty();
    }

    private void crawl(Vec3 speed, boolean wet) {
        double x = 0;
        double z = 0;
        if (target != null && onGround()) {
            Vec3 way = target.subtract(position()).multiply(1, 0, 1);
            double far = way.length();
            if (far > 0.4) {
                double wanted = species.speed * (scared > 0 ? 3 : 1);
                x = way.x / far * wanted;
                z = way.z / far * wanted;
                // Crabs go sideways, and a lobster that's scared swims backwards.
                float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 + (species == Species.CRAB ? 90 : scared > 0 ? 180 : 0);
                setYRot(Mth.approachDegrees(getYRot(), yaw, 14));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            } else {
                target = null;
            }
        }
        setDeltaMovement(x == 0 && z == 0 ? speed.x * 0.5 : x, speed.y, x == 0 && z == 0 ? speed.z * 0.5 : z);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isEffectiveAi() && !isControlledByLocalInstance()) {
            calculateEntityAnimation(false);
            return;
        }
        boolean wet = isInWater();
        if (!wet && species.life != Species.Life.CRAWLS) {
            setNoGravity(false);
            super.travel(input);
            return;
        }
        setNoGravity(species.life != Species.Life.CRAWLS);
        move(MoverType.SELF, getDeltaMovement());
        if (species.life == Species.Life.CRAWLS) {
            setDeltaMovement(getDeltaMovement().add(0, wet ? -0.02 : -0.08, 0).multiply(0.9, wet ? 0.85 : 0.98, 0.9));
        }
        calculateEntityAnimation(false);
    }

    // Being an animal

    @Override
    protected void handleAirSupply(int air) {
        // Crabs and lobsters manage on land.
        if (species.life == Species.Life.CRAWLS) {
            setAirSupply(getMaxAirSupply());
        } else {
            super.handleAirSupply(air);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getSourcePosition() != null) {
            flee(source.getSourcePosition());
            scared = 80;
        }
        return hurt;
    }

    @Override
    public boolean isPushable() {
        return species.health > 12;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {
        // A whole shoal that pushes each other around is a lot of work for nothing.
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return Math.max(1, species.group);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return species.life == Species.Life.DRIFTS ? SoundEvents.SLIME_SQUISH_SMALL : species.life == Species.Life.CRAWLS ? SoundEvents.TURTLE_EGG_CRACK : SoundEvents.TROPICAL_FISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species.life == Species.Life.DRIFTS ? SoundEvents.SLIME_SQUISH : species.life == Species.Life.CRAWLS ? SoundEvents.TURTLE_EGG_BREAK : SoundEvents.TROPICAL_FISH_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.FISH_SWIM;
    }
}
