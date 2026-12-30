package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.breakBlock;
import static com.rhyslos.survival.gametest.TestHelp.count;
import static com.rhyslos.survival.gametest.TestHelp.hasRecipe;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class StoneTests {
    @GameTest(template = "empty")
    public static void malletSmashesStone(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        breakBlock(helper, player(helper, ModItems.STONE_MALLET.get()), BASE);
        int stones = count(helper, ModItems.LOOSE_STONE.get());
        helper.assertTrue(stones == 2 || stones == 3, "expected 2 or 3 stones, got " + stones);
        helper.assertTrue(count(helper, Items.COBBLESTONE) == 0, "the mallet shouldn't give cobblestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void malletMinesIronAndCobblestone(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.STONE_MALLET.get());
        helper.setBlock(BASE, Blocks.IRON_ORE);
        breakBlock(helper, player, BASE);
        helper.setBlock(BASE, Blocks.COBBLESTONE);
        breakBlock(helper, player, BASE);
        helper.assertTrue(count(helper, Items.RAW_IRON) == 1, "iron ore should give raw iron");
        helper.assertTrue(count(helper, Items.COBBLESTONE) == 1, "cobblestone should come back whole");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pickaxeGivesWholeBlocks(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        breakBlock(helper, player(helper, Items.IRON_PICKAXE), BASE);
        helper.assertTrue(count(helper, Items.COBBLESTONE) == 1, "a pickaxe should still give cobblestone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void looseRocksCanBePickedUp(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE.below(), Blocks.DIRT);
        helper.setBlock(BASE, ModBlocks.LOOSE_STONE.get());
        helper.useBlock(BASE, player);
        helper.assertBlockPresent(Blocks.AIR, BASE);
        helper.setBlock(BASE, ModBlocks.LOOSE_FLINT.get());
        helper.useBlock(BASE, player);
        helper.assertTrue(player.getInventory().countItem(ModItems.LOOSE_STONE.get()) == 1, "should have picked up a stone");
        helper.assertTrue(player.getInventory().countItem(Items.FLINT) == 1, "should have picked up flint");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void looseRocksAreInTheWorld(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (String name : new String[]{"few_loose_stone", "many_loose_stone", "few_loose_flint", "gravel_flint", "river_flint"}) {
            var feature = features.get(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, name));
            helper.assertTrue(feature != null, "missing " + name);
            helper.assertTrue(biomes.getOrThrow(Biomes.RIVER).getGenerationSettings().hasFeature(feature), name + " should be in rivers");
            helper.assertTrue(biomes.getOrThrow(Biomes.PLAINS).getGenerationSettings().hasFeature(feature) == (name.startsWith("few") || name.equals("gravel_flint")), "check whether plains should have " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stoneRecipes(GameTestHelper helper) {
        helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "stone_mallet")), "missing the mallet recipe");
        helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "cobblestone_from_stones")), "missing the cobblestone recipe");
        for (String pickaxe : new String[]{"wooden_pickaxe", "stone_pickaxe"}) {
            helper.assertFalse(hasRecipe(helper, ResourceLocation.withDefaultNamespace(pickaxe)), pickaxe + " can still be crafted");
        }
        helper.succeed();
    }
}
