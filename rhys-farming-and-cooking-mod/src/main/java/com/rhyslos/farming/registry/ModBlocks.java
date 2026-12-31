package com.rhyslos.farming.registry;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.brewing.BrewingBarrelBlock;
import com.rhyslos.farming.brewing.BrewingBarrelBlockEntity;
import com.rhyslos.farming.cooking.OvenBlock;
import com.rhyslos.farming.cooking.OvenBlockEntity;
import com.rhyslos.farming.cooking.PantryBlock;
import com.rhyslos.farming.crops.Crop;
import com.rhyslos.farming.crops.NewCropBlock;
import com.rhyslos.farming.crops.WeedsBlock;
import com.rhyslos.farming.forage.Berry;
import com.rhyslos.farming.forage.BerryBushBlock;
import com.rhyslos.farming.forage.Fruit;
import com.rhyslos.farming.forage.FruitLeavesBlock;
import com.rhyslos.farming.forage.FruitSaplingBlock;
import com.rhyslos.farming.forage.Mushroom;
import com.rhyslos.farming.forage.WildMushroomBlock;
import com.rhyslos.farming.seasons.WinterIceBlock;
import com.rhyslos.farming.seasons.WinterSnowBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Farming.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Farming.MOD_ID);

    private static final Map<Crop, DeferredBlock<NewCropBlock>> CROPS = new EnumMap<>(Crop.class);
    private static final Map<Berry, DeferredBlock<BerryBushBlock>> BUSHES = new EnumMap<>(Berry.class);
    private static final Map<Mushroom, DeferredBlock<WildMushroomBlock>> MUSHROOMS = new EnumMap<>(Mushroom.class);
    private static final Map<Fruit, DeferredBlock<FruitLeavesBlock>> LEAVES = new EnumMap<>(Fruit.class);
    private static final Map<Fruit, DeferredBlock<FruitSaplingBlock>> SAPLINGS = new EnumMap<>(Fruit.class);

    static {
        for (Crop crop : Crop.values()) {
            CROPS.put(crop, BLOCKS.registerBlock(crop.id(), properties -> crop.isHerb() ? new NewCropBlock.Herb(properties, crop) : new NewCropBlock(properties, crop), BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        }
        for (Berry berry : Berry.values()) {
            BUSHES.put(berry, BLOCKS.registerBlock(berry.id() + "_bush", properties -> new BerryBushBlock(properties, berry), plant().randomTicks().sound(SoundType.SWEET_BERRY_BUSH)));
        }
        for (Mushroom mushroom : Mushroom.values()) {
            MUSHROOMS.put(mushroom, BLOCKS.registerBlock(mushroom.id(), WildMushroomBlock::new, plant()));
        }
        for (Fruit fruit : Fruit.values()) {
            LEAVES.put(fruit, BLOCKS.registerBlock(fruit.id() + "_leaves", properties -> new FruitLeavesBlock(properties, fruit), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
            SAPLINGS.put(fruit, BLOCKS.registerBlock(fruit.id() + "_sapling", properties -> new FruitSaplingBlock(properties, fruit), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
        }
    }

    public static final DeferredBlock<WeedsBlock> WEEDS = BLOCKS.registerBlock("weeds", WeedsBlock::new, plant().randomTicks());
    /** Breaks easily, so nobody gets stuck under it. */
    public static final DeferredBlock<WinterIceBlock> WINTER_ICE = BLOCKS.registerBlock("winter_ice", WinterIceBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.ICE).strength(0.2F).noLootTable());
    public static final DeferredBlock<WinterSnowBlock> WINTER_SNOW = BLOCKS.registerBlock("winter_snow", WinterSnowBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW));
    public static final DeferredBlock<OvenBlock> COOKING_OVEN = BLOCKS.registerBlock("cooking_oven", OvenBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(SoundType.STONE).strength(3, 6).requiresCorrectToolForDrops().lightLevel(state -> state.getValue(OvenBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<PantryBlock> PANTRY = BLOCKS.registerBlock("pantry", PantryBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.5F).ignitedByLava());
    public static final DeferredBlock<BrewingBarrelBlock> BREWING_BARREL = BLOCKS.registerBlock("brewing_barrel", BrewingBarrelBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.5F).ignitedByLava());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OvenBlockEntity>> OVEN_ENTITY = BLOCK_ENTITIES.register("cooking_oven", () -> BlockEntityType.Builder.of(OvenBlockEntity::new, COOKING_OVEN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PantryBlock.Pantry>> PANTRY_ENTITY = BLOCK_ENTITIES.register("pantry", () -> BlockEntityType.Builder.of(PantryBlock.Pantry::new, PANTRY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrewingBarrelBlockEntity>> BREWING_BARREL_ENTITY = BLOCK_ENTITIES.register("brewing_barrel",
            () -> BlockEntityType.Builder.of(BrewingBarrelBlockEntity::new, BREWING_BARREL.get()).build(null));

    private ModBlocks() {
    }

    public static NewCropBlock crop(Crop crop) {
        return CROPS.get(crop).get();
    }

    public static BerryBushBlock bush(Berry berry) {
        return BUSHES.get(berry).get();
    }

    public static WildMushroomBlock mushroom(Mushroom mushroom) {
        return MUSHROOMS.get(mushroom).get();
    }

    public static FruitLeavesBlock leaves(Fruit fruit) {
        return LEAVES.get(fruit).get();
    }

    public static FruitSaplingBlock sapling(Fruit fruit) {
        return SAPLINGS.get(fruit).get();
    }

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }
}
