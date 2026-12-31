package com.rhyslos.survival.crafting;

import net.minecraft.world.inventory.CraftingContainer;
import com.rhyslos.survival.food.Freshness;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.survival.ModTags;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalConfig;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/** Some things can only be made at the woodworking bench. */
public final class Stations {
    /** 1 when a player has laid out something that needs the bench, so their screen can say so. */
    public static final ResourceLocation HINT = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "needs_woodworking_bench");

    private Stations() {
    }

    public static boolean needsBench(ItemStack result) {
        return SurvivalConfig.WOODWORKING_BENCH.get() && result.is(ModTags.MADE_AT_WOODWORKING_BENCH);
    }

    public static void check(AbstractContainerMenu menu, Player player, CraftingContainer grid, ResultContainer result) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        boolean wrong = !(menu instanceof WoodworkingMenu) && needsBench(result.getItem(0));
        // Some recipes only look at what kind of item it is, so rotten food has to be stopped here too.
        if (wrong || !result.getItem(0).isEmpty() && grid.getItems().stream().anyMatch(Freshness::isRotten)) {
            result.setItem(0, ItemStack.EMPTY);
            menu.setRemoteSlot(0, ItemStack.EMPTY);
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));
        }
        PlayerStats.send(serverPlayer, HINT, wrong ? 1 : 0);
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        clearHint(event.getEntity());
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        clearHint(event.getEntity());
    }

    private static void clearHint(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerStats.send(serverPlayer, HINT, 0);
        }
    }
}
