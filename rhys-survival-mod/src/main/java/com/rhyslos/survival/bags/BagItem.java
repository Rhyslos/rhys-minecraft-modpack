package com.rhyslos.survival.bags;

import com.rhyslos.survival.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/** A backpack or a pouch. Right-click to put it on. What's inside stays in it when you take it off. */
public class BagItem extends Item {
    public final Bags.Kind kind;

    public BagItem(Bags.Kind kind) {
        super(new Properties().stacksTo(1));
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        Bags bags = player.getData(ModAttachments.BAGS);
        if (!bags.get(kind).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.rhys_survival.already_wearing_bag"), true);
            return InteractionResultHolder.fail(stack);
        }
        bags.set(kind, stack.copy());
        Bags.changed(serverPlayer);
        level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("message.rhys_survival.open_bags", Component.keybind("key.rhys_survival.bags")), true);
        return InteractionResultHolder.consume(ItemStack.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.rhys_survival.wear_bag").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.rhys_survival.look_in_bag", Component.keybind("key.rhys_survival.bags")).withStyle(ChatFormatting.GRAY));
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
}
