package com.rhyslos.farming.gametest;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.brewing.Brew;
import com.rhyslos.farming.brewing.BrewingBarrelBlockEntity;
import com.rhyslos.farming.brewing.Drunk;
import com.rhyslos.farming.cooking.OvenBlockEntity;
import com.rhyslos.farming.crops.Care;
import com.rhyslos.farming.crops.Crop;
import com.rhyslos.farming.crops.Grade;
import com.rhyslos.farming.crops.GrowthEvents;
import com.rhyslos.farming.crops.WateringCanItem;
import com.rhyslos.farming.crops.WeedsBlock;
import com.rhyslos.farming.forage.Berry;
import com.rhyslos.farming.forage.BerryBushBlock;
import com.rhyslos.farming.forage.Fruit;
import com.rhyslos.farming.forage.FruitLeavesBlock;
import com.rhyslos.farming.forage.Mushroom;
import com.rhyslos.farming.registry.ModAttachments;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModComponents;
import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.farming.registry.ModRecipes;
import com.rhyslos.farming.seasons.Blizzard;
import com.rhyslos.farming.seasons.SnowCover;
import com.rhyslos.farming.seasons.Winter;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Calendar.Month;
import com.rhyslos.rhylib.shared.Discoveries;
import com.rhyslos.rhylib.shared.Warmth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.rhyslos.farming.gametest.TestHelp.BASE;
import static com.rhyslos.farming.gametest.TestHelp.breakBlock;
import static com.rhyslos.farming.gametest.TestHelp.count;
import static com.rhyslos.farming.gametest.TestHelp.hasRecipe;
import static com.rhyslos.farming.gametest.TestHelp.player;

@GameTestHolder(Farming.MOD_ID)
@PrefixGameTestTemplate(false)
public class FarmTests {
    private static final BlockState FARMLAND = Blocks.FARMLAND.defaultBlockState();

    @GameTest(template = "empty")
    public static void onlyStillWaterFreezes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BASE);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            helper.setBlock(BASE.relative(direction), Blocks.STONE);
        }
        helper.setBlock(BASE.below(), Blocks.STONE);
        helper.setBlock(BASE, Blocks.WATER);
        helper.assertTrue(Winter.canFreeze(level, pos), "a puddle should freeze");
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, BASE);
        helper.assertFalse(Winter.canFreeze(level, pos), "not with a cow in it");
        cow.discard();
        helper.setBlock(BASE.east(), Blocks.DIRT);
        helper.setBlock(BASE.east().above(), Blocks.SUGAR_CANE);
        helper.assertFalse(Winter.canFreeze(level, pos), "sugar cane needs its water");
        helper.setBlock(BASE.east().above(), Blocks.AIR);
        helper.setBlock(BASE.east(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        helper.assertFalse(Winter.canFreeze(level, pos), "streams should keep running");
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            helper.setBlock(BASE.relative(direction), Blocks.WATER);
        }
        helper.assertFalse(Winter.canFreeze(level, pos), "ice should grow from the shore");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void snowCoversTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BASE);
        long winter = 24000L * FarmingConfig.DAYS_PER_MONTH.get() * 3;
        long before = level.getDayTime();
        try {
            for (var ground : new Block[]{Blocks.GRASS_BLOCK, Blocks.FARMLAND, Blocks.WATER, Blocks.DIRT_PATH, ModBlocks.WINTER_ICE.get(), Blocks.BARREL}) {
                helper.setBlock(BASE, Blocks.AIR);
                helper.setBlock(BASE.below(), ground);
                settleSnow(level, pos, winter + 23000);
                helper.assertTrue(helper.getBlockState(BASE).is(ModBlocks.WINTER_SNOW) == (ground == Blocks.GRASS_BLOCK), "snow should only lie on whole ground, not like this on " + ground);
            }
            helper.setBlock(BASE, Blocks.AIR);
            helper.setBlock(BASE.below(), Blocks.GRASS_BLOCK);
            settleSnow(level, pos, winter + 23000);
            helper.assertTrue(helper.getBlockState(BASE.below()).getValue(BlockStateProperties.SNOWY), "the grass should turn white");
            settleSnow(level, pos, winter + 24000L * FarmingConfig.DAYS_PER_MONTH.get() + 90000);
            helper.assertTrue(helper.getBlockState(BASE).isAir() && !helper.getBlockState(BASE.below()).getValue(BlockStateProperties.SNOWY), "and green again in spring");
            helper.setBlock(BASE, Blocks.TORCH);
            settleSnow(level, pos, winter + 23000);
            helper.assertBlockPresent(Blocks.TORCH, BASE);
            level.setDayTime(0);
            helper.assertTrue(SnowCover.cover(level) == 0, "a new world should start green");
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    private static void settleSnow(ServerLevel level, BlockPos pos, long time) {
        level.setDayTime(time);
        SnowCover.settle(level, level.getChunkAt(pos), pos.getX(), pos.getZ(), true, SnowCover.cover(level), SnowCover.build(level), 1);
    }

    /** Nothing that lies or grows on the ground may disappear, however much it snows and melts. */
    @GameTest(template = "empty", skyAccess = true)
    public static void snowLeavesTheLandscapeAlone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BASE);
        long before = level.getDayTime();
        long month = 24000L * FarmingConfig.DAYS_PER_MONTH.get();
        List<Block> things = new ArrayList<>(List.of(Blocks.SHORT_GRASS, Blocks.FERN, Blocks.DANDELION, Blocks.POPPY, Blocks.OAK_SAPLING, Blocks.BROWN_MUSHROOM, Blocks.DEAD_BUSH, Blocks.SWEET_BERRY_BUSH, Blocks.STONE_BUTTON,
                ModBlocks.bush(Berry.values()[0]), ModBlocks.mushroom(Mushroom.values()[0])));
        // Only there together with the Survival mod.
        BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith("loose_")).forEach(things::add);
        helper.assertTrue(!ModList.get().isLoaded("rhys_survival") || things.size() > 12, "the loose stones and flint should be tested too");
        try {
            for (Block thing : things) {
                helper.setBlock(BASE, Blocks.AIR);
                helper.setBlock(BASE.below(), thing == Blocks.DEAD_BUSH ? Blocks.PODZOL : Blocks.GRASS_BLOCK);
                BlockState state = thing == Blocks.STONE_BUTTON ? thing.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR) : thing.defaultBlockState();
                helper.setBlock(BASE, state);
                BlockState below = helper.getBlockState(BASE.below());
                // From fall, through winter, until the end of spring. The snow beside it comes and goes at the same time.
                for (long time = month * 3 - 6000; time < month * 5; time += 6000) {
                    settleSnow(level, pos, time);
                    settleSnow(level, pos.east(), time);
                    level.tickPrecipitation(pos);
                    helper.assertTrue(helper.getBlockState(BASE).equals(state) && helper.getBlockState(BASE.below()).equals(below), thing + " should still be there, not " + helper.getBlockState(BASE));
                }
            }
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void snowStaysShallow(GameTestHelper helper) {
        int deepest = 0;
        int[] spots = new int[5];
        for (int x = 0; x < 200; x++) {
            for (int z = 0; z < 200; z++) {
                helper.assertTrue(SnowCover.layers(x, z, 1, 0, 0) == 1 && SnowCover.layers(x, z, 0, 1, 1) == 0, "it should start with one layer");
                int usual = SnowCover.layers(x, z, 1, 1, 0);
                helper.assertTrue(usual >= 1 && usual <= 4, "winter should leave 1 to 4 layers, not " + usual);
                spots[usual]++;
                int layers = SnowCover.layers(x, z, 1, 1, 1);
                helper.assertTrue(layers > usual && layers <= SnowCover.DEEPEST, "a blizzard should add 1 or 2 layers to " + usual + ", not make it " + layers);
                deepest = Math.max(deepest, layers);
            }
        }
        helper.assertTrue(deepest == SnowCover.DEEPEST && Arrays.stream(spots).skip(1).allMatch(count -> count > 2000), "every depth should be common, not " + Arrays.toString(spots));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oneBlizzardEveryWinter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = level.getDayTime();
        long month = 24000L * FarmingConfig.DAYS_PER_MONTH.get();
        try {
            Set<Integer> lengths = new HashSet<>();
            for (int year = 0; year < 5; year++) {
                int storms = 0;
                boolean was = false;
                for (long time = 0; time <= month * 4; time += 500) {
                    level.setDayTime(month * 4 * year + time);
                    boolean is = Blizzard.isHere(level);
                    helper.assertFalse(is && !Calendar.isWinter(level), "only in winter");
                    storms += is && !was ? 1 : 0;
                    was = is;
                }
                level.setDayTime(month * 4 * year);
                int length = Blizzard.length(level);
                helper.assertTrue(length >= Blizzard.SHORTEST && length <= Blizzard.LONGEST && lengths.add(length), "each should have its own length, up to 15 minutes, not " + length);
                helper.assertTrue(storms == 1, storms + " blizzards in year " + year);
            }
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thinIceMeltsAgain(GameTestHelper helper) {
        helper.setBlock(BASE.below(), Blocks.STONE);
        helper.setBlock(BASE, ModBlocks.WINTER_ICE.get());
        helper.getBlockState(BASE).randomTick(helper.getLevel(), helper.absolutePos(BASE), helper.getLevel().random);
        helper.assertBlockPresent(Blocks.WATER, BASE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void winterWeatherOnlyInWinter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Biome plains = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        Biome jungle = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.JUNGLE);
        long before = level.getDayTime();
        try {
            level.setDayTime(24000L * FarmingConfig.DAYS_PER_MONTH.get() * 3 + 15000);
            helper.assertTrue(Winter.snows(level, plains) && Winter.isFrostyNight(level), "it should be winter");
            helper.assertTrue(Winter.weather(level, plains, Biome.Precipitation.RAIN) == Biome.Precipitation.SNOW, "rain should become snow");
            helper.assertTrue(Winter.weather(level, jungle, Biome.Precipitation.RAIN) == Biome.Precipitation.RAIN, "but not in the jungle");
            level.setDayTime(24000L * FarmingConfig.DAYS_PER_MONTH.get() * 3 + 6000);
            helper.assertFalse(Winter.isFrostyNight(level), "days are milder");
            level.setDayTime(15000);
            helper.assertFalse(Winter.snows(level, plains) || Winter.isFrostyNight(level), "there's no snow in spring");
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    /** Counts how many days a crop takes, by asking for growth as often as Minecraft does. */
    @GameTest(template = "empty")
    public static void nothingIsLostOrMadeUp(GameTestHelper helper) {
        // Hoppers take the dish, and not the pan or the ingredients.
        helper.setBlock(BASE, ModBlocks.COOKING_OVEN.get());
        OvenBlockEntity oven = (OvenBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        helper.assertFalse(oven.canTakeItem(oven, OvenBlockEntity.BASE, new ItemStack(ModItems.PAN.get())), "a hopper shouldn't take the pan");
        helper.assertTrue(oven.canTakeItem(oven, OvenBlockEntity.OUTPUT, new ItemStack(Items.BREAD)), "a hopper should take the dish");

        // Breaking the oven drops what's in it.
        oven.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL));
        oven.setItem(OvenBlockEntity.BASE, new ItemStack(ModItems.PAN.get()));
        oven.setItem(0, new ItemStack(Items.POTATO));
        oven.setItem(1, new ItemStack(Items.BEEF));
        helper.assertTrue(oven.cook(null), "it should start");
        helper.setBlock(BASE, Blocks.AIR);
        helper.assertItemEntityPresent(ModItems.dish("beef_and_potatoes"), BASE, 3);

        // A honey bottle gives its glass back once, when it's used.
        helper.setBlock(BASE, ModBlocks.BREWING_BARREL.get());
        BrewingBarrelBlockEntity barrel = (BrewingBarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        barrel.add(new ItemStack(Items.HONEY_BOTTLE));
        helper.assertTrue(barrel.empty().getFirst().is(Items.HONEY_BOTTLE), "the honey should come back");
        helper.assertItemEntityNotPresent(Items.GLASS_BOTTLE, BASE, 3);
        barrel.add(new ItemStack(Items.HONEY_BOTTLE));
        barrel.add(new ItemStack(Items.HONEY_BOTTLE));
        barrel.addWater();
        helper.assertTrue(barrel.isBrewing(), "it should make mead");
        helper.assertItemEntityPresent(Items.GLASS_BOTTLE, BASE, 3);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsTakeAboutFourDays(GameTestHelper helper) {
        for (BlockState crop : new BlockState[]{Blocks.WHEAT.defaultBlockState(), ModBlocks.crop(Crop.TOMATO).defaultBlockState(), ModBlocks.crop(Crop.BASIL).defaultBlockState()}) {
            float stages = ((CropBlock) crop.getBlock()).getMaxAge();
            float good = days(stages / GrowthEvents.chance(crop, Month.SPRING, true, false));
            helper.assertTrue(good > 3.9F && good < 4.1F, crop + " takes " + good + " days");
            helper.assertTrue(days(stages / GrowthEvents.chance(crop, Month.SPRING, false, false)) > 15, "dry soil should be much slower");
            helper.assertTrue(days(stages / GrowthEvents.chance(crop, Month.WINTER, true, false)) > 10, "winter should be much slower");
        }
        float potato = GrowthEvents.chance(Blocks.POTATOES.defaultBlockState(), Month.WINTER, true, false);
        helper.assertTrue(potato > GrowthEvents.chance(Blocks.WHEAT.defaultBlockState(), Month.WINTER, true, false), "potatoes should handle winter better than wheat");
        helper.succeed();
    }

    private static float days(float chances) {
        return chances * 4096 / 3 / 24000;
    }

    /** Asks a real plant to grow as often as Minecraft would in 12 days. */
    @GameTest(template = "empty")
    public static void realCropsGrow(GameTestHelper helper) {
        helper.setBlock(BASE.below(), FARMLAND.setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(BASE.above(3), Blocks.GLOWSTONE);
        helper.setBlock(BASE, ModBlocks.crop(Crop.ONION));
        for (int i = 0; i < 210; i++) {
            helper.getBlockState(BASE).randomTick(helper.getLevel(), helper.absolutePos(BASE), helper.getLevel().random);
        }
        helper.assertTrue(ModBlocks.crop(Crop.ONION).isMaxAge(helper.getBlockState(BASE)), "the onion should be ripe, but it's " + helper.getBlockState(BASE));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goodCareGivesMoreAndBetter(GameTestHelper helper) {
        int good = harvest(helper, true);
        int bad = harvest(helper, false);
        helper.assertTrue(good > bad * 1.6F, "good care gave " + good + " and bad care gave " + bad);
        helper.succeed();
    }

    /** Harvests 40 tomato plants and checks how good they are. */
    private static int harvest(GameTestHelper helper, boolean care) {
        ServerPlayer player = player(helper, Items.AIR);
        int before = count(helper, ModItems.produce(Crop.TOMATO));
        for (int i = 0; i < 40; i++) {
            helper.setBlock(BASE.below(), FARMLAND);
            helper.setBlock(BASE, ModBlocks.crop(Crop.TOMATO).getStateForAge(3));
            for (int j = 0; j < 10; j++) {
                Care.remember(helper.getLevel(), helper.absolutePos(BASE), care);
            }
            breakBlock(helper, player, BASE);
        }
        Grade expected = care ? Grade.FINE : Grade.POOR;
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(8),
                item -> item.getItem().is(ModItems.produce(Crop.TOMATO)) && item.getItem().get(ModComponents.GRADE) == expected).size() > 0, "there should be " + expected + " tomatoes");
        return count(helper, ModItems.produce(Crop.TOMATO)) - before;
    }

    @GameTest(template = "empty")
    public static void soilHasToBeWatered(GameTestHelper helper) {
        // Water right next to it doesn't help any more.
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WHEAT);
            }
        }
        BlockPos middle = BASE.below();
        helper.setBlock(middle.east(3), Blocks.WATER);
        for (int i = 0; i < 50; i++) {
            helper.getBlockState(middle).randomTick(helper.getLevel(), helper.absolutePos(middle), helper.getLevel().random);
        }
        helper.assertBlockProperty(middle, FarmBlock.MOISTURE, 0);

        ServerPlayer player = player(helper, ModItems.COPPER_WATERING_CAN.get());
        player.getMainHandItem().set(ModComponents.WATER, 3);
        use(helper, player, BASE);
        helper.assertBlockProperty(middle, FarmBlock.MOISTURE, 7);
        helper.assertBlockProperty(middle.offset(1, 0, 1), FarmBlock.MOISTURE, 7);
        helper.assertBlockProperty(middle.offset(2, 0, 0), FarmBlock.MOISTURE, 0);
        helper.assertTrue(WateringCanItem.water(player.getMainHandItem()) == 2, "it should use one of three");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        use(helper, player, new BlockPos(1, 1, 1));
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should be empty");
        helper.assertBlockProperty(new BlockPos(1, 0, 1), FarmBlock.MOISTURE, 7);

        int ticks = 0;
        while (helper.getBlockState(middle).getValue(FarmBlock.MOISTURE) > 0 && ticks < 1000) {
            helper.getBlockState(middle).randomTick(helper.getLevel(), helper.absolutePos(middle), helper.getLevel().random);
            ticks++;
        }
        float days = ticks * 4096F / 3 / 24000;
        helper.assertTrue(days > 0.5F && days < 4, "watered soil dried in " + days + " days");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    @GameTest(template = "empty")
    public static void weedsLoveDrySoil(GameTestHelper helper) {
        int dry = weeds(helper, 0);
        int wet = weeds(helper, 7);
        helper.assertTrue(dry > 300 && wet > 5 && dry > wet * 8, dry + " weeds on dry soil and " + wet + " on wet soil");
        helper.setBlock(BASE.below(), FARMLAND);
        helper.setBlock(BASE, ModBlocks.WEEDS.get());
        helper.assertTrue(GrowthEvents.hasWeedsBeside(helper.getLevel(), helper.absolutePos(BASE.east())), "the crop beside it should notice");
        breakBlock(helper, player(helper, Items.AIR), BASE);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BASE)).inflate(3)).size() == 1, "pulling weeds should give something");
        helper.succeed();
    }

    private static int weeds(GameTestHelper helper, int moisture) {
        int found = 0;
        for (int i = 0; i < 40000; i++) {
            helper.setBlock(BASE.below(), FARMLAND);
            WeedsBlock.maybeSprout(helper.getLevel(), helper.absolutePos(BASE.below()), moisture, helper.getLevel().random);
            if (!helper.getBlockState(BASE).isAir()) {
                found++;
                helper.setBlock(BASE, Blocks.AIR);
            }
        }
        return found;
    }

    @GameTest(template = "empty")
    public static void monthsFollowEachOther(GameTestHelper helper) {
        helper.assertTrue(Calendar.month(0) == Month.SPRING && Calendar.month(24000L * 9) == Month.SPRING && Calendar.month(24000L * 10) == Month.SUMMER, "spring should last ten days");
        helper.assertTrue(Calendar.month(24000L * 25) == Month.FALL && Calendar.month(24000L * 39) == Month.WINTER && Calendar.month(24000L * 40) == Month.SPRING, "and then the others");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fastFuelCooksFaster(GameTestHelper helper) {
        // Only there together with the Blacksmithing mod.
        Item blazing = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("rhys_blacksmithing", "blazing_rhycorium"));
        helper.assertTrue(!ModList.get().isLoaded("rhys_blacksmithing") || blazing != Items.AIR, "the fast fuel is missing");
        for (Item fuel : blazing == Items.AIR ? new Item[]{Items.COAL} : new Item[]{Items.COAL, blazing}) {
            helper.setBlock(BASE, Blocks.AIR);
            helper.setBlock(BASE, ModBlocks.COOKING_OVEN.get());
            OvenBlockEntity oven = (OvenBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
            oven.setItem(OvenBlockEntity.FUEL, new ItemStack(fuel, 1));
            oven.setItem(0, new ItemStack(Items.POTATO));
            oven.setItem(1, new ItemStack(Items.BEEF));
            helper.assertTrue(oven.cook(player(helper, Items.AIR)), "it should start");
            for (int i = 0; i < 70; i++) {
                oven.work(helper.getLevel(), 1);
            }
            helper.assertTrue(oven.getItem(OvenBlockEntity.OUTPUT).isEmpty() == (fuel == Items.COAL), "after 70 ticks with " + fuel + " there's " + oven.getItem(OvenBlockEntity.OUTPUT));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ovenDiscoversDishes(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.COOKING_OVEN.get());
        OvenBlockEntity oven = (OvenBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        oven.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL, 3));
        oven.setItem(OvenBlockEntity.BASE, new ItemStack(ModItems.PAN.get()));
        oven.setItem(1, new ItemStack(Items.POTATO, 2));
        oven.setItem(3, new ItemStack(Items.BEEF, 2));
        helper.assertFalse(Discoveries.knows(player, Farming.id("dish/beef_and_potatoes")), "nobody knows it yet");
        helper.assertTrue(oven.cook(player), "it should start");
        helper.assertTrue(Discoveries.knows(player, Farming.id("dish/beef_and_potatoes")), "now the player should know it");
        cook(helper, oven, 2);
        assertOutput(helper, oven, ModItems.dish("beef_and_potatoes"), 2);

        // The same things without a pan don't make anything.
        oven.clearContent();
        oven.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL, 3));
        oven.setItem(0, new ItemStack(Items.POTATO));
        oven.setItem(1, new ItemStack(Items.BEEF));
        oven.cook(player);
        cook(helper, oven, 1);
        assertOutput(helper, oven, ModItems.dish("plain_mash"), 1);

        // The more exact dish wins, and buckets come back.
        oven.clearContent();
        oven.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL, 3));
        oven.setItem(OvenBlockEntity.BASE, new ItemStack(Items.CAULDRON));
        for (int i = 0; i < 3; i++) {
            oven.setItem(i, new ItemStack(ModItems.produce(Crop.TOMATO)));
        }
        oven.cook(player);
        cook(helper, oven, 1);
        assertOutput(helper, oven, ModItems.dish("tomato_soup"), 1);
        oven.setItem(OvenBlockEntity.OUTPUT, ItemStack.EMPTY);
        oven.setItem(0, new ItemStack(Items.MILK_BUCKET));
        oven.cook(player);
        cook(helper, oven, 1);
        assertOutput(helper, oven, ModItems.CHEESE.get(), 2);
        helper.assertTrue(oven.getItem(0).is(Items.BUCKET), "the bucket should come back");
        helper.succeed();
    }

    private static void cook(GameTestHelper helper, OvenBlockEntity oven, int dishes) {
        for (int i = 0; i < dishes * OvenBlockEntity.COOK_TICKS + 5; i++) {
            oven.work(helper.getLevel(), 1);
        }
    }

    private static void assertOutput(GameTestHelper helper, OvenBlockEntity oven, Item item, int count) {
        ItemStack out = oven.getItem(OvenBlockEntity.OUTPUT);
        helper.assertTrue(out.is(item) && out.getCount() == count, "expected " + count + " " + item + ", got " + out);
    }

    @GameTest(template = "empty")
    public static void barrelBrewsBeer(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.produce(Crop.BARLEY));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.produce(Crop.BARLEY), 5));
        helper.setBlock(BASE, ModBlocks.BREWING_BARREL.get());
        BrewingBarrelBlockEntity barrel = (BrewingBarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
        for (int i = 0; i < 5; i++) {
            helper.useBlock(BASE, player);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "beer takes 3 barley");
        helper.assertFalse(barrel.canAdd(new ItemStack(Items.APPLE)), "apples don't belong in beer");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.produce(Crop.HOPS)));
        helper.useBlock(BASE, player);
        helper.assertFalse(barrel.isBrewing(), "it needs water first");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(BASE, player);
        helper.assertTrue(barrel.isBrewing() && !barrel.isReady() && player.getMainHandItem().is(Items.BUCKET), "now it should brew");
        helper.assertTrue(barrel.tap().isEmpty(), "but it isn't ready yet");

        // Pretend it was started two days ago.
        var tag = barrel.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putLong("Started", helper.getLevel().getDayTime() - 48001);
        barrel.loadWithComponents(tag, helper.getLevel().registryAccess());
        for (int i = 0; i < BrewingBarrelBlockEntity.DRINKS; i++) {
            helper.assertTrue(barrel.tap().is(ModItems.drink(Brew.BEER)), "there should be four beers");
        }
        helper.assertTrue(barrel.tap().isEmpty() && count(helper, ModItems.YEAST.get()) == 3, "and then only yeast");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drinksHelpUntilTheyDont(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ItemStack beer = new ItemStack(ModItems.drink(Brew.BEER), 3);
        for (int i = 0; i < 3; i++) {
            beer.getItem().finishUsingItem(beer, helper.getLevel(), player);
        }
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE) && Warmth.of(player) > 0, "beer should make you tough and warm");
        helper.assertTrue(player.getData(ModAttachments.DRUNK) > Drunk.FINE, "three beers should be too many");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) >= 2, "the bottles should come back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void berriesAndFruitArePicked(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(BASE, ModBlocks.bush(Berry.BLUEBERRY).defaultBlockState().setValue(BerryBushBlock.AGE, 2));
        helper.useBlock(BASE, player);
        helper.assertBlockProperty(BASE, BerryBushBlock.AGE, 1);
        helper.assertTrue(count(helper, ModItems.berry(Berry.BLUEBERRY)) >= 2, "there should be blueberries");
        helper.setBlock(BASE, ModBlocks.leaves(Fruit.PEAR).defaultBlockState().setValue(FruitLeavesBlock.FRUIT, 1));
        helper.useBlock(BASE, player);
        helper.assertBlockProperty(BASE, FruitLeavesBlock.FRUIT, 2);
        helper.assertTrue(count(helper, ModItems.fruit(Fruit.PEAR)) >= 1, "there should be a pear");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everythingIsThere(GameTestHelper helper) {
        for (String id : new String[]{"copper_watering_can", "pan", "cooking_oven", "pantry", "brewing_barrel", "flour", "garden_salad", "cheese_sandwich"}) {
            helper.assertTrue(hasRecipe(helper, Farming.id(id)), "missing recipe " + id);
        }
        int dishes = helper.getLevel().getRecipeManager().getAllRecipesFor(ModRecipes.DISH.get()).size();
        helper.assertTrue(dishes == 18, "expected 18 dishes for the oven, got " + dishes);
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (Fruit fruit : Fruit.values()) {
            helper.assertTrue(features.containsKey(Farming.id(fruit.id() + "_tree")), "missing " + fruit + " tree");
        }
        var presets = helper.getLevel().registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
        List<Holder<Biome>> biomes = List.copyOf(MultiNoiseBiomeSource.createFromPreset(presets.getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD)).possibleBiomes());
        helper.assertFalse(FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true).isEmpty(), "worlds should be possible");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saplingsBecomeFruitTrees(GameTestHelper helper) {
        helper.setBlock(BASE.below(), Blocks.DIRT);
        helper.setBlock(BASE, ModBlocks.sapling(Fruit.PLUM));
        BlockPos pos = helper.absolutePos(BASE);
        for (int i = 0; i < 200 && helper.getBlockState(BASE).is(ModBlocks.sapling(Fruit.PLUM)); i++) {
            ModBlocks.sapling(Fruit.PLUM).advanceTree(helper.getLevel(), pos, helper.getBlockState(BASE), helper.getLevel().random);
        }
        helper.assertBlockPresent(Blocks.OAK_LOG, BASE);
        helper.assertTrue(BlockPos.betweenClosedStream(0, 0, 0, 6, 9, 6).anyMatch(near -> helper.getBlockState(near).is(ModBlocks.leaves(Fruit.PLUM))), "it should have plum leaves");
        helper.succeed();
    }
}
