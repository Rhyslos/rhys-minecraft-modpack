package com.rhyslos.combat.armour;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class PatternItem extends Item {
    public final Pattern pattern;

    public PatternItem(Pattern pattern) {
        super(new Properties().stacksTo(1));
        this.pattern = pattern;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (pattern.kind() == Kind.LEATHER) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.rhys_combat.pattern_for_leather"), true);
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }
        if (player instanceof ServerPlayer student) {
            boolean news = pattern.study(student);
            player.displayClientMessage(Component.translatable(news ? "message.rhys_combat.pattern_learned" : "message.rhys_combat.pattern_known"), true);
            level.playSound(null, player.blockPosition(), news ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        pattern.names().forEach(name -> lines.add(Component.literal("- ").append(name).withStyle(ChatFormatting.GRAY)));
        lines.add(Component.translatable(pattern.kind() == Kind.LEATHER ? "tooltip.rhys_combat.pattern_leather" : "tooltip.rhys_combat.pattern_metal").withStyle(ChatFormatting.DARK_GREEN));
    }
}
