package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Metal that still needs some hits. Heat it again if it has gone cold. */
public class UnfinishedPieceItem extends Item {
    public UnfinishedPieceItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Work work = stack.get(ModComponents.WORK);
        return work == null ? super.getName(stack) : Component.translatable("item.rhys_blacksmithing.unfinished_piece.of", work.result().getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Work work = stack.get(ModComponents.WORK);
        if (work != null) {
            lines.add(Component.translatable("tooltip.rhys_blacksmithing.hits", work.hits(), work.needed()).withStyle(ChatFormatting.GRAY));
        }
    }
}
