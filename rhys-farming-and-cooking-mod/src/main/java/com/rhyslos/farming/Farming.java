package com.rhyslos.farming;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.farming.brewing.Drunk;
import com.rhyslos.farming.cooking.OvenMenu;
import com.rhyslos.farming.crops.GrowthEvents;
import com.rhyslos.farming.crops.WateringEvents;
import com.rhyslos.farming.forage.Foraging;
import com.rhyslos.farming.registry.ModAttachments;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModComponents;
import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.farming.registry.ModParticles;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.farming.seasons.Blizzard;
import com.rhyslos.farming.seasons.SeasonEvents;
import com.rhyslos.farming.seasons.SnowCover;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.Calendar;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Farming.MOD_ID)
public class Farming {
    public static final String MOD_ID = RhyMods.FARMING;

    public Farming(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModRecipes.MENUS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, FarmingConfig.SPEC);
        Calendar.start(() -> FarmingConfig.SPEC.isLoaded() ? FarmingConfig.DAYS_PER_MONTH.get() : FarmingConfig.DAYS_PER_MONTH.getDefault());
        OvenMenu.init();
        Skills.addPage(MOD_ID, "cooking");
        FarmingWiki.init();
        Skills.addLeftovers((wanted, used, back) -> {
            // Food you got wrong is still food, only not very good.
            if (wanted.has(DataComponents.FOOD)) {
                used.clear();
                back.add(new ItemStack(ModItems.dish("plain_mash")));
            }
        });
        NeoForge.EVENT_BUS.register(GrowthEvents.class);
        NeoForge.EVENT_BUS.register(WateringEvents.class);
        NeoForge.EVENT_BUS.register(SeasonEvents.class);
        NeoForge.EVENT_BUS.register(SnowCover.class);
        NeoForge.EVENT_BUS.register(Blizzard.class);
        NeoForge.EVENT_BUS.register(Foraging.class);
        NeoForge.EVENT_BUS.register(Drunk.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
