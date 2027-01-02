package com.rhyslos.terrain;

import com.mojang.serialization.MapCodec;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.wiki.Wiki;
import com.rhyslos.terrain.registry.ModBlocks;
import com.rhyslos.terrain.registry.ModItems;
import com.rhyslos.terrain.sea.ModSea;
import com.rhyslos.terrain.trees.MapleFeature;
import com.rhyslos.terrain.trees.WillowFeature;
import com.rhyslos.terrain.trees.YewFeature;
import com.rhyslos.terrain.wild.ModWild;
import com.rhyslos.terrain.world.DwarvenFeature;
import com.rhyslos.terrain.world.FoundationFeature;
import com.rhyslos.terrain.world.LowlandsFeature;
import com.rhyslos.terrain.world.MountainBiomes;
import com.rhyslos.terrain.world.OreFeature;
import com.rhyslos.terrain.world.PlanFunction;
import com.rhyslos.terrain.world.ReefFeature;
import com.rhyslos.terrain.world.RiverlandsFeature;
import com.rhyslos.terrain.world.RockFeature;
import com.rhyslos.terrain.world.SeaFeature;
import com.rhyslos.terrain.world.VanillaSurface;
import com.rhyslos.terrain.world.WaterFeature;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Terrain.MOD_ID)
public class Terrain {
    public static final String MOD_ID = RhyMods.TERRAIN;
    /** The world type to pick when making a world. */
    public static final ResourceKey<WorldPreset> WORLD = ResourceKey.create(Registries.WORLD_PRESET, id("rhys_world"));

    public static final DeferredRegister<MapCodec<? extends DensityFunction>> FUNCTIONS = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MOD_ID);
    public static final DeferredRegister<MapCodec<? extends SurfaceRules.RuleSource>> SURFACES = DeferredRegister.create(Registries.MATERIAL_RULE, MOD_ID);
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MOD_ID);

    static {
        BIOME_SOURCES.register("mountains", () -> MountainBiomes.MAP_CODEC);
        FUNCTIONS.register("plan", () -> PlanFunction.MAP_CODEC);
        SURFACES.register("vanilla", () -> VanillaSurface.MAP_CODEC);
        FEATURES.register("water", WaterFeature::new);
        FEATURES.register("yew", () -> new YewFeature(false));
        FEATURES.register("yew_grove", () -> new YewFeature(true));
        FEATURES.register("maple", MapleFeature::new);
        FEATURES.register("lowlands", LowlandsFeature::new);
        FEATURES.register("willow", WillowFeature::new);
        FEATURES.register("riverlands", RiverlandsFeature::new);
        FEATURES.register("reef", ReefFeature::new);
        FEATURES.register("sea", SeaFeature::new);
        FEATURES.register("dwarves", DwarvenFeature::new);
        FEATURES.register("rock", RockFeature::new);
        FEATURES.register("ores", OreFeature::new);
        FEATURES.register("foundation", FoundationFeature::new);
    }

    public Terrain(IEventBus modBus, ModContainer container) {
        // Before the items, since it adds some of its own.
        ModWild.register(modBus);
        ModSea.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        modBus.addListener(ModItems::addToTabs);
        FUNCTIONS.register(modBus);
        SURFACES.register(modBus);
        BIOME_SOURCES.register(modBus);
        FEATURES.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, TerrainConfig.SPEC);

        Wiki.addMod(MOD_ID);
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> WorldPlan.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> WorldPlan.clear());
        NeoForge.EVENT_BUS.addListener((BlockEvent.BlockToolModificationEvent event) -> {
            Block stripped = event.getItemAbility() == ItemAbilities.AXE_STRIP ? ModBlocks.stripped(event.getState().getBlock()) : null;
            if (stripped != null) {
                event.setFinalState(stripped.withPropertiesOf(event.getState()));
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> TerrainCommand.register(event.getDispatcher()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
