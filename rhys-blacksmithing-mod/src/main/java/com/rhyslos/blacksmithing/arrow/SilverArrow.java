package com.rhyslos.blacksmithing.arrow;

import com.rhyslos.blacksmithing.registry.ModEntities;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Flies like any arrow, but hurts the undead more. MetalPowers does that. */
public class SilverArrow extends AbstractArrow {
    public SilverArrow(EntityType<? extends SilverArrow> type, Level level) {
        super(type, level);
    }

    public SilverArrow(Level level, LivingEntity shooter, ItemStack arrow, ItemStack weapon) {
        super(ModEntities.SILVER_ARROW.get(), shooter, level, arrow, weapon);
    }

    public SilverArrow(Level level, double x, double y, double z, ItemStack arrow) {
        super(ModEntities.SILVER_ARROW.get(), x, y, z, level, arrow, null);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.SILVER_ARROW.get());
    }
}
