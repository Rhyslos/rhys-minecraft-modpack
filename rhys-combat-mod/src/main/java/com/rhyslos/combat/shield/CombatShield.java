package com.rhyslos.combat.shield;

import com.rhyslos.combat.Combat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

public class CombatShield extends ShieldItem {
    public final ShieldKind kind;

    public CombatShield(ShieldKind kind) {
        super(properties(kind));
        this.kind = kind;
    }

    private static Properties properties(ShieldKind kind) {
        Properties properties = new Properties().durability(kind.life);
        // The big one is heavy to carry, also when you don't block.
        return kind != ShieldKind.TOWER ? properties : properties.attributes(ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED,
                new AttributeModifier(Combat.id("tower_shield"), -0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.HAND).build());
    }

    /** The one somebody fights with, or null when it's Minecraft's own or none at all. */
    public static ShieldKind held(LivingEntity fighter) {
        return fighter.getOffhandItem().getItem() instanceof CombatShield shield ? shield.kind : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.rhys_combat." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
