package com.rhyslos.blacksmithing.arrow;

import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModEntities;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Blows up where it lands, and sets the creatures around it on fire. Blocks and dropped items are left alone. */
public class ExplosiveArrow extends AbstractArrow {
    private static final int BURN_SECONDS = 6;
    private static final ExplosionDamageCalculator ONLY_CREATURES = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return isCreature(entity);
        }
    };

    public ExplosiveArrow(EntityType<? extends ExplosiveArrow> type, Level level) {
        super(type, level);
    }

    public ExplosiveArrow(Level level, LivingEntity shooter, ItemStack arrow, ItemStack weapon) {
        super(ModEntities.EXPLOSIVE_ARROW.get(), shooter, level, arrow, weapon);
    }

    public ExplosiveArrow(Level level, double x, double y, double z, ItemStack arrow) {
        super(ModEntities.EXPLOSIVE_ARROW.get(), x, y, z, level, arrow, null);
    }

    private static boolean isCreature(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof ArmorStand);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.EXPLOSIVE_ARROW.get());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !inGround) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            explode(result.getLocation());
            discard();
        }
    }

    private void explode(Vec3 at) {
        float radius = BlacksmithingConfig.EXPLOSIVE_ARROW_RADIUS.get().floatValue();
        level().explode(this, damageSources().explosion(this, getOwner()), ONLY_CREATURES, at.x, at.y, at.z, radius, false,
                BlacksmithingConfig.EXPLOSIVE_ARROWS_BREAK_BLOCKS.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        // An explosion is felt twice as far as its radius.
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius * 2), ExplosiveArrow::isCreature)) {
            if (target.distanceToSqr(at) <= radius * radius * 4 && Explosion.getSeenPercent(at, target) > 0 && canBurn(target)) {
                target.igniteForSeconds(BURN_SECONDS);
            }
        }
    }

    /** Players who can't hurt each other can't set each other on fire either. */
    private boolean canBurn(LivingEntity target) {
        return !(target instanceof Player other && getOwner() instanceof Player owner && other != owner && !owner.canHarmPlayer(other));
    }
}
