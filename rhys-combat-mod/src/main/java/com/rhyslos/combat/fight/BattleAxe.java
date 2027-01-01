package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Slower than the sword and hits harder, and it's made for breaking armour. It's no tool, so it doesn't cut wood. */
public class BattleAxe extends AxeItem implements TwoHanded {
    private final ArmourMetal metal;

    public BattleAxe(ArmourMetal metal) {
        super(TwoHanded.tier(metal), TwoHanded.properties(metal).attributes(AxeItem.createAttributes(TwoHanded.tier(metal), 7, -3)));
        this.metal = metal;
    }

    @Override
    public Style style() {
        return Style.AXE;
    }

    @Override
    public ArmourMetal metal() {
        return metal;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return TwoHanded.block(player, hand);
    }

    /** It doesn't take the bark off logs. Then you could never block next to a tree. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.PASS;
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
        TwoHanded.explain(lines, "tooltip.rhys_combat.battle_axe", "tooltip.rhys_combat.sword_cut", "tooltip.rhys_combat.sword_heavy", "tooltip.rhys_combat.sword_block");
    }
}
