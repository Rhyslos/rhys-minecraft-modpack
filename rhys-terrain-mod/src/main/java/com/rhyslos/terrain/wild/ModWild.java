package com.rhyslos.terrain.wild;

import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.registry.ModItems;
import com.rhyslos.terrain.sea.ModSea;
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

import java.util.EnumMap;
import java.util.Map;

/** The animals on land, and the meat from the deer. */
public final class ModWild {
    public static final Map<WildSpecies, DeferredHolder<EntityType<?>, EntityType<WildAnimal>>> ANIMALS = new EnumMap<>(WildSpecies.class);
    public static final Map<WildSpecies, DeferredItem<DeferredSpawnEggItem>> EGGS = new EnumMap<>(WildSpecies.class);
    public static final DeferredItem<Item> VENISON = ModItems.ITEMS.registerSimpleItem("venison", food(3, 0.3F));
    public static final DeferredItem<Item> COOKED_VENISON = ModItems.ITEMS.registerSimpleItem("cooked_venison", food(8, 0.8F));

    static {
        for (WildSpecies species : WildSpecies.values()) {
            ANIMALS.put(species, ModSea.ENTITIES.register(species.id(), () -> EntityType.Builder.<WildAnimal>of((type, level) -> new WildAnimal(type, level, species), MobCategory.CREATURE)
                    .sized(species.wide, species.tall).eyeHeight(species.tall * 0.85F).clientTrackingRange(8).build(Terrain.MOD_ID + ":" + species.id())));
            int[] colours = colours(species);
            EGGS.put(species, ModItems.ITEMS.register(species.id() + "_spawn_egg", () -> new DeferredSpawnEggItem(ANIMALS.get(species), colours[0], colours[1], new Item.Properties())));
        }
    }

    private ModWild() {
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    public static EntityType<WildAnimal> type(WildSpecies species) {
        return ANIMALS.get(species).get();
    }

    static boolean isBird(EntityType<?> type) {
        return ANIMALS.entrySet().stream().anyMatch(entry -> entry.getKey().isBird() && entry.getValue().get() == type);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityAttributeCreationEvent event) -> ANIMALS.forEach((species, type) -> event.put(type.get(), WildAnimal.attributes(species).build())));
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> ANIMALS.forEach((species, type) -> event.register(type.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildAnimal::canSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE)));
    }

    private static int[] colours(WildSpecies species) {
        return switch (species) {
            case STAG -> new int[]{0x5C3A22, 0xB9A07A};
            case DOE -> new int[]{0x9A6234, 0xE8D8BC};
            case BEAVER -> new int[]{0x5A3018, 0x2A2A2C};
            case OTTER -> new int[]{0x3E2A22, 0xD9C7AC};
            case SQUIRREL -> new int[]{0xB04A20, 0xEDE6DC};
            case HEDGEHOG -> new int[]{0x4A3828, 0xD8BC8C};
            case BADGER -> new int[]{0x6E6E6E, 0xF2F0EA};
            case RACCOON -> new int[]{0x7A7A7A, 0x1E1E20};
            case WILD_BOAR -> new int[]{0x3A2C22, 0xA86A60};
            case OWL -> new int[]{0x6A4A2C, 0xE8A020};
            case SEAGULL -> new int[]{0xF2F2F2, 0xF0B020};
            case CROW -> new int[]{0x1C1E2A, 0x3A4468};
            case RAVEN -> new int[]{0x121218, 0x3A2A58};
            case CRANE -> new int[]{0x9AA0A6, 0xB83028};
        };
    }
}
