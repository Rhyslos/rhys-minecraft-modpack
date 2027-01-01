package com.rhyslos.combat.archery;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/** Right-click to wear it. Right-click it with arrows in the inventory to put them in, and with nothing to take some out. */
public class QuiverItem extends Item {
    public final boolean large;
    public final int size;

    public QuiverItem(boolean large, int size) {
        super(new Properties().stacksTo(1));
        this.large = large;
        this.size = size;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(held);
        }
        ItemStack before = Quiver.worn(player);
        Quiver.wear(player, held.copy());
        Quiver.fill(server);
        level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("message.rhys_combat.wearing_quiver", Component.keybind("key.rhys_combat.switch_arrows")), true);
        return InteractionResultHolder.consume(before);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack quiver, ItemStack carried, Slot slot, ClickAction click, Player player, SlotAccess access) {
        if (click != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        int room = slot instanceof QuiverSlot ? Quiver.capacity(player) : size;
        if (carried.isEmpty()) {
            List<ItemStack> inside = Quiver.arrows(quiver);
            if (inside.isEmpty()) {
                return false;
            }
            access.set(inside.removeLast());
            quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inside));
        } else if (!carried.is(ItemTags.ARROWS) || Quiver.add(quiver, carried, room) == 0) {
            return carried.is(ItemTags.ARROWS);
        }
        player.playSound(carried.isEmpty() ? SoundEvents.BUNDLE_REMOVE_ONE : SoundEvents.BUNDLE_INSERT, 0.8F, 0.9F);
        slot.setChanged();
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return Quiver.count(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(13F * Quiver.count(stack) / size), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xC8A060;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemContainerContents contents = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (contents != null) {
            ItemUtils.onContainerDestroyed(entity, contents.nonEmptyItemsCopy());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (ItemStack kind : Quiver.kinds(stack)) {
            lines.add(Component.literal(kind.getCount() + " x ").append(kind.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.rhys_combat.quiver", size).withStyle(ChatFormatting.DARK_GREEN));
    }
}
