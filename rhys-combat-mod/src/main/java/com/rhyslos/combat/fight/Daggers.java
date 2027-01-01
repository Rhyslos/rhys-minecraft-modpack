package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** One in each hand. Weaker than the other weapons, but much quicker, and made for slipping in and out. */
public class Daggers extends TieredItem implements TwoHanded {
    private final ArmourMetal metal;

    public Daggers(ArmourMetal metal) {
        super(TwoHanded.tier(metal), TwoHanded.properties(metal).attributes(SwordItem.createAttributes(TwoHanded.tier(metal), 2, -1.6F)));
        this.metal = metal;
    }

    @Override
    public Style style() {
        return Style.DAGGERS;
    }

    @Override
    public ArmourMetal metal() {
        return metal;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return TwoHanded.block(player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        TwoHanded.explain(lines, "tooltip.rhys_combat.daggers", "tooltip.rhys_combat.daggers_dash", "tooltip.rhys_combat.sword_cut", "tooltip.rhys_combat.sword_heavy", "tooltip.rhys_combat.sword_block");
    }
}
