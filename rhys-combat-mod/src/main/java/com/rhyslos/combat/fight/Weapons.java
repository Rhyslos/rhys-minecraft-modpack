package com.rhyslos.combat.fight;

import com.rhyslos.combat.shield.CombatShield;
import com.rhyslos.combat.shield.ShieldKind;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

/** Which weapons are fought with in our own way. Any sword from any mod counts as a normal sword. */
public final class Weapons {
    private Weapons() {
    }

    /** How someone fights with what they hold, or null when it's no weapon of ours. */
    public static Style style(LivingEntity fighter) {
        ItemStack held = fighter.getMainHandItem();
        if (held.getItem() instanceof TwoHanded weapon) {
            return weapon.style();
        }
        ItemStack other = fighter.getOffhandItem();
        if (!isSword(held)) {
            return isMirrored(fighter) ? Style.ONE_HANDED : null;
        }
        if (isSword(other)) {
            return held.getItem() instanceof Dagger && other.getItem() instanceof Dagger ? Style.DAGGERS : Style.DUAL;
        }
        return other.getItem() instanceof ShieldItem ? Style.SHIELD : Style.ONE_HANDED;
    }

    /** A normal sword or a dagger, which takes only one hand. */
    public static boolean isSword(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) && !(stack.getItem() instanceof TwoHanded);
    }

    /** With the weapon in the other hand and nothing in this one, everything is the other way around. */
    public static boolean isMirrored(LivingEntity fighter) {
        return fighter.getMainHandItem().isEmpty() && isSword(fighter.getOffhandItem());
    }

    /** The hand that the weapon is in. With two, it's the right one. */
    public static EquipmentSlot hand(LivingEntity fighter) {
        return isMirrored(fighter) ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
    }

    public static ItemStack held(LivingEntity fighter) {
        return fighter.getItemBySlot(hand(fighter));
    }

    public static boolean isHeldBy(LivingEntity fighter) {
        return style(fighter) != null;
    }

    /** How many ticks they have to parry after they start to block. */
    public static int parryTicks(LivingEntity fighter) {
        ShieldKind shield = CombatShield.held(fighter);
        return style(fighter) != Style.SHIELD ? 5 : shield == null ? 8 : shield.parryTicks;
    }

    /** Whether they're holding up a shield or a weapon to block with. */
    public static boolean isBlocking(LivingEntity fighter) {
        ItemStack used = fighter.getUseItem();
        return fighter.isUsingItem() && isHeldBy(fighter) && (used.getItem() instanceof TwoHanded || used.getItem() instanceof ShieldItem || used.is(ItemTags.SWORDS));
    }
}
