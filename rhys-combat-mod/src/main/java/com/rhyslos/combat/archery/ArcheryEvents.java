package com.rhyslos.combat.archery;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatConfig;
import com.rhyslos.combat.fight.ThrownSpear;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/** What different arrows do to what they hit, getting them back, and sinew for bow strings. */
public final class ArcheryEvents {
    /** Arrows that are gone once they've hit something. */
    private static final TagKey<Item> USED_UP = TagKey.create(Registries.ITEM, Combat.id("used_up_arrows"));
    private static final TagKey<Item> PELTS = TagKey.create(Registries.ITEM, Combat.id("pelts"));
    private static final TagKey<EntityType<?>> HAS_SINEW = TagKey.create(Registries.ENTITY_TYPE, Combat.id("has_sinew"));

    private ArcheryEvents() {
    }

    /** The kind of our own arrow that hit, or null. */
    public static ArrowKind kind(Entity direct) {
        return direct instanceof CombatArrow arrow ? arrow.kind : null;
    }

    /** From 0 to 1, how much armour this arrow or bolt goes straight through. */
    public static float throughArmour(Entity direct) {
        float arrow = kind(direct) == ArrowKind.BODKIN ? CombatConfig.BODKIN_THROUGH_ARMOUR.get().floatValue() : 0;
        float crossbow = direct instanceof AbstractArrow shot && shot.getWeaponItem() != null && shot.getWeaponItem().getItem() instanceof CombatCrossbow weapon ? weapon.kind.throughArmour : 0;
        return 1 - (1 - arrow) * (1 - crossbow);
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity hit = event.getEntity();
        ArrowKind kind = kind(event.getSource().getDirectEntity());
        if (kind == ArrowKind.HUNTING) {
            if (hit instanceof Animal) {
                event.setAmount(event.getAmount() * (1 + CombatConfig.HUNTING_BONUS.get().floatValue()));
            } else if (hit.getArmorValue() >= 5) {
                event.setAmount(event.getAmount() * 0.65F);
            }
        }
        float through = throughArmour(event.getSource().getDirectEntity());
        if (through > 0) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * (1 - through));
        }
    }

    /** Most arrows can be picked up again where they hit someone. */
    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || arrow instanceof ThrownSpear || arrow.level().isClientSide || arrow.pickup != AbstractArrow.Pickup.ALLOWED || arrow.getPierceLevel() > 0) {
            return;
        }
        ItemStack stack = arrow.getPickupItemStackOrigin().copyWithCount(1);
        if (!stack.is(USED_UP) && arrow.level().random.nextDouble() < CombatConfig.ARROWS_BACK.get()) {
            LivingEntity hit = event.getEntity();
            ItemEntity item = new ItemEntity(hit.level(), hit.getX(), hit.getY(0.3), hit.getZ(), stack);
            item.setDefaultPickUpDelay();
            hit.level().addFreshEntity(item);
        }
    }

    /** Late, so the raw hides from the Survival mod are there already. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        if (animal.isBaby()) {
            return;
        }
        if (RhyMods.isInstalled(RhyMods.SURVIVAL) && animal.getType().is(HAS_SINEW)) {
            drop(event, new ItemStack(ModItems.SINEW.get(), 1 + animal.getRandom().nextInt(2)));
        }
        if (animal instanceof Animal && kind(event.getSource().getDirectEntity()) == ArrowKind.HUNTING && animal.getRandom().nextFloat() < 0.5F) {
            List<ItemStack> pelts = event.getDrops().stream().map(ItemEntity::getItem).filter(stack -> stack.is(PELTS)).toList();
            if (!pelts.isEmpty()) {
                drop(event, pelts.getFirst().copyWithCount(1));
            }
        }
    }

    private static void drop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity animal = event.getEntity();
        event.getDrops().add(new ItemEntity(animal.level(), animal.getX(), animal.getY() + 0.3, animal.getZ(), stack));
    }
}
