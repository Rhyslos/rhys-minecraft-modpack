package com.rhyslos.blacksmithing.gametest;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smelting.BellowsBlock;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.blacksmithing.smithing.SmithingMenu;
import com.rhyslos.blacksmithing.smithing.SmithingMenu.Station;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

import static com.rhyslos.blacksmithing.gametest.TestHelp.BASE;
import static com.rhyslos.blacksmithing.gametest.TestHelp.breakBlock;
import static com.rhyslos.blacksmithing.gametest.TestHelp.count;
import static com.rhyslos.blacksmithing.gametest.TestHelp.hasRecipe;
import static com.rhyslos.blacksmithing.gametest.TestHelp.player;

@GameTestHolder(Blacksmithing.MOD_ID)
@PrefixGameTestTemplate(false)
public class SmithTests {
    @GameTest(template = "empty")
    public static void everyMetalMakesEveryPart(GameTestHelper helper) {
        for (Metal metal : Metal.values()) {
            helper.assertTrue(metal.ingot() != Items.AIR, "no ingot for " + metal);
            for (Shape part : Shape.PARTS) {
                helper.assertFalse(part.made(metal).isEmpty(), "no " + metal + " " + part);
            }
            String namespace = metal.ingot() == BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(metal.id() + "_ingot")) && metal != Metal.COPPER ? "minecraft" : Blacksmithing.MOD_ID;
            for (String gear : new String[]{"pickaxe", "axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots"}) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, metal.id() + "_" + gear);
                helper.assertTrue(BuiltInRegistries.ITEM.get(id) != Items.AIR && hasRecipe(helper, id), "missing " + id);
                helper.assertTrue(Metal.ofGear(BuiltInRegistries.ITEM.get(id).getDefaultInstance()) == metal, id + " should be " + metal);
            }
        }
        boolean survival = RhyMods.isInstalled(RhyMods.SURVIVAL);
        helper.assertTrue(Shape.SAW_BLADE.made(Metal.COPPER).isEmpty() != survival, "saw blades come with the survival mod");
        for (String id : new String[]{"crude_furnace", "flat_stone_anvil", "brick_forge", "bellows", "crucible", "leather_straps", "ingot_mould", "plate_mould", "tool_mould", "cooling_inlay", survival ? "foundry" : "foundry_without_survival"}) {
            helper.assertTrue(hasRecipe(helper, Blacksmithing.id(id)), "missing recipe " + id);
        }
        for (String id : new String[]{"diamond_pickaxe", "netherite_pickaxe_smithing", "iron_ingot_from_nuggets", "netherite_ingot"}) {
            helper.assertFalse(hasRecipe(helper, ResourceLocation.withDefaultNamespace(id)), id + " should be gone");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void normalFurnacesCantSmeltOre(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (Item item : new Item[]{Items.RAW_IRON, Items.IRON_ORE, Items.RAW_COPPER, Items.RAW_GOLD}) {
            helper.assertTrue(recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(item)), helper.getLevel()).isEmpty(), "a furnace still smelts " + item);
        }
        helper.setBlock(BASE, Blocks.IRON_ORE);
        breakBlock(helper, player(helper, Items.IRON_PICKAXE), BASE);
        int nuggets = count(helper, ModItems.RAW_IRON_NUGGET.get());
        helper.assertTrue(nuggets >= 2 && nuggets <= 4, "iron ore should drop 2 to 4 raw nuggets, got " + nuggets);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crudeFurnaceMakesBronze(GameTestHelper helper) {
        SmelterBlockEntity furnace = smelter(helper, ModBlocks.CRUDE_FURNACE.get());
        put(furnace, 0, ModItems.RAW_COPPER_NUGGET, 6);
        furnace.work(helper.getLevel(), 1);
        helper.assertTrue(furnace.status() == SmelterBlockEntity.Status.NO_FUEL, "it should ask for coal, not " + furnace.status());
        put(furnace, SmelterBlockEntity.FUEL, Items.CHARCOAL, 8);
        run(helper, furnace);
        run(helper, furnace);
        assertOutput(helper, furnace, Items.COPPER_INGOT, 2);

        furnace.clearContent();
        put(furnace, SmelterBlockEntity.FUEL, Items.CHARCOAL, 8);
        put(furnace, 0, Items.COPPER_INGOT, 3);
        put(furnace, 3, ModItems.TIN_INGOT, 1);
        run(helper, furnace);
        assertOutput(helper, furnace, ModItems.BRONZE_INGOT, 4);

        // Only tiny bits of iron.
        furnace.clearContent();
        put(furnace, SmelterBlockEntity.FUEL, Items.CHARCOAL, 8);
        put(furnace, 0, ModItems.RAW_IRON_NUGGET, 3);
        run(helper, furnace);
        assertOutput(helper, furnace, Items.IRON_NUGGET, 3);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forgeNeedsBellows(GameTestHelper helper) {
        SmelterBlockEntity forge = smelter(helper, ModBlocks.BRICK_FORGE.get());
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        put(forge, 0, ModItems.RAW_IRON_NUGGET, 3);
        forge.work(helper.getLevel(), 1);
        helper.assertTrue(forge.status() == SmelterBlockEntity.Status.NEEDS_BELLOWS, "it should ask for bellows, not " + forge.status());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        run(helper, forge);
        assertOutput(helper, forge, Items.IRON_INGOT, 1);

        forge.clearContent();
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        put(forge, 0, Items.IRON_INGOT, 1);
        put(forge, 1, Items.CHARCOAL, 2);
        run(helper, forge);
        assertOutput(helper, forge, ModItems.STEEL_INGOT, 1);

        forge.clearContent();
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        put(forge, 0, ModItems.STEEL_INGOT, 5);
        run(helper, forge);
        assertOutput(helper, forge, ModItems.STEEL_INGOT, 5);
        helper.assertTrue(Hot.isHot(forge.getItem(SmelterBlockEntity.OUTPUT)), "ingots by themselves should come out hot");
        put(forge, 0, ModItems.RAW_MITHRIL_NUGGET, 4);
        forge.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        forge.work(helper.getLevel(), 1);
        helper.assertTrue(forge.status() == SmelterBlockEntity.Status.TOO_COLD, "mithril should be too much for a forge");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foundryCasts(GameTestHelper helper) {
        SmelterBlockEntity foundry = smelter(helper, ModBlocks.FOUNDRY.get());
        put(foundry, SmelterBlockEntity.FUEL, Items.COAL, 8);
        put(foundry, 0, ModItems.RAW_MITHRIL_NUGGET, 16);
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_MOULD, "it should ask for a mould, not " + foundry.status());
        put(foundry, SmelterBlockEntity.MOULD, ModItems.INGOT_MOULD, 1);
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_CRUCIBLE, "it should ask for a crucible, not " + foundry.status());
        helper.setBlock(BASE.above(), ModBlocks.CRUCIBLE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_WATER_BELLOWS, "pumping by hand isn't enough, but it says " + foundry.status());
        power(helper, BASE.east());
        run(helper, foundry);
        assertOutput(helper, foundry, ModItems.MITHRIL_INGOT, 4);

        foundry.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        put(foundry, 0, ModItems.STEEL_INGOT, 9);
        put(foundry, SmelterBlockEntity.MOULD, ModItems.PLATE_MOULD, 1);
        run(helper, foundry);
        assertOutput(helper, foundry, item("steel_armour_plate"), 4);
        helper.assertTrue(foundry.getItem(0).getCount() == 1, "four plates should take 8 ingots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goodHitsMakeGoodGear(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SMITHING_HAMMER.get());
        ItemStack fine = hammer(helper, player, Station.FLAT_STONE, Metal.BRONZE, 3, 1);
        helper.assertTrue(fine.is(item("bronze_pickaxe_head")) && Quality.of(fine) == Quality.MASTERWORK && Hot.isHot(fine), "perfect hits should give a hot masterwork head, got " + fine);
        ItemStack bad = hammer(helper, player, Station.FLAT_STONE, Metal.BRONZE, 3, 0.1F);
        helper.assertTrue(Quality.of(bad) == Quality.CRUDE, "bad hits should give a crude one, not " + Quality.of(bad));

        helper.assertTrue(assemble(helper, fine).isEmpty(), "hot metal can't be put together");
        Hot.quench(fine);
        Hot.quench(bad);
        ItemStack best = assemble(helper, fine);
        ItemStack worst = assemble(helper, bad);
        helper.assertTrue(best.is(item("bronze_pickaxe")) && best.getMaxDamage() == 322 && worst.getMaxDamage() == 184, "expected 322 and 184 uses, got " + best.getMaxDamage() + " and " + worst.getMaxDamage());
        helper.assertTrue(best.getDestroySpeed(Blocks.STONE.defaultBlockState()) > worst.getDestroySpeed(Blocks.STONE.defaultBlockState()), "the better one should be faster");
        helper.assertTrue(best.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) && !best.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "bronze mines like iron");
        helper.assertTrue(item("steel_pickaxe").asItem().getDefaultInstance().isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "steel should mine obsidian");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ironNeedsARealAnvil(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SMITHING_HAMMER.get());
        helper.assertTrue(hammer(helper, player, Station.FLAT_STONE, Metal.IRON, 3, 1).isEmpty(), "a flat stone can't handle iron");
        helper.assertTrue(hammer(helper, player, Station.IRON_ANVIL, Metal.IRON, 3, 0.75F).is(item("iron_pickaxe_head")), "an iron anvil can");
        SmithingMenu cold = menu(helper, player, Station.IRON_ANVIL);
        cold.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 3));
        helper.assertTrue("not_hot".equals(cold.problem()), "cold iron can't be hammered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void repairsLastForever(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SMITHING_HAMMER.get());
        SmithingMenu menu = menu(helper, player, Station.IRON_ANVIL);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        for (int i = 0; i < 5; i++) {
            sword.setDamageValue(200);
            menu.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 5));
            menu.getSlot(1).set(sword);
            helper.assertTrue(menu.repairCost() == 3, "it should cost 3 ingots, not " + menu.repairCost());
            menu.repair();
            helper.assertTrue(sword.getDamageValue() == 0 && sword.getMaxDamage() == 250, "it should be as good as new");
            helper.assertTrue(menu.getSlot(0).getItem().getCount() == 2, "2 ingots should be left");
        }
        menu.getSlot(0).set(new ItemStack(ModItems.STEEL_INGOT.get(), 5));
        sword.setDamageValue(200);
        helper.assertTrue(menu.repairCost() == 0, "steel can't repair iron");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterHammerWorksAlone(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.WATER_HAMMER.get());
        SmithingMenu menu = menu(helper, player, Station.WATER_HAMMER);
        menu.getSlot(0).set(Hot.heat(new ItemStack(ModItems.STEEL_INGOT.get(), 7), helper.getLevel()));
        menu.start(Shape.BLADE);
        helper.assertTrue(player.getInventory().countItem(item("steel_blade").asItem()) == 0, "it needs a water wheel");
        power(helper, BASE);
        menu.start(Shape.BLADE);
        helper.assertTrue(player.getInventory().countItem(item("steel_blade").asItem()) == 3, "7 ingots should give 3 blades");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void normalWorldsCanBeMade(GameTestHelper helper) {
        var presets = helper.getLevel().registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
        List<Holder<Biome>> biomes = List.copyOf(MultiNoiseBiomeSource.createFromPreset(presets.getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD)).possibleBiomes());
        helper.assertFalse(FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true).isEmpty(), "there should be something to place");
        helper.succeed();
    }

    // Helpers

    private static ItemLike item(String id) {
        return BuiltInRegistries.ITEM.get(Blacksmithing.id(id));
    }

    private static SmelterBlockEntity smelter(GameTestHelper helper, Block block) {
        helper.setBlock(BASE, block);
        return (SmelterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE));
    }

    private static void put(SmelterBlockEntity smelter, int slot, ItemLike item, int count) {
        smelter.setItem(slot, new ItemStack(item, count));
    }

    /** Enough for exactly one job. */
    private static void run(GameTestHelper helper, SmelterBlockEntity smelter) {
        for (int i = 0; i < smelter.kind().ticks; i++) {
            smelter.work(helper.getLevel(), 1);
        }
    }

    /** Runs a machine at this spot, with a water wheel if the survival mod is there. */
    private static void power(GameTestHelper helper, BlockPos pos) {
        var flowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2);
        if (RhyMods.isInstalled(RhyMods.SURVIVAL)) {
            helper.setBlock(pos.north(), BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "water_wheel")));
            helper.setBlock(pos.north().above(), flowing);
        } else {
            helper.setBlock(pos.north(), flowing);
        }
    }

    private static void assertOutput(GameTestHelper helper, SmelterBlockEntity smelter, ItemLike item, int count) {
        ItemStack out = smelter.getItem(SmelterBlockEntity.OUTPUT);
        helper.assertTrue(out.is(item.asItem()) && out.getCount() == count, "expected " + count + " " + item.asItem() + ", got " + out + " (" + smelter.status() + ")");
    }

    private static SmithingMenu menu(GameTestHelper helper, ServerPlayer player, Station station) {
        return new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BASE)), station);
    }

    /** Hammers a pickaxe head and takes it out of the inventory. */
    private static ItemStack hammer(GameTestHelper helper, ServerPlayer player, Station station, Metal metal, int ingots, float timing) {
        SmithingMenu menu = menu(helper, player, station);
        menu.getSlot(0).set(Hot.heat(new ItemStack(metal.ingot(), ingots), helper.getLevel()));
        menu.start(Shape.PICKAXE_HEAD);
        for (int i = 0; i < 5; i++) {
            menu.hit(timing);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item(metal.id() + "_pickaxe_head").asItem())) {
                return player.getInventory().removeItemNoUpdate(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack assemble(GameTestHelper helper, ItemStack head) {
        CraftingInput input = CraftingInput.of(1, 3, Arrays.asList(head, new ItemStack(Items.STICK), new ItemStack(Items.STICK)));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }
}
