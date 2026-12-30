package com.rhyslos.survival.client;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.water.ClayPotBlock;
import com.rhyslos.survival.water.ClayPotItem;
import com.rhyslos.survival.water.WaterContents;
import com.rhyslos.survival.water.WaterskinItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Shows what kind of water something holds. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class WaterTooltips {
    private WaterTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var item = event.getItemStack().getItem();
        int size = item instanceof WaterskinItem skin ? skin.size() : item instanceof ClayPotItem ? ClayPotBlock.MAX_DRINKS : 0;
        WaterContents inside = WaterContents.get(event.getItemStack());
        if (inside.drinks() == 0) {
            if (size > 0) {
                event.getToolTip().add(Component.translatable("tooltip.rhys_survival.empty").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.rhys_survival.water." + inside.water().getSerializedName()).withStyle(ChatFormatting.GRAY));
        if (size > 0) {
            event.getToolTip().add(Component.translatable("tooltip.rhys_survival.amount", inside.drinks(), size).withStyle(ChatFormatting.GRAY));
        }
    }
}
