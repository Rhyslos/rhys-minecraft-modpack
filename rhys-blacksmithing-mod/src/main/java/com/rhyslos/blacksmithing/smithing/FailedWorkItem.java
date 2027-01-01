package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** What's left when an attempt goes wrong. Each one is worth half an ingot, so two of them melt back into one. */
public class FailedWorkItem extends Item {
    public static final int PER_INGOT = 2;

    public FailedWorkItem(Properties properties) {
        super(properties);
    }

    /** @param ingots how many went into the attempt */
    public static ItemStack of(Metal metal, int ingots) {
        ItemStack stack = new ItemStack(ModItems.FAILED_METALWORK.get(), ingots);
        stack.set(ModComponents.METAL, metal);
        return stack;
    }

    /** For things that are put together at a crafting table. Half of the metal is lost. */
    public static void collect(ItemStack wanted, List<ItemStack> used, List<ItemStack> back) {
        for (Metal metal : Metal.values()) {
            int ingots = (int) used.stream().filter(stack -> Metal.ofIngot(stack) == metal).count();
            if (ingots > 0) {
                used.removeIf(stack -> Metal.ofIngot(stack) == metal);
                back.add(of(metal, ingots));
            }
        }
    }

    /** The metal, or null for anything else. */
    public static Metal metal(ItemStack stack) {
        return stack.is(ModItems.FAILED_METALWORK) ? stack.getOrDefault(ModComponents.METAL, Metal.IRON) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        Metal metal = metal(stack);
        return metal == null ? super.getName(stack) : Component.translatable("item.rhys_blacksmithing.failed_metalwork.of", Component.translatable("metal.rhys_blacksmithing." + metal.id()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.rhys_blacksmithing.failed_metalwork").withStyle(ChatFormatting.GRAY));
    }
}
