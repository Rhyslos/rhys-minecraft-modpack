package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.List;

/** A weapon for both hands. Hits are not made by clicking on someone, but by the swing itself. See Fight. */
public interface TwoHanded {
    Style style();

    ArmourMetal metal();

    static boolean isHeldBy(LivingEntity fighter) {
        return fighter.getMainHandItem().getItem() instanceof TwoHanded;
    }

    static Item.Properties properties(ArmourMetal metal) {
        return metal == ArmourMetal.MITHRIL || metal == ArmourMetal.SINANITE || metal == ArmourMetal.NETHERITE ? new Item.Properties().fireResistant() : new Item.Properties();
    }

    /** The same as for normal swords of each metal. */
    static Tier tier(ArmourMetal metal) {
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

    /** Right-click blocks. */
    static InteractionResultHolder<ItemStack> block(Player player, InteractionHand hand) {
        ItemStack weapon = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || Fighter.of(player).isBusy() || Fight.isExhausted(player)) {
            return InteractionResultHolder.fail(weapon);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(weapon);
    }

    static void explain(List<Component> lines, String... texts) {
        for (String text : texts) {
            lines.add(Component.translatable(text).withStyle(ChatFormatting.GRAY));
        }
    }
}
