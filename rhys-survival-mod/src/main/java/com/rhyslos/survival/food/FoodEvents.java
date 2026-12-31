package com.rhyslos.survival.food;

import com.rhyslos.rhylib.shared.KeepsFood;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.bags.BagsMenu;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Keeps food up to date wherever a player can see it, and makes eating the same thing less filling. */
public final class FoodEvents {
    private FoodEvents() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Diet diet = player.getData(ModAttachments.DIET);
            diet.foodBefore = player.getFoodData().getFoodLevel();
            diet.saturationBefore = player.getFoodData().getSaturationLevel();
            if (player.tickCount % 10 == 0) {
                ageInventory(player);
            }
        }
    }

    public static void ageInventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        long now = Spoiling.now(player.serverLevel());
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            boolean isNew = !stack.has(ModComponents.FRESHNESS);
            Spoiling.update(stack, now, false);
            if (isNew && stack.has(ModComponents.FRESHNESS)) {
                joinOthers(inventory, i);
            }
        }
    }

    /** Food that was just made doesn't have a date yet, so it couldn't join the stack it belongs in. */
    private static void joinOthers(Inventory inventory, int slot) {
        ItemStack stack = inventory.getItem(slot);
        for (int i = 0; i < inventory.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack other = inventory.getItem(i);
            if (i != slot && ItemStack.isSameItemSameComponents(stack, other)) {
                int moved = Math.min(stack.getCount(), other.getMaxStackSize() - other.getCount());
                other.grow(moved);
                stack.shrink(moved);
            }
        }
        if (stack.isEmpty()) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onItemAppears(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && event.getLevel() instanceof ServerLevel level) {
            Spoiling.update(item.getItem(), Spoiling.now(level), false);
        }
    }

    // Containers

    @SubscribeEvent
    public static void onClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getData(ModAttachments.DIET).lastClicked = event.getPos();
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player && ageContainer(player, event.getContainer())) {
            event.getContainer().broadcastFullState();
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ageContainer(player, event.getContainer());
        }
    }

    private static boolean ageContainer(ServerPlayer player, AbstractContainerMenu menu) {
        long now = Spoiling.now(player.serverLevel());
        Boolean cellar = null;
        boolean found = false;
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory || !Spoiling.spoils(slot.getItem())
                    // What a furnace has made only starts to get older when it's taken out. If it was marked in there,
                    // it wouldn't be the same as the next piece any more, and the furnace would stop.
                    || !slot.mayPlace(slot.getItem())) {
                continue;
            }
            if (cellar == null) {
                cellar = !(menu instanceof BagsMenu) && Spoiling.isCellar(player.level(), player.getData(ModAttachments.DIET).lastClicked);
            }
            boolean keeps = cellar || slot.container instanceof KeepsFood container && container.keepsFood();
            Spoiling.update(slot.getItem(), now, keeps);
            slot.setChanged();
            found = true;
        }
        return found;
    }

    // Variety

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        if (food == null || !SurvivalConfig.VARIETY.get() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Diet diet = player.getData(ModAttachments.DIET);
        float worth = diet.worth(event.getItem().getItem());
        diet.eat(event.getItem().getItem());
        FoodData data = player.getFoodData();
        int level = Math.min(diet.foodBefore + Math.max(Math.round(food.nutrition() * worth), 1), 20);
        data.setFoodLevel(level);
        data.setSaturation(Math.min(diet.saturationBefore + food.saturation() * worth, level));
    }
}
