package com.rhyslos.combat.fight;

import com.rhyslos.combat.CombatConfig;
import com.rhyslos.combat.archery.BowKind;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** What skeletons carry, and how often they drop it. You see what they have, and that's what they drop. */
public final class SkeletonArms {
    private SkeletonArms() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractSkeleton skeleton) || !(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        skeleton.goalSelector.addGoal(3, new SwordFightGoal(skeleton));
        ItemStack held = skeleton.getMainHandItem();
        // Only the ones that just came into the world with their normal weapon.
        if (!event.loadedFromDisk() && !held.isEnchanted() && (held.is(Items.BOW) || held.is(Items.STONE_SWORD) && skeleton.getType() == EntityType.WITHER_SKELETON)) {
            arm(skeleton, skeleton.getRandom());
        }
    }

    public static void arm(AbstractSkeleton skeleton, RandomSource random) {
        EntityType<?> type = skeleton.getType();
        boolean smithing = RhyMods.isInstalled(RhyMods.BLACKSMITHING);
        if (type == EntityType.WITHER_SKELETON) {
            if (random.nextFloat() < CombatConfig.WITHER_SWORDS.get()) {
                give(skeleton, melee(random, smithing ? ArmourMetal.BLACK_STEEL : ArmourMetal.IRON), CombatConfig.WITHER_DROPS.get());
            }
        } else if (type == EntityType.STRAY) {
            give(skeleton, random.nextFloat() < 0.35F ? bow(BowKind.LONGBOW) : bow(BowKind.HUNTING), CombatConfig.STRAY_DROPS.get());
        } else if (type == EntityType.BOGGED) {
            give(skeleton, bow(BowKind.CRUDE), CombatConfig.BOGGED_DROPS.get());
        } else if (type == EntityType.SKELETON) {
            if (random.nextFloat() < CombatConfig.SKELETON_MELEE.get()) {
                give(skeleton, melee(random, random.nextFloat() < 0.6F ? ArmourMetal.COPPER : smithing && random.nextBoolean() ? ArmourMetal.BRONZE : ArmourMetal.IRON), CombatConfig.SKELETON_DROPS.get());
            } else {
                give(skeleton, random.nextFloat() < 0.7F ? bow(BowKind.CRUDE) : bow(BowKind.HUNTING), CombatConfig.SKELETON_DROPS.get());
            }
        }
    }

    private static Item bow(BowKind kind) {
        return ModItems.BOWS.get(kind).get();
    }

    private static Item melee(RandomSource random, ArmourMetal metal) {
        return switch (random.nextInt(4)) {
            case 0 -> ModItems.BATTLE_AXES.get(metal).get();
            case 1 -> ModItems.SPEARS.get(metal).get();
            default -> ModItems.SWORDS.get(metal).get();
        };
    }

    private static void give(AbstractSkeleton skeleton, Item weapon, double chance) {
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        skeleton.setDropChance(EquipmentSlot.MAINHAND, (float) chance);
    }
}
