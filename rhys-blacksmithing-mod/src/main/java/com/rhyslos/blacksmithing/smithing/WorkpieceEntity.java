package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

/** Metal lying on an anvil or a flat stone, waiting for the hammer. */
public class WorkpieceEntity extends Entity {
    /** An unfinished piece. It knows how hot it is and how many hits it got. */
    private static final EntityDataAccessor<ItemStack> PIECE = SynchedEntityData.defineId(WorkpieceEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final int TICKS_PER_HIT = 6;

    /** How long the spot takes to light up and fade again, when the metal is hot and when it's cold. */
    private static final float FAST_PULSE = 30;
    private static final float SLOW_PULSE = 80;

    /** How far the glowing spot has come, and it goes up by one each time it lights up. Every player's game keeps its own time, so a slow connection doesn't matter. */
    private float pulse;
    /** When the next hit is expected at the earliest. */
    private long nextHit;

    public WorkpieceEntity(EntityType<? extends WorkpieceEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Lays metal on an anvil, turned towards the player. */
    public static WorkpieceEntity place(Player player, BlockPos pos, ItemStack piece) {
        Level level = player.level();
        BlockState state = level.getBlockState(pos);
        WorkpieceEntity entity = new WorkpieceEntity(ModEntities.WORKPIECE.get(), level);
        double x = player.getX() - pos.getX() - 0.5;
        double z = player.getZ() - pos.getZ() - 0.5;
        // Along the anvil, however you stand next to it.
        boolean alongX = state.hasProperty(AnvilBlock.FACING) ? state.getValue(AnvilBlock.FACING).getAxis() == Direction.Axis.X : Math.abs(z) >= Math.abs(x);
        Direction front = alongX ? z > 0 ? Direction.SOUTH : Direction.NORTH : x > 0 ? Direction.EAST : Direction.WEST;
        entity.moveTo(pos.getX() + 0.5, pos.getY() + state.getShape(level, pos).max(Direction.Axis.Y), pos.getZ() + 0.5, front.toYRot(), 0);
        entity.entityData.set(PIECE, piece);
        level.addFreshEntity(entity);
        return entity;
    }

    public static WorkpieceEntity at(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(WorkpieceEntity.class, new AABB(pos).expandTowards(0, 0.2, 0)).stream()
                .filter(entity -> entity.anvil().equals(pos)).findFirst().orElse(null);
    }

    public BlockPos anvil() {
        return BlockPos.containing(getX(), getY() - 0.05, getZ());
    }

    public ItemStack piece() {
        return entityData.get(PIECE);
    }

    public Work work() {
        return piece().get(ModComponents.WORK);
    }

    /** From 1 when it's fresh from the fire to 0 when it's cold. */
    public float heat() {
        return Hot.warmth(piece(), level());
    }

    /** You can still hit it, but it isn't good for it. */
    public boolean isTooCold() {
        return heat() <= Hot.TOO_COLD;
    }

    private float pulseSpeed() {
        return 1 / Mth.lerp(heat(), SLOW_PULSE, FAST_PULSE);
    }

    /** How bright the spot is, from 0 to 1. The colder the metal, the slower it goes. */
    public float glow(float partialTick) {
        return (1 - Mth.cos(pulse(partialTick) * Mth.TWO_PI)) / 2;
    }

    /** How far the spot has come this many ticks from now. It glows the most halfway between whole numbers. */
    public float pulse(float ticks) {
        return pulse + ticks * pulseSpeed();
    }

    public boolean canBeHit() {
        return work() != null && !work().isDone();
    }

    /** Nobody can hammer faster than a hammer goes. Hits that were held up on the way may still arrive together. */
    boolean canTakeHit(long now) {
        if (nextHit - now > 3L * TICKS_PER_HIT) {
            return false;
        }
        nextHit = Math.max(nextHit, now) + TICKS_PER_HIT;
        return true;
    }

    /** For tests, which can't wait. */
    public void rest() {
        nextHit = 0;
    }

    void hit(float score) {
        ItemStack piece = piece().copy();
        Work work = isTooCold() ? work().coldHit(score) : work().hit(score);
        piece.set(ModComponents.WORK, work);
        if (work.isDone()) {
            Hot.keepForWater(piece, level());
        }
        entityData.set(PIECE, piece);
    }

    /** What you get when you pick it up now. */
    ItemStack taken() {
        ItemStack piece = piece().copy();
        if (heat() <= 0) {
            piece.remove(ModComponents.HOT);
        }
        Work work = work();
        return work != null && work.isDone() ? work.finish(piece.get(ModComponents.HOT)) : piece;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PIECE.equals(key)) {
            pulse = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            pulse += pulseSpeed();
            if (heat() > 0.2F && random.nextInt(25) == 0) {
                level().addParticle(ParticleTypes.WHITE_SMOKE, getRandomX(0.4), getY() + 0.12, getRandomZ(0.4), 0, 0.02, 0);
            }
        } else if (work() == null) {
            // Nothing sensible was saved.
            discard();
        } else if (tickCount % 5 == 0 && !Forging.isAnvil(level().getBlockState(anvil()))) {
            spawnAtLocation(taken());
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        Forging.take(player, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Hammering is done by {@link Forging}, and nothing else hurts it. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public ItemStack getPickResult() {
        return work() == null ? ItemStack.EMPTY : work().result();
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PIECE, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(PIECE, ItemStack.parseOptional(registryAccess(), tag.getCompound("Piece")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Piece", piece().saveOptional(registryAccess()));
    }
}
