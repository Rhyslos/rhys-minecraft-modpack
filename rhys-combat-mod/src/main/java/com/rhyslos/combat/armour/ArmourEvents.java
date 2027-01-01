package com.rhyslos.combat.armour;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/** What plate and chainmail are good for, and how much they slow you down. */
public final class ArmourEvents {
    private ArmourEvents() {
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        float less = protection(event.getEntity(), event.getSource());
        if (less > 0) {
            event.setAmount(event.getAmount() * (1 - less));
        }
    }

    /** From 0 to 1, how much of it is stopped because it's the right kind of armour. */
    public static float protection(LivingEntity wearer, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return 0;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(Tags.DamageTypes.IS_MAGIC)) {
            return Armour.covered(wearer, Kind.PLATE) * CombatConfig.PLATE_BONUS.get().floatValue();
        }
        if (source.getDirectEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity() && !source.is(DamageTypeTags.IS_EXPLOSION)) {
            return Armour.covered(wearer, Kind.MAIL) * CombatConfig.MAIL_BONUS.get().floatValue();
        }
        return 0;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArmorItem armour) || !CombatConfig.SPEC.isLoaded()) {
            return;
        }
        List<Part> parts = Armour.parts(event.getItemStack());
        // Netherite already has its own weight.
        if (parts.isEmpty() || parts.getFirst().metal() == ArmourMetal.NETHERITE) {
            return;
        }
        double slower = Armour.share(event.getItemStack(), Kind.PLATE) * CombatConfig.PLATE_SLOWS.get() + Armour.share(event.getItemStack(), Kind.MAIL) * CombatConfig.MAIL_SLOWS.get();
        if (slower > 0) {
            event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(Combat.id("armour_" + armour.getType().getName()), -slower, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.bySlot(armour.getEquipmentSlot()));
        }
    }
}
