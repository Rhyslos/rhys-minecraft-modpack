package com.rhyslos.blacksmithing.gametest;

import com.rhyslos.blacksmithing.smelting.HearthBlockEntity;
import com.rhyslos.blacksmithing.smithing.ArmourStands;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlock;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlockEntity;
import com.rhyslos.blacksmithing.smithing.UnfinishedArmourItem;
import com.rhyslos.blacksmithing.smithing.Work;
import com.rhyslos.blacksmithing.smelting.SmelterBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.BlockHitResult;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.MetalPowers;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smelting.BellowsBlock;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.WorkpieceEntity;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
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
                helper.assertTrue(part.made(metal).isEmpty() != metal.makes(part), "wrong about " + metal + " " + part);
            }
            String namespace = metal.ingot() == BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(metal.id() + "_ingot")) && metal != Metal.COPPER ? "minecraft" : Blacksmithing.MOD_ID;
            for (String gear : new String[]{"pickaxe", "axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots"}) {
                if (metal == Metal.DARK_SILVER || metal == Metal.BLACK_STEEL && List.of("pickaxe", "axe", "shovel", "hoe").contains(gear)) {
                    continue;
                }
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, metal.id() + "_" + gear);
                helper.assertTrue(BuiltInRegistries.ITEM.get(id) != Items.AIR && hasRecipe(helper, id), "missing " + id);
                helper.assertTrue(Metal.ofGear(BuiltInRegistries.ITEM.get(id).getDefaultInstance()) == metal, id + " should be " + metal);
            }
        }
        boolean survival = RhyMods.isInstalled(RhyMods.SURVIVAL);
        helper.assertTrue(Shape.SAW_BLADE.made(Metal.COPPER).isEmpty() != survival, "saw blades come with the survival mod");
        for (String id : new String[]{"crude_furnace", "flat_stone_anvil", "brick_forge", "bellows", "crucible", "leather_straps", "ingot_mould", "tongs", "cooling_inlay", survival ? "foundry" : "foundry_without_survival"}) {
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
        forge.work(helper.getLevel(), 1);
        helper.assertTrue(forge.status() == SmelterBlockEntity.Status.USE_HEARTH, "ingots by themselves are heated on top, but it says " + forge.status());
        put(forge, 0, ModItems.RAW_MITHRIL_NUGGET, 4);
        forge.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        forge.work(helper.getLevel(), 1);
        helper.assertTrue(forge.status() == SmelterBlockEntity.Status.TOO_COLD, "mithril should be too much for a forge");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rhycoriumBurnsLonger(GameTestHelper helper) {
        ItemStack rhycorium = new ItemStack(ModItems.RHYCORIUM.get());
        helper.assertTrue(rhycorium.getBurnTime(RecipeType.SMELTING) == 4 * new ItemStack(Items.COAL).getBurnTime(RecipeType.SMELTING), "it should last four times as long as coal");
        for (Item fuel : new Item[]{Items.COAL, ModItems.RHYCORIUM.get()}) {
            SmelterBlockEntity furnace = smelter(helper, ModBlocks.CRUDE_FURNACE.get());
            furnace.clearContent();
            put(furnace, 0, ModItems.RAW_COPPER_NUGGET, 64);
            put(furnace, 1, ModItems.RAW_COPPER_NUGGET, 64);
            put(furnace, SmelterBlockEntity.FUEL, fuel, 1);
            int ticks = 0;
            do {
                furnace.work(helper.getLevel(), 100);
                ticks += 100;
            } while (furnace.status() == SmelterBlockEntity.Status.WORKING && ticks < 10000);
            int expected = fuel == Items.COAL ? 1200 : 4800;
            helper.assertTrue(Math.abs(ticks - expected) <= 200, fuel + " should burn for " + expected + " ticks, not " + ticks);
            helper.setBlock(BASE, Blocks.AIR);
        }
        for (String id : new String[]{"explosive_arrowhead", "explosive_arrow", "rhycorium_block"}) {
            helper.assertTrue(hasRecipe(helper, Blacksmithing.id(id)), "missing recipe " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blazingRhycoriumIsThreeTimesAsFast(GameTestHelper helper) {
        SmelterBlockEntity furnace = smelter(helper, ModBlocks.CRUDE_FURNACE.get());
        put(furnace, 0, ModItems.RAW_COPPER_NUGGET, 30);
        put(furnace, SmelterBlockEntity.FUEL, ModItems.BLAZING_RHYCORIUM, 1);
        run(helper, furnace);
        run(helper, furnace);
        int made = furnace.getItem(SmelterBlockEntity.OUTPUT).getCount();
        helper.assertTrue(made == 5 || made == 6, "it should make 6 in the time of 2, not " + made);
        for (String id : new String[]{"blazing_rhycorium", "rhycorium_briquette"}) {
            helper.assertTrue(hasRecipe(helper, Blacksmithing.id(id)), "missing recipe " + id);
        }
        // Normal furnaces take 200 ticks for one item.
        BlockPos[] places = {BASE.east(2), BASE.west(2)};
        Item[] fuels = {ModItems.BLAZING_RHYCORIUM.get(), Items.COAL};
        for (int i = 0; i < 2; i++) {
            helper.setBlock(places[i], Blocks.FURNACE);
            Container normal = (Container) helper.getLevel().getBlockEntity(helper.absolutePos(places[i]));
            normal.setItem(0, new ItemStack(Items.SAND, 8));
            normal.setItem(1, new ItemStack(fuels[i], 2));
        }
        helper.runAfterDelay(150, () -> {
            Container fast = (Container) helper.getLevel().getBlockEntity(helper.absolutePos(places[0]));
            Container slow = (Container) helper.getLevel().getBlockEntity(helper.absolutePos(places[1]));
            helper.assertTrue(fast.getItem(2).getCount() == 2 && fast.getItem(1).getCount() == 1, "a furnace should have made 2 glass by now, not " + fast.getItem(2));
            helper.assertTrue(slow.getItem(2).isEmpty(), "coal shouldn't be faster than before");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sinaniteLastsTheLongest(GameTestHelper helper) {
        for (String gear : new String[]{"pickaxe", "sword", "helmet", "chestplate", "leggings", "boots"}) {
            int sinanite = item("sinanite_" + gear).getDefaultInstance().getMaxDamage();
            helper.assertTrue(sinanite > 2 * item("mithril_" + gear).getDefaultInstance().getMaxDamage(), "sinanite " + gear + " should last far longer than mithril, not " + sinanite);
        }
        ItemStack chestplate = item("sinanite_chestplate").getDefaultInstance();
        helper.assertTrue(chestplate.getAttributeModifiers().modifiers().stream().noneMatch(entry -> entry.attribute().is(Attributes.MOVEMENT_SPEED)), "only mithril is light");
        if (RhyMods.isInstalled(RhyMods.SURVIVAL)) {
            helper.assertTrue(chestplate.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(RhyMods.SURVIVAL, "suits_any_weather"))), "it shouldn't need a lining");
            // The Survival mod isn't there when this is compiled.
            float warmth = clothing("warmth", chestplate);
            float cooling = clothing("cooling", chestplate);
            helper.assertTrue(warmth == 2 && cooling == 31, "it should warm like a lining and cool like an inlay, not " + warmth + " and " + cooling);
            helper.assertTrue(clothing("warmth", item("mithril_chestplate").getDefaultInstance()) == 0, "mithril still needs one");
        }
        helper.succeed();
    }

    private static float clothing(String method, ItemStack stack) {
        try {
            return (float) Class.forName("com.rhyslos.survival.clothing.Clothing").getMethod(method, ItemStack.class).invoke(null, stack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void silverAndBlackSteelAreMixed(GameTestHelper helper) {
        SmelterBlockEntity forge = smelter(helper, ModBlocks.BRICK_FORGE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        put(forge, 0, ModItems.STEEL_INGOT, 3);
        put(forge, 1, () -> Items.OBSIDIAN, 1);
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        run(helper, forge);
        helper.assertTrue(forge.getItem(SmelterBlockEntity.OUTPUT).is(ModItems.BLACK_STEEL_INGOT) && forge.getItem(SmelterBlockEntity.OUTPUT).getCount() == 3, "3 steel and 1 obsidian should be 3 black steel, not " + forge.getItem(SmelterBlockEntity.OUTPUT));
        forge.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        put(forge, 0, ModItems.RAW_SILVER_NUGGET, 3);
        run(helper, forge);
        helper.assertTrue(forge.getItem(SmelterBlockEntity.OUTPUT).is(ModItems.SILVER_INGOT), "3 raw nuggets should be silver, not " + forge.getItem(SmelterBlockEntity.OUTPUT));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void silverHurtsTheUndead(GameTestHelper helper) {
        ServerPlayer player = player(helper, item("silver_sword"));
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, BASE);
        var villager = helper.spawnWithNoFreeWill(EntityType.VINDICATOR, BASE.east(2));
        var skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, BASE.west(2));
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        zombie.hurt(player.damageSources().playerAttack(player), 6);
        villager.hurt(player.damageSources().playerAttack(player), 6);
        helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth() - 9 && villager.getHealth() == villager.getMaxHealth() - 6, "silver should hurt a zombie for 9 and others for 6, they have " + zombie.getHealth() + " and " + villager.getHealth());
        ItemStack ammo = new ItemStack(ModItems.SILVER_ARROW.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        helper.assertTrue(((BowItem) Items.BOW).getAllSupportedProjectiles().test(ammo) && hasRecipe(helper, Blacksmithing.id("silver_arrow")), "bows should take it");
        var arrow = ModItems.SILVER_ARROW.get().createArrow(helper.getLevel(), ammo, player, player.getMainHandItem());
        skeleton.hurt(player.damageSources().arrow(arrow, player), 4);
        helper.assertTrue(skeleton.getHealth() == skeleton.getMaxHealth() - 6, "a silver arrow should hurt a skeleton for 6, it has " + skeleton.getHealth());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blackSteelStopsExplosions(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        for (ArmorItem.Type type : Shape.ARMOUR.keySet()) {
            player.setItemSlot(type.getSlot(), item("black_steel_" + type.getName()).getDefaultInstance());
        }
        helper.assertTrue(Math.abs(MetalPowers.againstExplosions(player) - 0.6F) < 0.001F, "a full set should stop 60%, not " + MetalPowers.againstExplosions(player));
        player.setItemSlot(EquipmentSlot.CHEST, item("steel_chestplate").getDefaultInstance());
        helper.assertTrue(Math.abs(MetalPowers.againstExplosions(player) - 0.36F) < 0.001F, "without the chest it should be 36%, not " + MetalPowers.againstExplosions(player));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void explosiveArrowsBurnCreatures(GameTestHelper helper) {
        for (int x = 1; x < 6; x++) {
            for (int z = 1; z < 6; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GLASS);
            }
        }
        var hit = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE);
        var beside = helper.spawnWithNoFreeWill(EntityType.HUSK, BASE.east(2));
        helper.spawnItem(Items.DIAMOND, BASE.west().getBottomCenter());
        ServerPlayer player = player(helper, Items.BOW);
        ItemStack ammo = new ItemStack(ModItems.EXPLOSIVE_ARROW.get());
        helper.assertTrue(((BowItem) Items.BOW).getAllSupportedProjectiles().test(ammo), "bows should take it");
        var arrow = ModItems.EXPLOSIVE_ARROW.get().createArrow(helper.getLevel(), ammo, player, player.getMainHandItem());
        arrow.setPos(helper.absoluteVec(BASE.getBottomCenter().add(0, 1, -1.5)));
        arrow.setDeltaMovement(helper.absoluteVec(new Vec3(0, 0, 1)).subtract(helper.absoluteVec(Vec3.ZERO)));
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(arrow.isRemoved(), "the arrow should be used up");
            helper.assertTrue(hit.isOnFire() && beside.isOnFire(), "both should burn");
            helper.assertTrue(hit.getHealth() < hit.getMaxHealth() && beside.getHealth() < beside.getMaxHealth(), "both should be hurt");
            helper.assertBlockPresent(Blocks.GLASS, new BlockPos(3, 0, 3));
            helper.assertTrue(count(helper, Items.DIAMOND) == 1, "dropped items should survive");
            hit.discard();
            beside.discard();
            helper.succeed();
        });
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
        helper.setBlock(BASE.west(), ModBlocks.CRUCIBLE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_WATER_BELLOWS, "pumping by hand isn't enough, but it says " + foundry.status());
        power(helper, BASE.east());
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_HOT_FUEL, "coal isn't hot enough for mithril, but it says " + foundry.status());
        // Steel is fine with coal, and leaves a normal fire burning. 
        helper.assertTrue(foundry.burnFor(helper.getLevel(), Metal.STEEL.heat) == SmelterBlockEntity.Status.WORKING && foundry.isBurning(), "coal should be enough to heat steel on top");
        foundry.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        put(foundry, 0, ModItems.RAW_MITHRIL_NUGGET, 16);
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_HOT_FUEL, "a coal fire that's already burning isn't enough either");
        put(foundry, SmelterBlockEntity.FUEL, ModItems.RHYCORIUM_BRIQUETTE, 1);
        run(helper, foundry);
        assertOutput(helper, foundry, ModItems.MITHRIL_INGOT, 4);
        helper.assertTrue(foundry.getItem(SmelterBlockEntity.FUEL).isEmpty(), "it should have used the briquette");
        // One briquette lasts for more than one batch.
        put(foundry, 0, Items.NETHERITE_SCRAP, 4);
        put(foundry, 1, Items.GOLD_INGOT, 4);
        foundry.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        run(helper, foundry);
        assertOutput(helper, foundry, Items.NETHERITE_INGOT, 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goodHitsMakeGoodGear(GameTestHelper helper) {
        ServerPlayer player = smith(helper, ModBlocks.FLAT_STONE_ANVIL.get());
        ItemStack best = forge(helper, player, Metal.BRONZE, item("bronze_pickaxe"), 1);
        helper.assertTrue(best.is(item("bronze_pickaxe")) && Quality.of(best) == Quality.MASTERWORK && Hot.isHot(best), "perfect hits should give a hot masterwork pickaxe, got " + best);
        ItemStack worst = forge(helper, player, Metal.BRONZE, item("bronze_pickaxe"), 0.1F);
        helper.assertTrue(Quality.of(worst) == Quality.CRUDE, "bad hits should give a crude one, not " + Quality.of(worst));
        helper.assertTrue(player.getInventory().countItem(Items.STICK) == 0, "both should have used their 2 sticks");
        Hot.quench(best);
        Hot.quench(worst);
        helper.assertTrue(best.getMaxDamage() == 322 && worst.getMaxDamage() == 184, "expected 322 and 184 uses, got " + best.getMaxDamage() + " and " + worst.getMaxDamage());
        helper.assertTrue(best.getDestroySpeed(Blocks.STONE.defaultBlockState()) > worst.getDestroySpeed(Blocks.STONE.defaultBlockState()), "the better one should be faster");
        helper.assertTrue(best.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) && !best.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "bronze mines like iron");
        helper.assertTrue(item("steel_pickaxe").getDefaultInstance().isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "steel should mine obsidian");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void partsKeepTheirQuality(GameTestHelper helper) {
        ItemStack head = new ItemStack(item("bronze_pickaxe_head"));
        head.set(ModComponents.QUALITY, Quality.FINE);
        helper.assertTrue(assemble(helper, Hot.heat(head.copy(), helper.getLevel())).isEmpty(), "hot metal can't be put together");
        ItemStack pickaxe = assemble(helper, head);
        helper.assertTrue(pickaxe.is(item("bronze_pickaxe")) && Quality.of(pickaxe) == Quality.FINE && pickaxe.getMaxDamage() == 276, "expected a fine pickaxe with 276 uses, got " + pickaxe);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chestplatesAreMadeInPieces(GameTestHelper helper) {
        ServerPlayer player = smith(helper, ModBlocks.FLAT_STONE_ANVIL.get());
        List<ItemStack> pieces = new ArrayList<>();
        for (Shape shape : Shape.ARMOUR.get(ArmorItem.Type.CHESTPLATE)) {
            player.getInventory().add(Hot.heat(new ItemStack(ModItems.BRONZE_INGOT.get(), shape.cost), helper.getLevel()));
            WorkpieceEntity piece = lay(helper, player, item("bronze_" + shape.id()));
            helper.assertTrue(piece != null && piece.work().needed() == shape.hits, "couldn't start on " + shape);
            while (!piece.work().isDone()) {
                strike(player, piece, shape == Shape.GAUNTLETS ? 0.75F : 1);
            }
            Forging.take(player, piece);
            ItemStack made = find(player, item("bronze_" + shape.id()));
            helper.assertTrue(made.has(ModComponents.QUALITY) && Hot.isHot(made), shape + " should be hot and have a quality, got " + made);
            Hot.quench(made);
            pieces.add(made.copy());
        }
        helper.assertTrue(player.getInventory().countItem(ModItems.BRONZE_INGOT.get()) == 0, "all the metal should be used");
        ItemStack none = ItemStack.EMPTY;
        CraftingInput input = CraftingInput.of(2, 3, List.of(pieces.get(0), none, pieces.get(1), new ItemStack(ModItems.LEATHER_STRAPS.get()), pieces.get(2), none));
        ItemStack chestplate = craft(helper, input);
        helper.assertTrue(chestplate.is(item("bronze_chestplate")) && Quality.of(chestplate) == Quality.MASTERWORK, "two masterwork pieces and a fine one should make a masterwork chestplate, got " + chestplate);
        ItemStack straps = new ItemStack(ModItems.LEATHER_STRAPS.get());
        helper.assertTrue(craft(helper, CraftingInput.of(2, 2, List.of(new ItemStack(item("copper_skull_cap")), straps, new ItemStack(item("copper_visor")), none))).is(item("copper_helmet")), "a skull cap and a visor should make a helmet");
        helper.assertTrue(craft(helper, CraftingInput.of(2, 2, List.of(new ItemStack(item("iron_cuisses")), straps, new ItemStack(item("iron_greaves")), none))).isEmpty(), "iron armour is too much for a crafting table");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armourStandsPutArmourTogether(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, BASE);
        for (Metal metal : Metal.values()) {
            if (!metal.makes(Shape.VISOR)) {
                continue;
            }
            for (ArmorItem.Type type : Shape.ARMOUR.keySet()) {
                for (Shape shape : Shape.ARMOUR.get(type)) {
                    ItemStack piece = shape.made(metal);
                    piece.set(ModComponents.QUALITY, Quality.FINE);
                    player.setItemInHand(InteractionHand.MAIN_HAND, piece);
                    helper.assertTrue(ArmourStands.use(player, stand, 1), "the stand should react to " + piece);
                    helper.assertTrue(piece.isEmpty() == metal.needsAnvil, "only iron and better hangs on a stand, not " + piece);
                }
                ItemStack straps = new ItemStack(ModItems.LEATHER_STRAPS.get(), 8);
                player.setItemInHand(InteractionHand.MAIN_HAND, straps);
                ArmourStands.use(player, stand, 1);
                ItemStack armour = stand.getItemBySlot(type.getSlot());
                if (metal.needsAnvil) {
                    helper.assertTrue(Metal.ofGear(armour) == metal && armour.getItem() instanceof ArmorItem made && made.getType() == type && Quality.of(armour) == Quality.FINE, "expected fine " + metal + " " + type + ", got " + armour);
                    helper.assertTrue(straps.getCount() == (type == ArmorItem.Type.BOOTS ? 6 : 7), "wrong number of straps for " + type + ", " + straps + " left");
                } else {
                    helper.assertTrue(armour.isEmpty(), "nothing should be on the stand");
                }
                stand.setItemSlot(type.getSlot(), ItemStack.EMPTY);
            }
        }
        // Pieces can be taken off again.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("iron_visor")));
        ArmourStands.use(player, stand, 1.7);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LEATHER_STRAPS.get()));
        ArmourStands.use(player, stand, 1.7);
        helper.assertTrue(UnfinishedArmourItem.pieces(stand.getItemBySlot(EquipmentSlot.HEAD)).size() == 1, "a visor alone isn't a helmet");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(ArmourStands.use(player, stand, 1.7) && player.getMainHandItem().is(item("iron_visor")) && stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "an empty hand should take the visor back");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(ArmourStands.use(player, stand, 1.7), "and after that the stand works like normal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hearthsHeatMetalBitByBit(GameTestHelper helper) {
        SmelterBlockEntity forge = smelter(helper, ModBlocks.BRICK_FORGE.get());
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        helper.setBlock(BASE.above(), ModBlocks.HEARTH.get());
        HearthBlockEntity hearth = (HearthBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above()));
        ServerPlayer player = player(helper, Items.IRON_INGOT);
        player.getMainHandItem().setCount(5);
        for (int i = 0; i < 5; i++) {
            hearth.use(player, player.getMainHandItem());
        }
        helper.assertTrue(hearth.pieces().size() == 4 && player.getMainHandItem().getCount() == 1, "there's room for 4, got " + hearth.pieces().size());
        heat(helper, hearth, 20);
        helper.assertTrue(hearth.pieces().getFirst().heat() == 0, "iron needs bellows");
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        heat(helper, hearth, 120);
        float half = hearth.pieces().getFirst().heat();
        helper.assertTrue(half > 0.45F && half < 0.55F, "iron should be half done after 6 seconds, not " + half);
        heat(helper, hearth, 125);
        helper.assertTrue(hearth.pieces().stream().allMatch(HearthBlockEntity.Piece::isReady), "and ready after 12");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        hearth.use(player, ItemStack.EMPTY);
        helper.assertTrue(hearth.pieces().size() == 4, "it's too hot without tongs");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TONGS.get()));
        hearth.use(player, ItemStack.EMPTY);
        ItemStack hot = find(player, Items.IRON_INGOT);
        helper.assertTrue(hearth.pieces().isEmpty() && hot.getCount() == 4 && Hot.warmth(hot, helper.getLevel()) > 0.98F, "4 white-hot ingots should come out, got " + hot + " " + Hot.warmth(hot, helper.getLevel()));
        helper.succeed();
    }

    /** Lets the hearth and the forge under it run. The test is over before the world gets to it. */
    private static void heat(GameTestHelper helper, HearthBlockEntity hearth, int ticks) {
        for (int i = 0; i < ticks; i++) {
            ((SmelterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE))).work(helper.getLevel(), 1);
            hearth.work(helper.getLevel());
        }
    }

    @GameTest(template = "empty")
    public static void betterFiresAndMetalsDiffer(GameTestHelper helper) {
        Metal[] metals = {Metal.COPPER, Metal.BRONZE, Metal.IRON, Metal.STEEL, Metal.MITHRIL, Metal.SINANITE, Metal.NETHERITE};
        for (int i = 1; i < metals.length; i++) {
            helper.assertTrue(Hot.life(metals[i]) > Hot.life(metals[i - 1]) && metals[i].heatSeconds > metals[i - 1].heatSeconds, metals[i] + " should stay warm longer than " + metals[i - 1] + ", and take longer to heat");
        }
        SmelterBlock.Kind crude = SmelterBlock.Kind.CRUDE_FURNACE;
        SmelterBlock.Kind forge = SmelterBlock.Kind.BRICK_FORGE;
        SmelterBlock.Kind foundry = SmelterBlock.Kind.FOUNDRY;
        helper.assertTrue(crude.heating > forge.heating && forge.heating > foundry.heating && crude.keepsHeat < forge.keepsHeat && forge.keepsHeat < foundry.keepsHeat, "each fire should be better than the last");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoColdHitsAreForgiven(GameTestHelper helper) {
        // How many of the last hits are on cold metal, how good those are, and what it should become.
        Object[][] cases = {{0, 1F, Quality.MASTERWORK}, {2, 1F, Quality.MASTERWORK}, {3, 1F, Quality.FINE}, {1, 0.7F, Quality.FINE}, {6, 1F, Quality.PLAIN}, {7, 1F, Quality.CRUDE}};
        for (Object[] one : cases) {
            ServerPlayer player = smith(helper, Blocks.ANVIL);
            player.getInventory().add(Hot.heat(new ItemStack(Items.IRON_INGOT, 3), helper.getLevel()));
            player.getInventory().add(new ItemStack(Items.STICK, 2));
            WorkpieceEntity piece = lay(helper, player, Items.IRON_PICKAXE);
            int cold = (int) one[0];
            while (!piece.work().isDone()) {
                boolean late = piece.work().needed() - piece.work().hits() <= cold;
                if (late) {
                    piece.piece().set(ModComponents.HOT, new Hot(helper.getLevel().getGameTime() + Hot.life(Metal.IRON) / 5));
                }
                helper.assertTrue(piece.isTooCold() == late, "the metal should " + (late ? "" : "not ") + "be too cold");
                strike(player, piece, late ? (float) one[1] : 1);
            }
            Forging.take(player, piece);
            ItemStack made = find(player, Items.IRON_PICKAXE);
            helper.assertTrue(Quality.of(made) == one[2] && Hot.isHot(made), cold + " cold hits should give " + one[2] + ", not " + Quality.of(made));
            player.getInventory().clearContent();
        }
        // Heating it again gives you two new ones.
        ItemStack piece = Work.start(new ItemStack(Items.IRON_PICKAXE), Items.IRON_PICKAXE, Metal.IRON, 10, false, new Hot(0));
        for (int i = 0; i < 4; i++) {
            piece.set(ModComponents.WORK, piece.get(ModComponents.WORK).coldHit(1));
            if (i == 1) {
                Hot.heat(piece, helper.getLevel());
            }
        }
        helper.assertTrue(piece.get(ModComponents.WORK).total() == 4, "nothing should be lost, but it's " + piece.get(ModComponents.WORK).total());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void waterCoolsInFiveSeconds(GameTestHelper helper) {
        helper.setBlock(BASE, ModBlocks.QUENCHING_TUB.get());
        ServerPlayer player = player(helper, Items.WATER_BUCKET);
        BlockPos tub = helper.absolutePos(BASE);
        BlockHitResult hit = new BlockHitResult(tub.getCenter().add(0, 0.2, 0), Direction.UP, tub, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(helper.getBlockState(BASE).getValue(QuenchingTubBlock.WATER) && player.getMainHandItem().is(Items.BUCKET), "a bucket should fill it");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TONGS.get()));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(ModComponents.QUALITY, Quality.MASTERWORK);
        player.getInventory().setItem(5, Hot.heat(sword, helper.getLevel()));
        helper.onEachTick(() -> {
            if (helper.getTick() % 4 == 0 && Hot.isHot(sword)) {
                player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            }
        });
        helper.runAtTickTime(50, () -> {
            float warmth = Hot.warmth(sword, helper.getLevel());
            helper.assertTrue(warmth > 0.3F && warmth < 0.75F, "it should be about half cooled, not " + warmth);
            helper.assertTrue(((QuenchingTubBlockEntity) helper.getLevel().getBlockEntity(tub)).dipped().is(Items.IRON_SWORD), "the sword should show in the water");
        });
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(!Hot.isHot(sword) && Quality.of(sword) == Quality.MASTERWORK && sword.getMaxDamage() == 350, "it should be cold and still a masterwork, got " + Quality.of(sword) + " " + sword.getMaxDamage());
            helper.assertTrue(((QuenchingTubBlockEntity) helper.getLevel().getBlockEntity(tub)).dipped().isEmpty(), "and the tub should be empty again");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void everythingIsOnTheList(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        for (Metal metal : Metal.values()) {
            List<Forging.Choice> choices = Forging.choices(player, metal);
            helper.assertTrue(choices.stream().filter(choice -> Metal.ofGear(choice.made()) == metal && !choice.made().is(ModItems.SMITHING_HAMMER)).count() == (metal == Metal.DARK_SILVER ? 0 : metal == Metal.BLACK_STEEL ? 1 : 5) && choices.stream().filter(choice -> Shape.isPart(choice.made())).count() == (metal == Metal.DARK_SILVER ? 0 : 8), "expected 5 tools and 8 pieces of armour in " + metal + " tools and armour, got " + choices);
        }
        List<Forging.Choice> bronze = Forging.choices(player, Metal.BRONZE);
        helper.assertTrue(bronze.getFirst().made().is(item("bronze_sword")) && bronze.getFirst().cost() == 2 && bronze.getFirst().look() == item("bronze_blade")
                && bronze.getFirst().extras().size() == 1 && bronze.getFirst().extras().getFirst().count() == 1, "a sword should take 2 ingots and a stick, got " + bronze.getFirst());
        Forging.Choice breastplate = bronze.stream().filter(choice -> choice.made().is(item("bronze_breastplate"))).findFirst().orElseThrow();
        helper.assertTrue(breastplate.hits() > bronze.getFirst().hits(), "a breastplate should take more hits than a sword");
        helper.assertTrue(cost(ArmorItem.Type.HELMET) == 4 && cost(ArmorItem.Type.CHESTPLATE) == 8 && cost(ArmorItem.Type.LEGGINGS) == 6 && cost(ArmorItem.Type.BOOTS) == 4, "the pieces should cost the same metal as before");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ironNeedsARealAnvil(GameTestHelper helper) {
        ServerPlayer player = smith(helper, ModBlocks.FLAT_STONE_ANVIL.get());
        helper.assertTrue(forge(helper, player, Metal.IRON, Items.IRON_PICKAXE, 1).isEmpty(), "a flat stone can't handle iron");
        player.getInventory().clearContent();
        player = smith(helper, Blocks.ANVIL);
        ItemStack pickaxe = forge(helper, player, Metal.IRON, Items.IRON_PICKAXE, 0.75F);
        helper.assertTrue(pickaxe.is(Items.IRON_PICKAXE) && Quality.of(pickaxe) == Quality.FINE, "an iron anvil can, but got " + pickaxe);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotMetalNeedsTongs(GameTestHelper helper) {
        ServerPlayer player = smith(helper, Blocks.ANVIL);
        player.getInventory().add(Hot.heat(new ItemStack(Items.IRON_INGOT, 1), helper.getLevel()));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.assertTrue(lay(helper, player, ModItems.NAILS.get()) == null, "it's too hot without tongs");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TONGS.get()));
        WorkpieceEntity piece = lay(helper, player, ModItems.NAILS.get());
        helper.assertTrue(piece != null, "tongs should be enough");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        Forging.take(player, piece);
        helper.assertFalse(piece.isRemoved(), "picking it up needs tongs too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coldPiecesGoBackInTheFire(GameTestHelper helper) {
        ServerPlayer player = smith(helper, Blocks.ANVIL);
        player.getInventory().add(Hot.heat(new ItemStack(Items.IRON_INGOT, 1), helper.getLevel()));
        WorkpieceEntity piece = lay(helper, player, ModItems.NAILS.get());
        strike(player, piece, 1);
        piece.piece().set(ModComponents.HOT, new Hot(0));
        Forging.take(player, piece);
        ItemStack cold = find(player, ModItems.UNFINISHED_PIECE.get());
        helper.assertTrue(piece.isRemoved() && !cold.isEmpty() && !Hot.isHot(cold), "you should get a cold unfinished piece, got " + cold);

        SmelterBlockEntity forge = smelter(helper, ModBlocks.BRICK_FORGE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        helper.setBlock(BASE.above(), ModBlocks.HEARTH.get());
        HearthBlockEntity hearth = (HearthBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above()));
        // With the tongs, the piece you carry goes in by itself.
        hearth.use(player, player.getMainHandItem());
        helper.assertTrue(hearth.pieces().size() == 1 && find(player, ModItems.UNFINISHED_PIECE.get()).isEmpty(), "the piece should lie in the fire");
        heat(helper, hearth, 245);
        hearth.use(player, player.getMainHandItem());
        ItemStack hot = find(player, ModItems.UNFINISHED_PIECE.get());
        helper.assertTrue(Hot.warmth(hot, helper.getLevel()) > 0.98F, "it should be hot again, got " + hot);

        helper.setBlock(BASE, Blocks.ANVIL);
        helper.assertTrue(Forging.use(player, helper.absolutePos(BASE)), "the anvil should take it");
        piece = WorkpieceEntity.at(helper.getLevel(), helper.absolutePos(BASE));
        helper.assertTrue(piece != null && piece.work().hits() == 1, "it should remember its hits");
        while (!piece.work().isDone()) {
            strike(player, piece, 1);
        }
        Forging.take(player, piece);
        helper.assertTrue(player.getInventory().countItem(ModItems.NAILS.get()) == 8, "and then become 8 nails");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void failedWorkMeltsBackToHalf(GameTestHelper helper) {
        SmelterBlockEntity furnace = smelter(helper, ModBlocks.CRUDE_FURNACE.get());
        put(furnace, SmelterBlockEntity.FUEL, Items.CHARCOAL, 8);
        // Five ingots went into it.
        furnace.setItem(0, FailedWorkItem.of(Metal.BRONZE, 3));
        furnace.setItem(1, FailedWorkItem.of(Metal.BRONZE, 2));
        for (int i = 0; i < 4; i++) {
            run(helper, furnace);
        }
        assertOutput(helper, furnace, ModItems.BRONZE_INGOT, 2);
        helper.assertTrue(furnace.getItem(0).getCount() + furnace.getItem(1).getCount() == 1, "one piece should be left over, because it takes two");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheAnvilDropsThePiece(GameTestHelper helper) {
        ServerPlayer player = smith(helper, Blocks.ANVIL);
        player.getInventory().add(Hot.heat(new ItemStack(Items.IRON_INGOT, 1), helper.getLevel()));
        WorkpieceEntity piece = lay(helper, player, ModItems.NAILS.get());
        helper.setBlock(BASE, Blocks.AIR);
        helper.succeedWhen(() -> helper.assertTrue(piece.isRemoved() && count(helper, ModItems.UNFINISHED_PIECE.get()) == 1, "the piece should fall off"));
    }

    @GameTest(template = "empty")
    public static void repairsLastForever(GameTestHelper helper) {
        ServerPlayer player = smith(helper, Blocks.ANVIL);
        for (int i = 0; i < 5; i++) {
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamageValue(200);
            player.getInventory().add(sword);
            player.getInventory().add(Hot.heat(new ItemStack(Items.IRON_INGOT, 5), helper.getLevel()));
            Forging.Choice repair = Forging.choices(player, Metal.IRON).stream().filter(Forging.Choice::repair).findFirst().orElseThrow();
            helper.assertTrue(repair.cost() == 3, "it should cost 3 ingots, not " + repair.cost());
            Forging.begin(player, helper.absolutePos(BASE), repair.number());
            WorkpieceEntity piece = WorkpieceEntity.at(helper.getLevel(), helper.absolutePos(BASE));
            helper.assertTrue(piece != null && find(player, Items.IRON_SWORD).isEmpty(), "the sword should lie on the anvil");
            for (int hit = 0; hit < 6; hit++) {
                strike(player, piece, 0.5F);
            }
            Forging.take(player, piece);
            ItemStack fixed = find(player, Items.IRON_SWORD);
            helper.assertTrue(fixed.is(Items.IRON_SWORD) && fixed.getDamageValue() == 0 && fixed.getMaxDamage() == 250 && !Hot.isHot(fixed), "it should be as good as new, got " + fixed);
            helper.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 2, "2 ingots should be left");
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.IRON_SWORD) || stack.is(Items.IRON_INGOT), -1, player.inventoryMenu.getCraftSlots());
        }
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

    private static Item item(String id) {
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

    /** Someone with a hammer and tongs in front of an anvil. */
    private static ServerPlayer smith(GameTestHelper helper, Block anvil) {
        helper.setBlock(BASE, anvil);
        ServerPlayer player = player(helper, ModItems.SMITHING_HAMMER.get());
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TONGS.get()));
        return player;
    }

    /** Lays hot metal on the anvil to make this. Null if it isn't allowed. */
    private static WorkpieceEntity lay(GameTestHelper helper, ServerPlayer player, Item made) {
        Forging.choices(player, Forging.hotMetal(player)).stream().filter(choice -> choice.made().is(made)).findFirst()
                .ifPresent(choice -> Forging.begin(player, helper.absolutePos(BASE), choice.number()));
        return WorkpieceEntity.at(helper.getLevel(), helper.absolutePos(BASE));
    }

    private static int cost(ArmorItem.Type armour) {
        return Shape.ARMOUR.get(armour).stream().mapToInt(shape -> shape.cost).sum();
    }

    private static void strike(ServerPlayer player, WorkpieceEntity piece, float score) {
        piece.rest();
        Forging.strike(player, piece, score);
    }

    /** Makes a pickaxe from start to end and takes it out of the inventory. */
    private static ItemStack forge(GameTestHelper helper, ServerPlayer player, Metal metal, Item made, float score) {
        player.getInventory().add(Hot.heat(new ItemStack(metal.ingot(), 3), helper.getLevel()));
        player.getInventory().add(new ItemStack(Items.STICK, 2));
        WorkpieceEntity piece = lay(helper, player, made);
        if (piece == null) {
            return ItemStack.EMPTY;
        }
        while (!piece.work().isDone()) {
            strike(player, piece, score);
        }
        Forging.take(player, piece);
        ItemStack found = find(player, made);
        ItemStack copy = found.copy();
        found.setCount(0);
        return copy;
    }

    private static ItemStack find(ServerPlayer player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).findFirst().orElse(ItemStack.EMPTY);
    }

    private static ItemStack assemble(GameTestHelper helper, ItemStack head) {
        CraftingInput input = CraftingInput.of(1, 3, Arrays.asList(head, new ItemStack(Items.STICK), new ItemStack(Items.STICK)));
        return craft(helper, input);
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }
}
