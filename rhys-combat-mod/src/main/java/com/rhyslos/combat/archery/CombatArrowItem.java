package com.rhyslos.combat.archery;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class CombatArrowItem extends ArrowItem {
    public final ArrowKind kind;

    public CombatArrowItem(ArrowKind kind) {
        super(new Properties());
        this.kind = kind;
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, ItemStack weapon) {
        return new CombatArrow(level, shooter, ammo.copyWithCount(1), weapon, kind);
    }

    /** From a dispenser. */
    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        CombatArrow arrow = new CombatArrow(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), kind);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.rhys_combat." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
