package com.rhyslos.atlas;

import com.rhyslos.atlas.map.AtlasStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.UUID;
import java.util.function.Consumer;

/** A book with a map in it. The book only knows the number of its map. */
public class AtlasItem extends Item {
    /** Set by the player's own game, to open the screen. */
    public static Consumer<ItemStack> onOpen = book -> {
    };

    public AtlasItem() {
        super(new Properties().stacksTo(1));
    }

    /** Null while the book is brand new. */
    public static UUID idOrNull(ItemStack book) {
        return book.get(Atlas.MAP_ID.get());
    }

    /** A new book gets its own map the first time someone asks. */
    public static UUID id(ItemStack book) {
        UUID id = idOrNull(book);
        if (id == null) {
            id = UUID.randomUUID();
            setId(book, id);
        }
        return id;
    }

    public static void setId(ItemStack book, UUID id) {
        book.set(Atlas.MAP_ID.get(), id);
    }

    @Override
    public void inventoryTick(ItemStack book, Level level, Entity entity, int slot, boolean selected) {
        MinecraftServer server = level.getServer();
        if (server != null && (idOrNull(book) == null || entity.tickCount % 20 == 0)) {
            // Also makes a linked book remember the shared map directly.
            UUID now = AtlasStore.of(server).resolve(id(book));
            if (!now.equals(idOrNull(book))) {
                setId(book, now);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (level.isClientSide) {
            onOpen.accept(book);
        }
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean changedSlot) {
        return changedSlot || !before.is(after.getItem());
    }
}
