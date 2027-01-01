package com.rhyslos.combat.archery;

import com.rhyslos.combat.Combat;
import com.rhyslos.rhylib.network.PlayerStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The fletching table finally does something: it's a crafting table for the better arrows. */
public final class Fletching {
    public static final TagKey<Item> NEEDS_TABLE = TagKey.create(Registries.ITEM, Combat.id("made_at_fletching_table"));
    /** 1 when a player has laid out something that needs the table, so their screen can say so. */
    public static final ResourceLocation HINT = Combat.id("needs_fletching_table");

    private Fletching() {
    }

    public static class Menu extends CraftingMenu {
        private final ContainerLevelAccess table;

        public Menu(int id, Inventory inventory, ContainerLevelAccess table) {
            super(id, inventory, table);
            this.table = table;
        }

        @Override
        public boolean stillValid(Player player) {
            return stillValid(table, player, Blocks.FLETCHING_TABLE);
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        if (!event.getLevel().getBlockState(pos).is(Blocks.FLETCHING_TABLE) || player.isSecondaryUseActive() || player.isSpectator() || event.isCanceled()) {
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && !event.getLevel().isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new Menu(id, inventory, ContainerLevelAccess.create(event.getLevel(), pos)), Component.translatable("block.minecraft.fletching_table")));
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    public static void check(AbstractContainerMenu menu, Player player, ResultContainer result) {
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        boolean wrong = !(menu instanceof Menu) && result.getItem(0).is(NEEDS_TABLE);
        if (wrong) {
            result.setItem(0, ItemStack.EMPTY);
            menu.setRemoteSlot(0, ItemStack.EMPTY);
            server.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));
        }
        PlayerStats.send(server, HINT, wrong ? 1 : 0);
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerStats.send(player, HINT, 0);
        }
    }
}
