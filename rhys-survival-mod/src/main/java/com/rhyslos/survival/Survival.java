package com.rhyslos.survival;

import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.WaterPower;
import com.rhyslos.survival.bags.Bags;
import com.rhyslos.survival.crafting.FailedWood;
import com.rhyslos.survival.crafting.Stations;
import com.rhyslos.survival.food.FoodEvents;
import com.rhyslos.survival.grapple.GrapplingHook;
import com.rhyslos.survival.grapple.ShotHook;
import com.rhyslos.survival.ground.GroundItems;
import com.rhyslos.survival.hides.HideEvents;
import com.rhyslos.survival.light.PlantEvents;
import com.rhyslos.survival.light.TorchEvents;
import com.rhyslos.survival.registry.ModArmor;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModComponents;
import com.rhyslos.survival.registry.ModDataMaps;
import com.rhyslos.survival.water.Drinking;
import com.rhyslos.survival.water.ThirstEvents;
import com.rhyslos.survival.registry.ModEffects;
import com.rhyslos.survival.registry.ModEntities;
import com.rhyslos.survival.registry.ModItems;
import com.rhyslos.survival.registry.ModMenus;
import com.rhyslos.survival.registry.ModRecipes;
import com.rhyslos.survival.sleep.SleepEvents;
import com.rhyslos.survival.stone.StoneEvents;
import com.rhyslos.survival.temperature.TemperatureEvents;
import com.rhyslos.survival.wood.WaterWheelBlock;
import com.rhyslos.survival.wood.WoodEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(Survival.MOD_ID)
public class Survival {
    public static final String MOD_ID = RhyMods.SURVIVAL;
    private static final Logger LOGGER = LogUtils.getLogger();

    public Survival(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModArmor.MATERIALS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, SurvivalConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, SurvivalClientConfig.SPEC);
        modBus.addListener(ModDataMaps::register);
        GroundItems.init();
        Drinking.init();
        Bags.init();
        GrapplingHook.init();
        WaterPower.addWheel((level, pos) -> level.getBlockState(pos).is(ModBlocks.WATER_WHEEL) && WaterWheelBlock.isTurning(level, pos));
        Skills.addPage(MOD_ID, "woodworking");
        SurvivalWiki.init();
        Skills.addLeftovers(FailedWood::collect);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> GrapplingHook.forgetAll());
        NeoForge.EVENT_BUS.register(WoodEvents.class);
        NeoForge.EVENT_BUS.register(ShotHook.class);
        NeoForge.EVENT_BUS.register(StoneEvents.class);
        NeoForge.EVENT_BUS.register(PlantEvents.class);
        NeoForge.EVENT_BUS.register(TemperatureEvents.class);
        NeoForge.EVENT_BUS.register(SleepEvents.class);
        NeoForge.EVENT_BUS.register(GroundItems.class);
        NeoForge.EVENT_BUS.register(TorchEvents.class);
        NeoForge.EVENT_BUS.register(ThirstEvents.class);
        NeoForge.EVENT_BUS.register(FoodEvents.class);
        NeoForge.EVENT_BUS.register(HideEvents.class);
        NeoForge.EVENT_BUS.register(Bags.class);
        NeoForge.EVENT_BUS.register(Stations.class);
        LOGGER.info("Rhy's Survival Mod loaded");
    }
}
