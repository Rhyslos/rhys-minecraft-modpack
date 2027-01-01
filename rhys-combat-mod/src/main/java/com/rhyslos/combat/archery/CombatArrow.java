package com.rhyslos.combat.archery;

import com.rhyslos.combat.registry.ModEntities;
import com.rhyslos.combat.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** What the different arrows do is in ArcheryEvents. */
public class CombatArrow extends AbstractArrow {
    public final ArrowKind kind;
    /** Whether it's a short one for crossbows. */
    public final boolean bolt;

    public CombatArrow(EntityType<? extends CombatArrow> type, Level level, ArrowKind kind, boolean bolt) {
        super(type, level);
        this.kind = kind;
        this.bolt = bolt;
        setBaseDamage(kind.damage);
    }

    public CombatArrow(Level level, LivingEntity shooter, ItemStack arrow, ItemStack weapon, ArrowKind kind, boolean bolt) {
        super((bolt ? ModEntities.BOLTS : ModEntities.ARROWS).get(kind).get(), shooter, level, arrow, weapon);
        this.kind = kind;
        this.bolt = bolt;
        begin();
    }

    public CombatArrow(Level level, double x, double y, double z, ItemStack arrow, ArrowKind kind, boolean bolt) {
        super((bolt ? ModEntities.BOLTS : ModEntities.ARROWS).get(kind).get(), x, y, z, level, arrow, null);
        this.kind = kind;
        this.bolt = bolt;
        begin();
    }

    private void begin() {
        setBaseDamage(kind.damage);
        if (kind == ArrowKind.FIRE) {
            // A burning arrow sets what it hits on fire, and water puts it out.
            igniteForSeconds(100);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (kind == ArrowKind.FIRE && !level().isClientSide) {
            // The cloth has burned away.
            pickup = Pickup.DISALLOWED;
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        // Asked for while the arrow is being made, before its kind is known.
        return new ItemStack((bolt ? ModItems.BOLTS : ModItems.ARROWS).get(kind == null ? ArrowKind.HUNTING : kind).get());
    }
}
