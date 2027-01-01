package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** For keeping them away, and for riding. */
public class Spear extends TieredItem implements TwoHanded {
    private final ArmourMetal metal;

    public Spear(ArmourMetal metal) {
        super(TwoHanded.tier(metal), TwoHanded.properties(metal).attributes(SwordItem.createAttributes(TwoHanded.tier(metal), 4, -2.6F)));
        this.metal = metal;
    }

    @Override
    public Style style() {
        return Style.SPEAR;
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
        TwoHanded.explain(lines, "tooltip.rhys_combat.spear", "tooltip.rhys_combat.spear_cut", "tooltip.rhys_combat.spear_heavy", "tooltip.rhys_combat.sword_block");
        lines.add(Component.translatable("tooltip.rhys_combat.spear_throw", Component.keybind("key.rhys_combat.throw")).withStyle(ChatFormatting.GRAY));
    }
}
