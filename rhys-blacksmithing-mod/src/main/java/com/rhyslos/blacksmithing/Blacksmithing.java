package com.rhyslos.blacksmithing;

import com.rhyslos.rhylib.shared.ArmourPieces;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.blacksmithing.metal.MetalEvents;
import com.rhyslos.blacksmithing.metal.MetalPowers;
import com.rhyslos.blacksmithing.metal.Quenching;
import com.rhyslos.blacksmithing.registry.ModArmor;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModEntities;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.registry.ModMenus;
import com.rhyslos.blacksmithing.registry.ModParticles;
import com.rhyslos.blacksmithing.registry.ModRecipes;
import com.rhyslos.blacksmithing.smithing.ArmourStands;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.blacksmithing.smithing.SmithingEvents;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Blacksmithing.MOD_ID)
public class Blacksmithing {
    public static final String MOD_ID = RhyMods.BLACKSMITHING;

    public Blacksmithing(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModArmor.MATERIALS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(() -> {
            DispenserBlock.registerProjectileBehavior(ModItems.EXPLOSIVE_ARROW.get());
            DispenserBlock.registerProjectileBehavior(ModItems.SILVER_ARROW.get());
        }));
        ArmourPieces.blackSteelBonus = BlacksmithingConfig.BLACK_STEEL_BONUS;
        container.registerConfig(ModConfig.Type.SERVER, BlacksmithingConfig.SPEC);
        Forging.init();
        Skills.addPage(MOD_ID, "smithing");
        SmithingWiki.init();
        Skills.addLeftovers(FailedWorkItem::collect);
        NeoForge.EVENT_BUS.register(MetalEvents.class);
        NeoForge.EVENT_BUS.register(MetalPowers.class);
        NeoForge.EVENT_BUS.register(Quenching.class);
        NeoForge.EVENT_BUS.register(SmithingEvents.class);
        NeoForge.EVENT_BUS.register(ArmourStands.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
