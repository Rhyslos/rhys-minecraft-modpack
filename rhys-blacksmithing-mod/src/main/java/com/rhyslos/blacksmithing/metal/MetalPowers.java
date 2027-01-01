package com.rhyslos.blacksmithing.metal;

import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.arrow.SilverArrow;
import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Silver hurts the undead, and black steel holds against explosions. */
public final class MetalPowers {
    private MetalPowers() {
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        if (hurt.getType().is(EntityTypeTags.UNDEAD) && isSilver(event.getSource())) {
            event.setAmount(event.getAmount() * (1 + BlacksmithingConfig.SILVER_BONUS.get().floatValue()));
            if (hurt.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, hurt.getX(), hurt.getY(0.6), hurt.getZ(), 10, hurt.getBbWidth() / 3, hurt.getBbHeight() / 4, hurt.getBbWidth() / 3, 0.1);
            }
        }
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * (1 - againstExplosions(hurt)));
        }
    }

    private static boolean isSilver(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof SilverArrow) {
            return true;
        }
        return direct instanceof LivingEntity attacker && direct == source.getEntity() && !source.is(DamageTypeTags.IS_EXPLOSION) && Metal.ofGear(attacker.getMainHandItem()) == Metal.SILVER;
    }

    /** From 0 to 1, how much of an explosion the black steel you wear stops. */
    public static float againstExplosions(LivingEntity wearer) {
        float covered = 0;
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (stack.getItem() instanceof ArmorItem armour) {
                ArmourPieces.Maker maker = ArmourPieces.maker();
                float share = maker != null ? maker.share(stack, Metal.BLACK_STEEL.id()) : Metal.ofGear(stack) == Metal.BLACK_STEEL ? 1 : 0;
                covered += share * ArmourPieces.partOfBody(armour.getType());
            }
        }
        return covered * ArmourPieces.blackSteelBonus.get().floatValue();
    }
}
