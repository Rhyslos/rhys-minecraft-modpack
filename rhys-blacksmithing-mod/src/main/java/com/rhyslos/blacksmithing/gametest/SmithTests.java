package com.rhyslos.blacksmithing.gametest;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smelting.BellowsBlock;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.SmithingMenu;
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
import net.minecraft.world.inventory.ContainerLevelAccess;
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
        for (String id : new String[]{"crude_furnace", "flat_stone_anvil", "brick_forge", "bellows", "crucible", "leather_straps", "ingot_mould", "plate_mould", "tool_mould", "tongs", "cooling_inlay", survival ? "foundry" : "foundry_without_survival"}) {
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
        helper.setBlock(BASE.above(), ModBlocks.CRUCIBLE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_WATER_BELLOWS, "pumping by hand isn't enough, but it says " + foundry.status());
        power(helper, BASE.east());
        foundry.work(helper.getLevel(), 1);
        helper.assertTrue(foundry.status() == SmelterBlockEntity.Status.NEEDS_HOT_FUEL, "coal isn't hot enough for mithril, but it says " + foundry.status());
        // Steel is fine with coal, and leaves a normal fire burning.
        put(foundry, 0, ModItems.STEEL_INGOT, 2);
        put(foundry, SmelterBlockEntity.MOULD, ModItems.PLATE_MOULD, 1);
        run(helper, foundry);
        assertOutput(helper, foundry, item("steel_armour_plate"), 1);
        foundry.setItem(SmelterBlockEntity.OUTPUT, ItemStack.EMPTY);
        put(foundry, 0, ModItems.RAW_MITHRIL_NUGGET, 16);
        put(foundry, SmelterBlockEntity.MOULD, ModItems.INGOT_MOULD, 1);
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
        put(foundry, 1, Items.AIR, 0);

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
    public static void castPartsAreStillPutTogether(GameTestHelper helper) {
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
        ItemStack plate = new ItemStack(item("bronze_armour_plate"));
        helper.assertTrue(craft(helper, CraftingInput.of(3, 2, List.of(plate, none, plate, plate, new ItemStack(ModItems.LEATHER_STRAPS.get()), plate))).is(item("bronze_chestplate")), "cast plates should still work");
        ItemStack straps = new ItemStack(ModItems.LEATHER_STRAPS.get());
        helper.assertTrue(craft(helper, CraftingInput.of(2, 2, List.of(new ItemStack(item("steel_skull_cap")), straps, new ItemStack(item("steel_visor")), none))).is(item("steel_helmet")), "a skull cap and a visor should make a helmet");
        helper.assertTrue(craft(helper, CraftingInput.of(2, 2, List.of(new ItemStack(item("iron_cuisses")), straps, new ItemStack(item("iron_greaves")), none))).is(Items.IRON_LEGGINGS), "cuisses and greaves should make leggings");
        helper.assertTrue(craft(helper, CraftingInput.of(3, 1, List.of(straps, new ItemStack(item("netherite_sabatons")), straps))).is(Items.NETHERITE_BOOTS), "sabatons and straps should make boots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everythingIsOnTheList(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        for (Metal metal : Metal.values()) {
            List<Forging.Choice> choices = Forging.choices(player, metal);
            helper.assertTrue(choices.stream().filter(choice -> Metal.ofGear(choice.made()) == metal && !choice.made().is(ModItems.SMITHING_HAMMER)).count() == 5 && choices.stream().filter(choice -> Shape.isPart(choice.made())).count() == 8, "expected 5 tools and 8 pieces of armour in " + metal + " tools and armour, got " + choices);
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
        strike(player, piece, 1);
        helper.assertTrue(piece.work().hits() == 1, "cold metal can't be shaped");
        Forging.take(player, piece);
        ItemStack cold = find(player, ModItems.UNFINISHED_PIECE.get());
        helper.assertTrue(piece.isRemoved() && !cold.isEmpty() && !Hot.isHot(cold), "you should get a cold unfinished piece, got " + cold);

        SmelterBlockEntity forge = smelter(helper, ModBlocks.BRICK_FORGE.get());
        helper.setBlock(BASE.east(), ModBlocks.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.BLOWING, true));
        put(forge, SmelterBlockEntity.FUEL, Items.COAL, 8);
        forge.setItem(0, cold);
        run(helper, forge);
        ItemStack hot = forge.getItem(SmelterBlockEntity.OUTPUT).copy();
        helper.assertTrue(hot.is(ModItems.UNFINISHED_PIECE) && Hot.isHot(hot), "the forge should heat it, got " + hot + " (" + forge.status() + ")");

        helper.setBlock(BASE, Blocks.ANVIL);
        player.getInventory().add(hot);
        helper.assertTrue(Forging.use(player, helper.absolutePos(BASE)), "the anvil should take it");
        piece = WorkpieceEntity.at(helper.getLevel(), helper.absolutePos(BASE));
        helper.assertTrue(piece != null && piece.work().hits() == 1, "it should remember its hits");
        strike(player, piece, 1);
        Forging.take(player, piece);
        helper.assertTrue(player.getInventory().countItem(ModItems.NAILS.get()) == 8, "and then become 8 nails");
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
            for (int hit = 0; hit < 3; hit++) {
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
    public static void waterHammerWorksAlone(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.WATER_HAMMER.get());
        SmithingMenu menu = menu(helper, player);
        menu.getSlot(0).set(Hot.heat(new ItemStack(ModItems.STEEL_INGOT.get(), 7), helper.getLevel()));
        menu.start(Shape.BLADE);
        helper.assertTrue(player.getInventory().countItem(item("steel_blade")) == 0, "it needs a water wheel");
        power(helper, BASE);
        menu.start(Shape.BLADE);
        helper.assertTrue(player.getInventory().countItem(item("steel_blade")) == 3, "7 ingots should give 3 blades");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void repairsByWaterNeedPowerAndHeat(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        helper.setBlock(BASE, ModBlocks.WATER_HAMMER.get());
        SmithingMenu menu = menu(helper, player);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(200);
        menu.getSlot(1).set(sword);
        menu.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 5));
        helper.assertTrue(menu.repairCost() == 0, "cold metal can't repair anything");
        Hot.heat(menu.getSlot(0).getItem(), helper.getLevel());
        menu.repair();
        helper.assertTrue(sword.getDamageValue() == 200, "it needs a water wheel");
        power(helper, BASE);
        menu.repair();
        helper.assertTrue(sword.getDamageValue() == 0, "it should be repaired now");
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

    private static SmithingMenu menu(GameTestHelper helper, ServerPlayer player) {
        return new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BASE)));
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
