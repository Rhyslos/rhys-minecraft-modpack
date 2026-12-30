package com.rhyslos.atlas;

import com.rhyslos.atlas.map.AtlasMap;
import com.rhyslos.atlas.map.AtlasStore;
import com.rhyslos.atlas.map.DimensionMap;
import com.rhyslos.atlas.map.MapTile;
import com.rhyslos.atlas.map.Mark;
import com.rhyslos.atlas.map.Surveying;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.Cartography;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Copying and linking atlases. Cartographers do it, or a cartography table when there aren't any. */
public class CartographerWork implements Cartography.Atlases {
    @Override
    public int count(ServerPlayer player) {
        return AtlasStore.carried(player).size();
    }

    @Override
    public boolean canLink() {
        return AtlasConfig.SHARING.get() != AtlasConfig.Sharing.OFF;
    }

    @Override
    public boolean copy(ServerPlayer player) {
        List<ItemStack> books = AtlasStore.books(player);
        if (books.isEmpty()) {
            return false;
        }
        // The one in your hand, if you're holding one.
        ItemStack book = player.getMainHandItem().getItem() instanceof AtlasItem ? player.getMainHandItem() : books.getFirst();
        player.getInventory().placeItemBackInInventory(AtlasStore.copy(player.server, book));
        return true;
    }

    @Override
    public boolean link(ServerPlayer player) {
        if (!canLink() || count(player) < 2) {
            return false;
        }
        AtlasStore.link(player.server, AtlasStore.carried(player));
        AtlasStore store = AtlasStore.of(player.server);
        AtlasStore.books(player).forEach(book -> AtlasItem.setId(book, store.resolve(AtlasItem.id(book))));
        return true;
    }

    @Override
    public void sketch(ServerPlayer player, ServerLevel level, Map<ChunkPos, int[]> way, List<Cartography.Landmark> landmarks) {
        for (UUID id : AtlasStore.carried(player)) {
            AtlasMap atlas = AtlasStore.map(player.server, id);
            DimensionMap map = atlas.in(level.dimension().location());
            way.forEach((pos, road) -> {
                // A little land on both sides, so the road isn't floating on empty paper.
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        ChunkPos next = new ChunkPos(pos.x + x, pos.z + z);
                        if (!map.isSeen(next) && map.tile(next) == MapTile.EMPTY) {
                            map.draw(next, MapTile.guess(level, next), new int[0], true);
                        }
                    }
                }
                map.draw(pos, map.tile(pos) == MapTile.EMPTY ? MapTile.guess(level, pos) : map.tile(pos), road, true);
            });
            landmarks.forEach(landmark -> map.mark(Surveying.toMark(landmark)));
            atlas.setDirty();
        }
    }

    @Override
    public void mark(ServerPlayer player, ServerLevel level, Cartography.Landmark landmark) {
        for (UUID id : AtlasStore.carried(player)) {
            AtlasMap atlas = AtlasStore.map(player.server, id);
            Mark mark = Surveying.toMark(landmark);
            if (atlas.in(level.dimension().location()).mark(mark)) {
                atlas.setDirty();
            }
        }
    }

    // Without the villager mod

    public static void onTable(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (RhyMods.isInstalled(RhyMods.VILLAGERS) || !(event.getItemStack().getItem() instanceof AtlasItem) || !event.getLevel().getBlockState(event.getPos()).is(Blocks.CARTOGRAPHY_TABLE)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(useTable(serverPlayer), true);
            serverPlayer.serverLevel().playSound(null, event.getPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 1, 1);
        }
    }

    /** Links when you carry several maps, and copies when you carry one. */
    public static Component useTable(ServerPlayer player) {
        Cartography.Atlases work = Cartography.atlases();
        int emeralds = AtlasConfig.LINK_EMERALDS.get();
        if (work.count(player) >= 2 && work.canLink()) {
            if (emeralds > 0 && !take(player, Items.EMERALD, emeralds)) {
                return Component.translatable("message.rhys_atlas.link_needs", emeralds);
            }
            work.link(player);
            return Component.translatable("message.rhys_atlas.linked");
        }
        if (!player.getInventory().contains(new ItemStack(Items.BOOK)) || !player.getInventory().contains(new ItemStack(Items.INK_SAC))) {
            return Component.translatable(work.canLink() ? "message.rhys_atlas.copy_needs" : "message.rhys_atlas.copy_needs_only");
        }
        take(player, Items.BOOK, 1);
        take(player, Items.INK_SAC, 1);
        work.copy(player);
        return Component.translatable("message.rhys_atlas.copied");
    }

    private static boolean take(ServerPlayer player, Item item, int amount) {
        if (player.getInventory().countItem(item) < amount) {
            return false;
        }
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), amount, player.inventoryMenu.getCraftSlots());
        return true;
    }
}
