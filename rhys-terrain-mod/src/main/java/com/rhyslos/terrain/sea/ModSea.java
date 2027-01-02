package com.rhyslos.terrain.sea;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** The animals in the sea, and what there is to eat from it. */
public final class ModSea {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Terrain.MOD_ID);
    public static final Map<Species, DeferredHolder<EntityType<?>, EntityType<SeaAnimal>>> ANIMALS = new EnumMap<>(Species.class);
    /** Raw and cooked, in the order they're shown. */
    public static final Map<String, DeferredItem<Item>> FOOD = new LinkedHashMap<>();
    public static final Map<Species, DeferredItem<DeferredSpawnEggItem>> EGGS = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.values()) {
            // They share the room Minecraft has for its own animals in the water, so there are never more to keep track of than before.
            MobCategory category = species.health > 12 ? MobCategory.WATER_CREATURE : MobCategory.WATER_AMBIENT;
            ANIMALS.put(species, ENTITIES.register(species.id(), () -> EntityType.Builder.<SeaAnimal>of((type, level) -> new SeaAnimal(type, level, species), category)
                    .sized(species.wide, species.tall).eyeHeight(species.tall * 0.6F).clientTrackingRange(species.health > 12 ? 7 : 4).updateInterval(3).build(Terrain.MOD_ID + ":" + species.id())));
            int[] colours = colours(species);
            EGGS.put(species, ModItems.ITEMS.register(species.id() + "_spawn_egg", () -> new DeferredSpawnEggItem(ANIMALS.get(species), colours[0], colours[1], new Item.Properties())));
        }
        food("crab", 2, 7, 0.7F);
        food("lobster", 2, 9, 0.8F);
        food("mackerel", 2, 6, 0.7F);
        food("sea_bass", 2, 6, 0.8F);
        food("tuna", 3, 9, 0.9F);
    }

    private ModSea() {
    }

    private static void food(String name, int raw, int cooked, float saturation) {
        FOOD.put(name, ModItems.ITEMS.registerSimpleItem(name, new Item.Properties().food(new FoodProperties.Builder().nutrition(raw).saturationModifier(0.1F).build())));
        FOOD.put("cooked_" + name, ModItems.ITEMS.registerSimpleItem("cooked_" + name, new Item.Properties().food(new FoodProperties.Builder().nutrition(cooked).saturationModifier(saturation).build())));
    }

    public static EntityType<SeaAnimal> type(Species species) {
        return ANIMALS.get(species).get();
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> ANIMALS.forEach((species, type) -> event.put(type.get(), SeaAnimal.attributes(species).build())));
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> ANIMALS.forEach((species, type) -> event.register(type.get(),
                species == Species.CRAB ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE)));
    }

    private static int[] colours(Species species) {
        return switch (species) {
            case CRAB -> new int[]{0xD9492C, 0xF6C9A6};
            case LOBSTER -> new int[]{0x34539C, 0xD97A3E};
            case MACKEREL -> new int[]{0x2F8F9E, 0xC4DBE0};
            case SEA_BASS -> new int[]{0x7D8F92, 0xECEEE6};
            case TUNA -> new int[]{0x22386E, 0xFBCF2E};
            case LANTERNFISH -> new int[]{0x2F3C7E, 0x8DFBE3};
            case CLOWNFISH -> new int[]{0xF0792A, 0xFBF7EE};
            case BLUE_TANG -> new int[]{0x2B5FE6, 0xFBD12F};
            case BUTTERFLYFISH -> new int[]{0xFCCB2B, 0xFBF7EA};
            case EMPEROR_ANGELFISH -> new int[]{0x1B2464, 0xFBD136};
            case MOORISH_IDOL -> new int[]{0xFBF9EF, 0x17151D};
            case MANDARIN_FISH -> new int[]{0x2459D8, 0xF58A2C};
            case ROYAL_GRAMMA -> new int[]{0x8B35CF, 0xFBD136};
            case SEAHORSE -> new int[]{0xF6B636, 0xD98B1C};
            case MOON_JELLYFISH -> new int[]{0x9CC4F6, 0xC3A6F7};
            case LIONS_MANE_JELLYFISH -> new int[]{0xD9602C, 0xF6A04C};
            case PINK_JELLYFISH -> new int[]{0xE873B6, 0xF9B4DC};
            case LEMON_SHARK -> new int[]{0xC9B06A, 0xF1EAD2};
            case STINGRAY -> new int[]{0xB89A68, 0x7F8FB8};
            case MANTA_RAY -> new int[]{0x232A3D, 0xEEF1F2};
            case REEF_RAY -> new int[]{0x14203A, 0x6FFBE0};
        };
    }
}
