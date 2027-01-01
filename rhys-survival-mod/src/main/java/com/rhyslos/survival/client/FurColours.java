package com.rhyslos.survival.client;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.Map;

/** Clothes look like Minecraft's leather armour, in the colours of the fur. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FurColours {
    private record Colours(int cloth, int trim) {
        int of(int layer) {
            return layer == 0 ? cloth : trim;
        }
    }

    private static final Colours RABBIT = new Colours(0xFFC9A274, 0xFFFFF0D8);
    private static final Colours FUR = new Colours(0xFF9A8873, 0xFFE8DCCB);
    private static final Colours BEAR = new Colours(0xFFF7F4EC, 0xFFFFFFFF);
    private static final Colours GOAT = new Colours(0xFFB89468, 0xFFFFFFFF);
    private static final Colours LINED = new Colours(0xFF8A4F2A, 0xFFFFFFFF);

    private FurColours() {
    }

    private static Map<Item, Colours> all() {
        return Map.of(ModItems.RABBIT_FUR_HOOD.get(), RABBIT, ModItems.RABBIT_FUR_WRAPS.get(), RABBIT, ModItems.FUR_HOOD.get(), FUR, ModItems.FUR_CLOAK.get(), FUR,
                ModItems.BEAR_FUR_HOOD.get(), BEAR, ModItems.BEAR_FUR_COAT.get(), BEAR, ModItems.GOAT_BOOTS.get(), GOAT, ModItems.FUR_LINED_BOOTS.get(), LINED);
    }

    @SubscribeEvent
    public static void colourIcons(RegisterColorHandlersEvent.Item event) {
        all().forEach((item, colours) -> event.register((stack, layer) -> colours.of(layer), item));
    }

    @SubscribeEvent
    public static void colourWorn(RegisterClientExtensionsEvent event) {
        all().forEach((item, colours) -> event.registerItem(new IClientItemExtensions() {
            @Override
            public int getArmorLayerTintColor(ItemStack stack, LivingEntity wearer, ArmorMaterial.Layer layer, int index, int dye) {
                return colours.of(index);
            }
        }, item));
    }
}
