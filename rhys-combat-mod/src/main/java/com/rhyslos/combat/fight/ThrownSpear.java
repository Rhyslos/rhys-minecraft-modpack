package com.rhyslos.combat.fight;

import com.rhyslos.combat.registry.ModEntities;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Sticks in the ground, or falls down by whoever it hit, until you pick it up again. */
public class ThrownSpear extends AbstractArrow {
    private static final EntityDataAccessor<ItemStack> SPEAR = SynchedEntityData.defineId(ThrownSpear.class, EntityDataSerializers.ITEM_STACK);

    private float damage = 8;
    private boolean done;

    public ThrownSpear(EntityType<? extends ThrownSpear> type, Level level) {
        super(type, level);
    }

    public ThrownSpear(Level level, LivingEntity thrower, ItemStack spear, float damage) {
        super(ModEntities.THROWN_SPEAR.get(), thrower, level, spear, null);
        this.damage = damage;
        entityData.set(SPEAR, spear.copy());
    }

    public ItemStack spear() {
        return entityData.get(SPEAR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPEAR, ItemStack.EMPTY);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.SPEARS.get(ArmourMetal.IRON).get());
    }

    /** It only hits once. */
    @Override
    protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
        return done ? null : super.findHitEntity(from, to);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity thrower = getOwner();
        DamageSource source = damageSources().trident(this, thrower == null ? this : thrower);
        float hurts = level() instanceof ServerLevel server ? EnchantmentHelper.modifyDamage(server, getPickupItemStackOrigin(), target, source, damage) : damage;
        done = true;
        if (target.hurt(source, hurts) && target instanceof LivingEntity living) {
            doKnockback(living, source);
            doPostHurtEffects(living);
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.02, -0.1, -0.02));
        playSound(SoundEvents.TRIDENT_HIT, 1, 1);
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    /** Arrows disappear after a minute, but a spear is worth too much for that. */
    @Override
    public void tickDespawn() {
        if (pickup != Pickup.ALLOWED) {
            super.tickDespawn();
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.contains("Hurts") ? tag.getFloat("Hurts") : damage;
        done = tag.getBoolean("Done");
        entityData.set(SPEAR, getPickupItemStackOrigin().copy());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Hurts", damage);
        tag.putBoolean("Done", done);
    }
}
