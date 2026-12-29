package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.light.ResinTorch;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
public class LightTests {
    @GameTest(template = "empty")
    public static void flintCutsGrassFibre(GameTestHelper helper) {
        cutGrass(helper, player(helper, Items.AIR));
        helper.assertTrue(count(helper, ModItems.GRASS_FIBRE.get()) == 0, "bare hands shouldn't give fibre");
        cutGrass(helper, player(helper, Items.FLINT));
        int fibre = count(helper, ModItems.GRASS_FIBRE.get());
        helper.assertTrue(fibre > 8 && fibre <= 40, "expected about 24 fibre from 40 grass, got " + fibre);
        helper.succeed();
    }

    private static void cutGrass(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(BASE.below(), Blocks.DIRT);
        for (int i = 0; i < 40; i++) {
            helper.setBlock(BASE, Blocks.SHORT_GRASS);
            breakBlock(helper, player, BASE);
        }
    }

    @GameTest(template = "empty")
    public static void torchHasToBeLit(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.SMALL_FLINT_AND_STEEL.get());
        helper.setBlock(BASE.below(), Blocks.DIRT);
        helper.setBlock(BASE, ModBlocks.RESIN_TORCH.get());
        helper.assertBlockProperty(BASE, ResinTorch.LIT, false);
        helper.assertTrue(helper.getBlockState(BASE).getLightEmission() == 0, "an unlit torch shouldn't give light");
        helper.useBlock(BASE, player);
        helper.assertBlockProperty(BASE, ResinTorch.LIT, true);
        helper.assertTrue(helper.getBlockState(BASE).getLightEmission() == 14, "a lit torch should give light");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "lighting should wear down the flint and steel");
        helper.assertTrue(player.getMainHandItem().getMaxDamage() == 10, "the small flint and steel should last 10 uses");
        breakBlock(helper, player, BASE);
        helper.assertTrue(count(helper, ModItems.RESIN_TORCH.get()) == 1, "a lit torch should stay lit when broken");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void burningTorchLightsOthers(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.UNLIT_RESIN_TORCH.get(), 12));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.RESIN_TORCH.get()));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        assertHolds(helper, player, InteractionHand.MAIN_HAND, ModItems.RESIN_TORCH.get(), 12);
        assertHolds(helper, player, InteractionHand.OFF_HAND, ModItems.RESIN_TORCH.get(), 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void campfireLightsTorches(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.UNLIT_RESIN_TORCH.get(), 3));
        helper.setBlock(BASE, Blocks.CAMPFIRE);
        helper.useBlock(BASE, player);
        assertHolds(helper, player, InteractionHand.MAIN_HAND, ModItems.RESIN_TORCH.get(), 3);
        helper.succeed();
    }

    private static void assertHolds(GameTestHelper helper, ServerPlayer player, InteractionHand hand, Item item, int count) {
        ItemStack held = player.getItemInHand(hand);
        helper.assertTrue(held.is(item) && held.getCount() == count, "expected " + count + " " + item + ", got " + held);
    }

    @GameTest(template = "empty")
    public static void lightRecipes(GameTestHelper helper) {
        for (String id : new String[]{"twine", "cloth", "rope", "unlit_resin_torch", "small_flint_and_steel", "bedroll"}) {
            helper.assertTrue(hasRecipe(helper, ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, id)), "missing recipe " + id);
        }
        helper.succeed();
    }
}
