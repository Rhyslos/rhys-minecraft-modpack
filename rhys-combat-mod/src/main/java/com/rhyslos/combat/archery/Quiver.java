package com.rhyslos.combat.archery;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.registry.ModAttachments;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** The quiver you wear, and the arrows in it. They're used before the ones in your inventory. */
public final class Quiver {
    public static final ResourceLocation SWITCH = Combat.id("switch_arrows");
    public static final ResourceLocation FILL = Combat.id("fill_quiver");
    /** 0 for none, 1 and 2 for small ones, 3 and 4 for large ones. The even numbers have arrows in them. */
    public static final ResourceLocation LOOK = Combat.id("quiver");
    /** Medium armour has room for more arrows. */
    private static final int ROOM_IN_ARMOUR = 4;

    /** An arrow that a bow has been handed, and might have used up. Only on the server, because in singleplayer your own game has a player with the same number. */
    private record Handed(ItemStack given, ItemStack kind, int count) {
    }

    private static final Map<Player, Handed> HANDED = new WeakHashMap<>();

    private Quiver() {
    }

    public static void init() {
        PlayerLooks.add(LOOK, player -> !(worn(player).getItem() instanceof QuiverItem item) ? 0 : (item.large ? 3 : 1) + (arrows(worn(player)).isEmpty() ? 0 : 1));
        PlayerActions.handle(SWITCH, (player, nothing) -> switchArrows(player));
        PlayerActions.handle(FILL, (player, nothing) -> {
            int filled = fill(player);
            if (isWearing(player)) {
                player.displayClientMessage(Component.translatable(filled > 0 ? "message.rhys_combat.quiver_filled" : isFull(player) ? "message.rhys_combat.quiver_full" : "message.rhys_combat.no_arrows", filled), true);
            }
        });
    }

    /** Arrows and bolts. */
    public static boolean isAmmo(ItemStack stack) {
        return stack.is(ItemTags.ARROWS) || stack.is(CombatCrossbow.BOLTS);
    }

    // What's in it

    public static List<ItemStack> arrows(ItemStack quiver) {
        return quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().map(ItemStack::copy).collect(Collectors.toCollection(ArrayList::new));
    }

    private static void put(ItemStack quiver, List<ItemStack> arrows) {
        arrows.removeIf(ItemStack::isEmpty);
        quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(arrows));
    }

    public static int count(ItemStack quiver) {
        return arrows(quiver).stream().mapToInt(ItemStack::getCount).sum();
    }

    /** One of each kind, with how many there are of it in all. */
    public static List<ItemStack> kinds(ItemStack quiver) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack arrow : arrows(quiver)) {
            ItemStack same = kinds.stream().filter(kind -> ItemStack.isSameItemSameComponents(kind, arrow)).findFirst().orElse(null);
            if (same == null) {
                kinds.add(arrow);
            } else {
                same.grow(arrow.getCount());
            }
        }
        return kinds;
    }

    /** The kind that's used next, or nothing. */
    public static ItemStack selected(ItemStack quiver) {
        List<ItemStack> kinds = kinds(quiver);
        return kinds.isEmpty() ? ItemStack.EMPTY : kinds.get(Math.min(quiver.getOrDefault(ModComponents.SELECTED, 0), kinds.size() - 1));
    }

    /** The one that's picked, or the next one that this weapon can shoot. */
    public static ItemStack next(ItemStack quiver, Predicate<ItemStack> fits) {
        List<ItemStack> kinds = kinds(quiver);
        int from = Math.min(quiver.getOrDefault(ModComponents.SELECTED, 0), Math.max(kinds.size() - 1, 0));
        for (int i = 0; i < kinds.size(); i++) {
            if (fits.test(kinds.get((from + i) % kinds.size()))) {
                return kinds.get((from + i) % kinds.size());
            }
        }
        return ItemStack.EMPTY;
    }

    /** Puts in as many as there's room for, and takes them from the stack. */
    public static int add(ItemStack quiver, ItemStack arrows, int capacity) {
        int fits = Math.min(capacity - count(quiver), arrows.getCount());
        if (!isAmmo(arrows) || fits <= 0) {
            return 0;
        }
        ItemStack selected = selected(quiver);
        List<ItemStack> inside = arrows(quiver);
        ItemStack added = arrows.split(fits);
        for (ItemStack stack : inside) {
            if (ItemStack.isSameItemSameComponents(stack, added)) {
                int room = Math.min(stack.getMaxStackSize() - stack.getCount(), added.getCount());
                stack.grow(room);
                added.shrink(room);
            }
        }
        inside.add(added);
        put(quiver, inside);
        select(quiver, selected);
        return fits;
    }

    private static void select(ItemStack quiver, ItemStack arrow) {
        List<ItemStack> kinds = kinds(quiver);
        for (int i = 0; i < kinds.size(); i++) {
            if (ItemStack.isSameItemSameComponents(kinds.get(i), arrow)) {
                quiver.set(ModComponents.SELECTED, i);
            }
        }
    }

    // Wearing it

    public static ItemStack worn(Player player) {
        return player.getData(ModAttachments.QUIVER).getStackInSlot(0);
    }

    public static boolean isWearing(Player player) {
        return !worn(player).isEmpty();
    }

    public static void wear(Player player, ItemStack quiver) {
        player.getData(ModAttachments.QUIVER).setStackInSlot(0, quiver);
        changed(player);
    }

    public static void changed(Player player) {
        if (player instanceof ServerPlayer server) {
            PlayerLooks.update(server, LOOK);
        }
    }

    /** With medium armour there's room for more. */
    public static int capacity(Player player) {
        int room = worn(player).getItem() instanceof QuiverItem quiver ? quiver.size : 0;
        for (ItemStack armour : player.getArmorSlots()) {
            room += room > 0 && Armour.isMedium(armour) ? ROOM_IN_ARMOUR : 0;
        }
        return room;
    }

    private static boolean isFull(Player player) {
        return count(worn(player)) >= capacity(player);
    }

    /** Puts arrows in the quiver someone wears. Returns how many fit. */
    public static int collect(Player player, ItemStack arrows) {
        if (!isWearing(player)) {
            return 0;
        }
        finish(player);
        int added = add(worn(player), arrows, capacity(player));
        if (added > 0) {
            changed(player);
        }
        return added;
    }

    /** Collects every arrow in the inventory. */
    public static int fill(ServerPlayer player) {
        int filled = 0;
        for (ItemStack stack : player.getInventory().items) {
            filled += isAmmo(stack) ? collect(player, stack) : 0;
        }
        if (filled > 0) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 0.9F);
        }
        return filled;
    }

    public static void switchArrows(ServerPlayer player) {
        ItemStack quiver = worn(player);
        finish(player);
        List<ItemStack> kinds = kinds(quiver);
        if (kinds.isEmpty()) {
            return;
        }
        quiver.set(ModComponents.SELECTED, (Math.min(quiver.getOrDefault(ModComponents.SELECTED, 0), kinds.size() - 1) + 1) % kinds.size());
        player.displayClientMessage(selected(quiver).getHoverName(), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    // Shooting

    /** Arrows you hold come first, then the quiver, and then the rest of the inventory. */
    @SubscribeEvent
    public static void onProjectile(LivingGetProjectileEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isWearing(player) || !(event.getProjectileWeaponItemStack().getItem() instanceof ProjectileWeaponItem weapon)) {
            return;
        }
        if (!ProjectileWeaponItem.getHeldProjectile(player, weapon.getSupportedHeldProjectiles(event.getProjectileWeaponItemStack())).isEmpty()) {
            return;
        }
        finish(player);
        ItemStack arrow = next(worn(player), weapon.getAllSupportedProjectiles(event.getProjectileWeaponItemStack()));
        if (arrow.isEmpty()) {
            return;
        }
        // The weapon takes an arrow from this one, and afterwards it's taken from the quiver too.
        if (!player.level().isClientSide) {
            HANDED.put(player, new Handed(arrow, arrow.copyWithCount(1), arrow.getCount()));
        }
        event.setProjectileItemStack(arrow);
    }

    /** Takes what was shot out of the quiver. */
    private static void finish(Player player) {
        Handed handed = player.level().isClientSide ? null : HANDED.remove(player);
        if (handed == null || handed.count == handed.given.getCount()) {
            return;
        }
        ItemStack quiver = worn(player);
        int used = handed.count - handed.given.getCount();
        ItemStack kind = handed.kind;
        List<ItemStack> inside = arrows(quiver);
        for (ItemStack stack : inside) {
            if (used > 0 && ItemStack.isSameItemSameComponents(stack, kind)) {
                int taken = Math.min(stack.getCount(), used);
                stack.shrink(taken);
                used -= taken;
            }
        }
        put(quiver, inside);
        changed(player);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        finish(event.getEntity());
    }

    // Picking up and dropping

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity item = event.getItemEntity();
        Player player = event.getPlayer();
        if (item.level().isClientSide || item.hasPickUpDelay() || item.getTarget() != null && !item.getTarget().equals(player.getUUID()) || !isAmmo(item.getItem()) || !isWearing(player)) {
            return;
        }
        ItemStack arrows = item.getItem().copy();
        int added = collect(player, arrows);
        if (added > 0) {
            player.take(item, added);
            if (arrows.isEmpty()) {
                item.discard();
                event.setCanPickup(TriState.FALSE);
            } else {
                item.setItem(arrows);
            }
        }
    }

    /** It drops with everything else you carry. */
    @SubscribeEvent
    public static void onDeath(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isWearing(player) && !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            finish(player);
            ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), worn(player));
            item.setPickUpDelay(40);
            event.getDrops().add(item);
            wear(player, ItemStack.EMPTY);
        }
    }
}
