package com.rhyslos.survival.grapple;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.mixin.ServerConnectionAccessor;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The hook at the end of the rope. While it's attached the item stays with the player. Once the rope is left behind,
 * the hook carries the item until someone takes it down.
 */
public class GrapplingHook extends ThrowableProjectile {
    public static final ResourceLocation REEL = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "reel");
    public static final ResourceLocation TAKE_DOWN = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "take_down_hook");

    public enum State {
        FLYING, ATTACHED, HANGING
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(GrapplingHook.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(GrapplingHook.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(GrapplingHook.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LONGEST = SynchedEntityData.defineId(GrapplingHook.class, EntityDataSerializers.INT);
    /** Each player's thrown hook. Only used on the server. */
    private static final Map<UUID, GrapplingHook> THROWN = new ConcurrentHashMap<>();

    private ItemStack item = ItemStack.EMPTY;
    private boolean shot;

    public GrapplingHook(EntityType<? extends GrapplingHook> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    public static void forgetAll() {
        THROWN.clear();
    }

    public static void init() {
        PlayerActions.handle(REEL, (player, length) -> {
            GrapplingHook hook = of(player);
            if (hook != null && hook.state() == State.ATTACHED) {
                hook.entityData.set(LENGTH, Math.clamp(length / 100F, 1, hook.longest()));
            }
        });
        PlayerActions.handle(TAKE_DOWN, (player, id) -> {
            if (player.level().getEntity(id) instanceof GrapplingHook hook && hook.state() == State.HANGING && hook.isByRope(player, 2.5)) {
                hook.takeDown(player);
            }
        });
    }

    public static GrapplingHook throwFrom(ServerPlayer player, int ropeLength) {
        return throwFrom(player, ropeLength, 1.4F, false);
    }

    /** @param shot with a bow or a crossbow, hard enough to get stuck in any wall */
    public static GrapplingHook throwFrom(ServerPlayer player, int ropeLength, float speed, boolean shot) {
        GrapplingHook hook = new GrapplingHook(ModEntities.GRAPPLING_HOOK.get(), player.level());
        hook.setOwner(player);
        hook.entityData.set(OWNER, player.getId());
        hook.entityData.set(LONGEST, ropeLength);
        hook.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed, 0);
        hook.shot = shot;
        THROWN.put(player.getUUID(), hook);
        player.level().addFreshEntity(hook);
        return hook;
    }

    /** The hook this player has thrown, or null. */
    public static GrapplingHook of(Player player) {
        GrapplingHook hook = THROWN.get(player.getUUID());
        return hook == null || hook.isRemoved() || hook.state() == State.HANGING ? null : hook;
    }

    /** Whether this player's rope is out. Also works in the player's own game. */
    public static boolean isOut(Player player) {
        return !player.level().getEntitiesOfClass(GrapplingHook.class, player.getBoundingBox().inflate(GrapplingHookItem.MOST_ROPE + 10), hook -> hook.ownerId() == player.getId() && hook.state() != State.HANGING).isEmpty();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide) {
            // In singleplayer, the player's own copy of the hook is in the same game.
            THROWN.values().remove(this);
        }
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    public float length() {
        return entityData.get(LENGTH);
    }

    /** All the rope there is. */
    public int longest() {
        return entityData.get(LONGEST);
    }

    // Grabbing

    /** Thrown by hand it needs an edge: a solid block with open air above it, next to a drop. */
    public static boolean canGrab(Level level, BlockPos pos, Direction side) {
        if (!level.getBlockState(pos).isCollisionShapeFullBlock(level, pos) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
            return false;
        }
        if (side.getAxis().isHorizontal()) {
            return true;
        }
        return side == Direction.UP && Direction.Plane.HORIZONTAL.stream().map(pos::relative)
                .anyMatch(beside -> level.getBlockState(beside).getCollisionShape(level, beside).isEmpty());
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide || state() != State.FLYING) {
            return;
        }
        if (!(getOwner() instanceof ServerPlayer player)) {
            discard();
        } else if (!(shot && level().getBlockState(hit.getBlockPos()).isFaceSturdy(level(), hit.getBlockPos(), hit.getDirection())) && !canGrab(level(), hit.getBlockPos(), hit.getDirection())) {
            comeBack(player, "hook_found_no_edge");
        } else {
            // Just outside the block, where there's light and room for the rope.
            setPos(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.06)));
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
            entityData.set(LENGTH, Math.clamp((float) ropeEnd(player).distanceTo(position()) + 0.5F, 1, longest()));
            entityData.set(STATE, State.ATTACHED.ordinal());
            level().playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    /** Where the rope is tied to a player. */
    public static Vec3 ropeEnd(Player player) {
        return player.position().add(0, 1.2, 0);
    }

    private void comeBack(ServerPlayer player, String why) {
        if (why != null) {
            player.displayClientMessage(Component.translatable("message.rhys_survival." + why), true);
        }
        level().playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.6F, 0.8F);
        discard();
    }

    public void comeBack(ServerPlayer player) {
        comeBack(player, null);
    }

    /** Lets go of the rope, and leaves it hanging for others. */
    public void leave(ItemStack hook) {
        item = hook;
        float drop = 1;
        while (drop < longest() && level().getBlockState(BlockPos.containing(getX(), getY() - drop, getZ())).getCollisionShape(level(), BlockPos.containing(getX(), getY() - drop, getZ())).isEmpty()) {
            drop++;
        }
        entityData.set(LENGTH, drop);
        entityData.set(STATE, State.HANGING.ordinal());
    }

    /** Close to a rope that hangs straight down. */
    public boolean isByRope(Player player, double distance) {
        double x = player.getX() - getX();
        double z = player.getZ() - getZ();
        return x * x + z * z < distance * distance && player.getY() < getY() + 1 && player.getY() + 2 > getY() - length();
    }

    private void takeDown(ServerPlayer player) {
        ItemStack back = item.isEmpty() ? new ItemStack(ModItems.GRAPPLING_HOOK.get()) : item;
        if (!player.getInventory().add(back)) {
            player.drop(back, false);
        }
        comeBack(player, null);
    }

    @Override
    public void tick() {
        if (state() == State.FLYING) {
            super.tick();
            if (!level().isClientSide && !isRemoved()) {
                if (!(getOwner() instanceof ServerPlayer player) || tickCount > 200) {
                    discard();
                } else if (distanceTo(player) > longest()) {
                    comeBack(player, "rope_too_short");
                }
            }
            return;
        }
        baseTick();
        if (level().isClientSide) {
            return;
        }
        // The spot it holds on to, whichever side it's on.
        boolean holds = BlockPos.betweenClosedStream(AABB.ofSize(position(), 0.3, 0.3, 0.3)).anyMatch(pos -> !level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty());
        if (state() == State.HANGING) {
            if (!holds) {
                level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), item.isEmpty() ? new ItemStack(ModItems.GRAPPLING_HOOK.get()) : item));
                discard();
                return;
            }
            level().players().stream().filter(player -> isByRope(player, 1)).forEach(GrapplingHook::isHolding);
            return;
        }
        if (!(getOwner() instanceof ServerPlayer player) || player.level() != level() || !player.isAlive()) {
            discard();
        } else if (!holds || distanceTo(player) > longest() + 8 || !player.getInventory().contains(stack -> stack.is(ModItems.GRAPPLING_HOOK))) {
            comeBack(player, null);
        } else if (ropeEnd(player).distanceTo(position()) > length() - 1) {
            isHolding(player);
        }
    }

    /** The rope catches you, and hanging still in it isn't cheating. */
    private static void isHolding(Player player) {
        player.resetFallDistance();
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            ((ServerConnectionAccessor) serverPlayer.connection).rhys$setAboveGroundTickCount(0);
        }
    }

    // Saving

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, 0);
        builder.define(OWNER, 0);
        builder.define(LENGTH, 1F);
        builder.define(LONGEST, GrapplingHookItem.ROPE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("State", state().ordinal());
        tag.putFloat("Length", length());
        tag.putInt("Longest", longest());
        if (!item.isEmpty()) {
            tag.put("Hook", item.save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STATE, Math.clamp(tag.getInt("State"), 0, State.values().length - 1));
        entityData.set(LENGTH, tag.getFloat("Length"));
        entityData.set(LONGEST, Math.max(tag.getInt("Longest"), 1));
        item = ItemStack.parse(registryAccess(), tag.getCompound("Hook")).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }
}
