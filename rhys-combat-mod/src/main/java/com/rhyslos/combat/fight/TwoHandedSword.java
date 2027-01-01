package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.List;

/** Hits are not made by clicking on someone, but by the swing itself. See Fight. */
public class TwoHandedSword extends SwordItem {
    public final ArmourMetal metal;

    public TwoHandedSword(ArmourMetal metal) {
        super(tier(metal), properties(metal).attributes(SwordItem.createAttributes(tier(metal), 5, -2.4F)));
        this.metal = metal;
    }

    private static Properties properties(ArmourMetal metal) {
        return metal == ArmourMetal.MITHRIL || metal == ArmourMetal.SINANITE || metal == ArmourMetal.NETHERITE ? new Properties().fireResistant() : new Properties();
    }

    /** The same as for normal swords of each metal. */
    private static Tier tier(ArmourMetal metal) {
        return switch (metal) {
            case COPPER -> tier(metal, 160, 1, 8);
            case BRONZE -> tier(metal, 230, 2, 12);
            case SILVER -> tier(metal, 200, 2, 16);
            case STEEL -> tier(metal, 900, 3, 12);
            case BLACK_STEEL -> tier(metal, 1000, 3.5F, 12);
            case MITHRIL -> tier(metal, 2800, 4, 18);
            case SINANITE -> tier(metal, 7000, 4, 12);
            case NETHERITE -> tier(metal, 2031, 4, 15);
            default -> tier(metal, 250, 2, 14);
        };
    }

    private static Tier tier(ArmourMetal metal, int life, float damage, int enchanting) {
        return new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, life, 1, damage, enchanting, () -> Ingredient.of(ModItems.ingot(metal)));
    }

    public static boolean isHeldBy(LivingEntity fighter) {
        return fighter.getMainHandItem().getItem() instanceof TwoHandedSword;
    }

    // Blocking

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sword = player.getItemInHand(hand);
        Fighter fighter = Fighter.of(player);
        if (hand != InteractionHand.MAIN_HAND || fighter.isBusy() || Fight.isExhausted(player)) {
            return InteractionResultHolder.fail(sword);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(sword);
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
        for (String line : new String[]{"tooltip.rhys_combat.sword_cut", "tooltip.rhys_combat.sword_heavy", "tooltip.rhys_combat.sword_block"}) {
            lines.add(Component.translatable(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
