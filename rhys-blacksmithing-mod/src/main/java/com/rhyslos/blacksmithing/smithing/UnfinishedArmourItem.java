package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/** Armour that's being put together on an armour stand. You only hold one if the stand broke, and then you can take it apart. */
public class UnfinishedArmourItem extends Item {
    public UnfinishedArmourItem(Properties properties) {
        super(properties);
    }

    static ItemStack of(List<ItemStack> pieces) {
        ItemStack stack = new ItemStack(ModItems.UNFINISHED_ARMOUR.get());
        stack.set(ModComponents.PIECES, ItemContainerContents.fromItems(pieces));
        return stack;
    }

    /** What's on it so far. Empty for anything else. */
    public static List<ItemStack> pieces(ItemStack stack) {
        return stack.getOrDefault(ModComponents.PIECES, ItemContainerContents.EMPTY).nonEmptyStream().toList();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        List<ItemStack> pieces = pieces(held);
        player.setItemInHand(hand, ItemStack.EMPTY);
        pieces.forEach(piece -> player.getInventory().placeItemBackInInventory(piece));
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        pieces(stack).forEach(piece -> lines.add(piece.getHoverName().copy().withStyle(ChatFormatting.GRAY)));
        lines.add(Component.translatable("tooltip.rhys_blacksmithing.take_apart").withStyle(ChatFormatting.GRAY));
    }
}
