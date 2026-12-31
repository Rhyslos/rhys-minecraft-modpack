package com.rhyslos.survival.ground;

import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Dropped blocks stay on the ground until someone picks them up by hand. */
public final class GroundItems {
    public static final ResourceLocation PICK_UP = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "pick_up");

    private GroundItems() {
    }

    public static void init() {
        PlayerActions.handle(PICK_UP, (player, id) -> {
            if (player.level().getEntity(id) instanceof ItemEntity item) {
                pickUp(player, item);
            }
        });
    }

    /** Blocks only. Seeds and other things that happen to be planted as a block are picked up as usual. */
    public static boolean isPickedUpByHand(ItemStack stack) {
        return SurvivalConfig.PICK_UP_BLOCKS_BY_HAND.get() && stack.getItem() instanceof BlockItem && !(stack.getItem() instanceof ItemNameBlockItem);
    }

    @SubscribeEvent
    public static void onTouch(ItemEntityPickupEvent.Pre event) {
        if (isPickedUpByHand(event.getItemEntity().getItem())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    /** The dropped block a player is looking at, if there is one within reach. */
    public static Optional<ItemEntity> lookedAt(Player player, double reach) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1).scale(reach));
        return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(from, to).inflate(1), item -> isPickedUpByHand(item.getItem())).stream()
                // A little bigger than it looks, so it's easy to hit.
                .filter(item -> item.getBoundingBox().inflate(0.12).clip(from, to).isPresent() || item.getBoundingBox().inflate(0.12).contains(from))
                .min(Comparator.comparingDouble(item -> item.distanceToSqr(from)));
    }

    /** Takes the block, and any more of the same kind lying right next to it. */
    /** Something that still can't be picked up after a while was put there to be looked at. */
    private static boolean isOnDisplay(ItemEntity item) {
        return item.hasPickUpDelay() && item.tickCount > 60;
    }

    public static void pickUp(ServerPlayer player, ItemEntity clicked) {
        // The same reach as for blocks, with a little extra in case of lag.
        double extraReach = player.blockInteractionRange() - player.entityInteractionRange() + 1;
        if (!clicked.isAlive() || isOnDisplay(clicked) || !isPickedUpByHand(clicked.getItem()) || player.isSpectator() || !player.canInteractWithEntity(clicked, extraReach)) {
            return;
        }
        Item kind = clicked.getItem().getItem();
        List<ItemEntity> pile = player.level().getEntitiesOfClass(ItemEntity.class, clicked.getBoundingBox().inflate(1), item -> item.isAlive() && !isOnDisplay(item) && item.getItem().is(kind));
        for (ItemEntity item : pile) {
            ItemStack stack = item.getItem();
            int before = stack.getCount();
            player.getInventory().add(stack);
            int taken = before - stack.getCount();
            if (taken > 0) {
                player.take(item, taken);
                player.awardStat(Stats.ITEM_PICKED_UP.get(kind), taken);
                player.onItemPickup(item);
            }
            if (stack.isEmpty()) {
                item.discard();
            } else if (taken > 0) {
                item.setItem(stack.copy());
            }
        }
    }
}
