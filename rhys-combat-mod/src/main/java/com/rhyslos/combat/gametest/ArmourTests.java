package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.armour.ArmourEvents;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.armour.Kind;
import com.rhyslos.combat.armour.Numbers;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Pattern;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static com.rhyslos.combat.gametest.TestHelp.BASE;
import static com.rhyslos.combat.gametest.TestHelp.player;

@GameTestHolder(Combat.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmourTests {
    private static final boolean SMITHING = RhyMods.isInstalled(RhyMods.BLACKSMITHING);

    private static ItemStack stack(String id) {
        Item item = BuiltInRegistries.ITEM.get(id.contains(":") ? ResourceLocation.parse(id) : Combat.id(id));
        if (item == Items.AIR) {
            throw new IllegalStateException("There's no " + id);
        }
        return new ItemStack(item);
    }

    private static ItemStack smithed(String id) {
        return stack(RhyMods.BLACKSMITHING + ":" + id);
    }

    private static CraftingInput grid(ItemStack... stacks) {
        List<ItemStack> all = new ArrayList<>(List.of(stacks));
        while (all.size() < 9) {
            all.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, all);
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... stacks) {
        CraftingInput input = grid(stacks);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static List<ItemStack> left(GameTestHelper helper, ItemStack... stacks) {
        CraftingInput input = grid(stacks);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).map(recipe -> recipe.value().getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList()).orElse(List.of());
    }

    private static double attribute(ItemStack armour, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        return armour.getAttributeModifiers().modifiers().stream().filter(entry -> entry.attribute().is(attribute)).mapToDouble(entry -> entry.modifier().amount()).sum();
    }

    @GameTest(template = "empty")
    public static void everythingCanBeMade(GameTestHelper helper) {
        Set<Item> made = new java.util.HashSet<>();
        for (RecipeHolder<CraftingRecipe> recipe : helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            made.add(recipe.value().getResultItem(helper.getLevel().registryAccess()).getItem());
        }
        Set<String> missing = new TreeSet<>();
        for (var entry : ModItems.ITEMS.getEntries()) {
            Item item = entry.get();
            String name = entry.getId().getPath();
            boolean strapped = ModItems.made(item) != null && ModItems.made(item).piece() == null && item instanceof ArmorItem;
            boolean hammered = SMITHING && (name.endsWith("_rivets") || name.endsWith("_plates") || name.equals("hunting_arrowhead") || name.equals("bodkin_arrowhead") || name.equals("iron_trigger"));
            // From animals, and from the rack in the Survival mod.
            boolean found = name.equals("sinew") || name.equals("dried_sinew");
            if (ModItems.canBeMade(item) && !strapped && !hammered && !found && !name.equals("grand_masters_pattern") && !made.contains(item)) {
                missing.add(name);
            }
        }
        helper.assertTrue(missing.isEmpty(), "No recipe for " + missing);
        helper.succeed();
    }

    /** Each shape needs a model, a picture and a name, and every shape has to be learnable. */
    @GameTest(template = "empty")
    public static void everyShapeIsThere(GameTestHelper helper) {
        var file = ModList.get().getModFileById(Combat.MOD_ID).getFile();
        Set<String> missing = new TreeSet<>();
        int count = 0;
        for (Piece piece : Piece.values()) {
            if (piece == Piece.VISOR) {
                continue;
            }
            Set<String> shapes = new TreeSet<>();
            for (Kind kind : Kind.values()) {
                shapes.add(piece.basicShape(kind));
            }
            for (Pattern pattern : Pattern.values()) {
                for (String shape : pattern.shapes.getOrDefault(piece, List.of())) {
                    shapes.add(shape);
                    helper.assertTrue(Piece.kindOf(shape) == pattern.kind(), shape + " is on the wrong kind of pattern");
                }
            }
            for (String shape : shapes) {
                count++;
                if (!Files.exists(file.findResource("assets", Combat.MOD_ID, "armour", piece.getSerializedName(), shape + ".json")) || !Files.exists(file.findResource("assets", Combat.MOD_ID, "textures", "armour", piece.getSerializedName(), shape + ".png"))) {
                    missing.add(piece + " " + shape);
                }
            }
        }
        helper.assertTrue(missing.isEmpty(), "Missing shapes: " + missing);
        helper.assertTrue(count == 60, "there should be 60 shapes, not " + count);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wholeSetsAreJustThat(GameTestHelper helper) {
        for (ArmourMetal metal : ArmourMetal.FOR_LEATHER) {
            String m = metal.id() + "_";
            ItemStack armour = Armour.join(List.of(stack(m + "bracers"), stack(m + "brigandine"), stack(m + "archers_caps")));
            helper.assertTrue(armour.is(ModItems.item(m + "leather_chestplate")) && !armour.has(ModComponents.PARTS) && Armour.isMedium(armour), "expected plain " + m + "leather, got " + armour);
            helper.assertTrue(Armour.join(List.of(stack(m + "plated_trousers"), stack(m + "leg_wraps"))).is(ModItems.item(m + "leather_leggings")), "no " + m + "legwear");
            helper.assertTrue(Armour.isMedium(stack(m + "rangers_hood")) && Armour.isMedium(stack(m + "soft_boots")), "the hood and boots are medium");
        }
        for (ArmourMetal metal : ArmourMetal.FOR_MAIL) {
            String m = metal.id() + "_";
            helper.assertTrue(Armour.join(List.of(stack(m + "mail_shirt"), stack(m + "mail_sleeves"), stack(m + "mail_gloves"))).is(ModItems.item(m + "chainmail_chestplate")), "no " + m + "mail");
            helper.assertFalse(Armour.isMedium(stack(m + "chainmail_chestplate")), "chainmail is heavy");
            if (SMITHING) {
                for (String pieces : List.of("skull_cap visor", "breastplate pauldrons gauntlets", "cuisses greaves", "sabatons")) {
                    List<ItemStack> parts = java.util.Arrays.stream(pieces.split(" ")).map(piece -> smithed(m + piece)).toList();
                    ItemStack armour = Armour.join(parts);
                    helper.assertTrue(armour.getItem() instanceof ArmorItem && !armour.has(ModComponents.PARTS) && Armour.parts(armour).size() == parts.size(), "expected plain " + m + "armour, got " + armour);
                }
            }
        }
        helper.assertTrue(Armour.join(List.of(stack("iron_mail_sleeves"))).isEmpty(), "sleeves alone aren't armour");
        helper.assertTrue(Armour.piece(new ItemStack(Items.IRON_INGOT)) == null && Armour.parts(new ItemStack(Items.LEATHER_CHESTPLATE)).isEmpty(), "only metal armour has pieces");
        helper.succeed();
    }

    /** Clicks an armour stand like a player would. */
    private static void click(ServerPlayer player, ArmorStand stand, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        CommonHooks.onInteractEntityAt(player, stand, new Vec3(0, 1, 0), InteractionHand.MAIN_HAND);
    }

    @GameTest(template = "empty")
    public static void metalsAndKindsCanBeMixed(GameTestHelper helper) {
        if (SMITHING) {
            ServerPlayer player = player(helper, Items.AIR);
            ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, BASE);
            ItemStack ridged = smithed("steel_breastplate");
            ridged.set(ModComponents.SHAPE, "ridged");
            click(player, stand, ridged.copy());
            click(player, stand, stack("iron_mail_sleeves"));
            click(player, stand, smithed("leather_straps").copyWithCount(3));
            helper.assertTrue(Armour.parts(stand.getItemBySlot(EquipmentSlot.CHEST)).isEmpty() && player.getMainHandItem().getCount() == 3, "it should ask before leaving out the gauntlets");
            player.setShiftKeyDown(true);
            click(player, stand, player.getMainHandItem());
            player.setShiftKeyDown(false);
            ItemStack armour = stand.getItemBySlot(EquipmentSlot.CHEST);
            helper.assertTrue(armour.is(smithed("steel_chestplate").getItem()) && player.getMainHandItem().getCount() == 2, "it should become a steel chestplate, not " + armour);
            helper.assertTrue(Armour.parts(armour).equals(List.of(new Part(Piece.BREASTPLATE, "ridged", ArmourMetal.STEEL), new Part(Piece.PAULDRONS, "mail_sleeves", ArmourMetal.IRON))), "wrong pieces: " + Armour.parts(armour));
            // Half of steel's 7, a quarter of iron's 6, and nothing for the hands.
            helper.assertTrue(attribute(armour, Attributes.ARMOR) == 5, "it should protect for 5, not " + attribute(armour, Attributes.ARMOR));
            helper.assertTrue(armour.getMaxDamage() < smithed("steel_chestplate").getMaxDamage() && armour.getMaxDamage() > new ItemStack(Items.IRON_CHESTPLATE).getMaxDamage(), "it should last between iron and steel, not " + armour.getMaxDamage());
            // Shapes are only looks.
            ItemStack whole = Armour.join(List.of(ridged.copy(), smithed("steel_pauldrons"), smithed("steel_gauntlets")));
            helper.assertTrue(whole.has(ModComponents.PARTS) && !whole.has(DataComponents.MAX_DAMAGE) | whole.getMaxDamage() == smithed("steel_chestplate").getMaxDamage() && attribute(whole, Attributes.ARMOR) == 7, "a shape shouldn't change how strong it is");
            // Copper goes on the stand too, and leather pieces with it.
            click(player, stand, stack("dark_silver_plated_trousers"));
            click(player, stand, smithed("copper_greaves"));
            click(player, stand, smithed("leather_straps"));
            ItemStack legs = stand.getItemBySlot(EquipmentSlot.LEGS);
            helper.assertTrue(legs.is(ModItems.item("dark_silver_leather_leggings")) && !Armour.isMedium(legs) && Armour.share(legs, Kind.PLATE) == 0.4F, "metal greaves make it heavy, got " + legs);
        } else {
            ItemStack armour = craft(helper, stack("iron_brigandine"), stack("copper_bracers"), new ItemStack(Items.LEATHER));
            helper.assertTrue(armour.is(ModItems.item("iron_leather_chestplate")) && Armour.parts(armour).size() == 2, "leather should strap pieces together, got " + armour);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void patternsTeachShapes(GameTestHelper helper) {
        ServerPlayer player = player(helper, ModItems.PATTERNS.get(Pattern.KNIGHTS).get());
        helper.assertTrue(Pattern.shapes(player, Piece.HELMET).equals(List.of("nasal_helm")), "from the start there's only the simple one");
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(Pattern.shapes(player, Piece.HELMET).equals(List.of("nasal_helm", "great_helm", "bascinet")) && player.getMainHandItem().is(ModItems.PATTERNS.get(Pattern.KNIGHTS)), "knights have two helmets, and you keep the pattern");
        helper.assertTrue(Pattern.shapes(player, Piece.PAULDRONS).size() == 1, "there are no shoulders on it");
        // Leather is changed in the crafting grid instead.
        ItemStack pattern = new ItemStack(ModItems.PATTERNS.get(Pattern.LAMELLAR).get());
        ItemStack vest = craft(helper, stack("dark_silver_brigandine"), pattern);
        helper.assertTrue("lamellar".equals(vest.get(ModComponents.SHAPE)) && left(helper, stack("dark_silver_brigandine"), pattern).size() == 1, "the pattern should change it, and still be there");
        helper.assertTrue(ItemStack.isSameItemSameComponents(craft(helper, vest, pattern), stack("dark_silver_brigandine")), "the same pattern changes it back");
        helper.assertTrue(craft(helper, stack("iron_bracers"), pattern).isEmpty() && craft(helper, stack("iron_mail_shirt"), pattern).isEmpty(), "there are no bracers on it, and mail can't be changed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void capesGoOnAnything(GameTestHelper helper) {
        ItemStack red = craft(helper, new ItemStack(ModItems.CAPE.get()), new ItemStack(Items.RED_DYE));
        helper.assertTrue(red.is(ModItems.CAPE) && red.has(DataComponents.DYED_COLOR), "capes can be dyed");
        for (Item item : List.of(Items.IRON_CHESTPLATE, Items.LEATHER_CHESTPLATE, ModItems.item("steel_leather_chestplate"))) {
            ItemStack armour = craft(helper, new ItemStack(item), red);
            helper.assertTrue(armour.is(item) && armour.has(ModComponents.CAPE), "no cape on " + item);
            ItemStack back = craft(helper, armour);
            helper.assertTrue(ItemStack.isSameItemSameComponents(back, red) || back.is(ModItems.CAPE) && back.get(DataComponents.DYED_COLOR).rgb() == red.get(DataComponents.DYED_COLOR).rgb(), "the same cape should come off");
            List<ItemStack> left = left(helper, armour);
            helper.assertTrue(left.size() == 1 && ItemStack.isSameItemSameComponents(left.getFirst(), new ItemStack(item)), "the armour should be left, without a cape");
        }
        helper.assertTrue(craft(helper, new ItemStack(Items.IRON_HELMET), red).isEmpty(), "capes don't go on helmets");
        helper.succeed();
    }

    private static void wear(ServerPlayer player, ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots) {
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }

    @GameTest(template = "empty")
    public static void eachKindIsGoodForSomething(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, BASE);
        var sword = player.damageSources().mobAttack(zombie);
        var arrow = player.damageSources().arrow(new Arrow(EntityType.ARROW, helper.getLevel()), zombie);
        var magic = player.damageSources().indirectMagic(zombie, zombie);
        wear(player, new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS));
        helper.assertTrue(ArmourEvents.protection(player, sword) == 0 && Math.abs(ArmourEvents.protection(player, arrow) - 0.2F) < 0.001F && Math.abs(ArmourEvents.protection(player, magic) - 0.2F) < 0.001F, "plate stops arrows and magic");
        helper.assertTrue(attribute(new ItemStack(Items.IRON_CHESTPLATE), Attributes.MOVEMENT_SPEED) < 0, "plate slows you down a little");
        wear(player, stack("iron_mail_coif"), stack("iron_chainmail_chestplate"), stack("iron_chainmail_leggings"), new ItemStack(Items.IRON_BOOTS));
        helper.assertTrue(Math.abs(ArmourEvents.protection(player, sword) - 0.17F) < 0.001F && ArmourEvents.protection(player, arrow) < 0.04F, "mail stops swords, but it was " + ArmourEvents.protection(player, sword));
        wear(player, stack("iron_rangers_hood"), stack("iron_leather_chestplate"), stack("iron_leather_leggings"), stack("iron_soft_boots"));
        helper.assertTrue(ArmourEvents.protection(player, sword) == 0 && ArmourEvents.protection(player, arrow) == 0, "medium armour has neither");
        helper.assertTrue(attribute(stack("iron_leather_chestplate"), Attributes.MOVEMENT_SPEED) == 0 && attribute(stack("iron_leather_chestplate"), Attributes.ARMOR) < 6, "you move freely in it, but it protects less");
        helper.assertTrue(attribute(stack("dark_silver_leather_chestplate"), Attributes.ARMOR) > attribute(stack("mithril_leather_chestplate"), Attributes.ARMOR), "dark silver is the best in leather");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theNumbersAgree(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, BASE);
        List<List<String>> suits = List.of(List.of("minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots"),
                List.of("iron_mail_coif", "iron_chainmail_chestplate", "iron_leather_leggings", "iron_soft_boots"), List.of("minecraft:netherite_helmet", "minecraft:netherite_chestplate", "netherite_chainmail_leggings", "minecraft:netherite_boots"));
        for (List<String> suit : suits) {
            List<ItemStack> armour = suit.stream().map(ArmourTests::stack).toList();
            wear(player, armour.get(0), armour.get(1), armour.get(2), armour.get(3));
            Numbers total = armour.stream().flatMap(stack -> Armour.parts(stack).stream()).map(Numbers::of).reduce(Numbers.NONE, Numbers::plus);
            double speed = armour.stream().mapToDouble(stack -> attribute(stack, Attributes.MOVEMENT_SPEED)).sum();
            double points = armour.stream().mapToDouble(stack -> attribute(stack, Attributes.ARMOR)).sum();
            helper.assertTrue(Math.abs(total.closeCombat() - ArmourEvents.protection(player, player.damageSources().mobAttack(zombie))) < 0.001
                    && Math.abs(total.arrowsAndMagic() - ArmourEvents.protection(player, player.damageSources().indirectMagic(zombie, zombie))) < 0.001
                    && Math.abs(total.speed() - speed) < 0.001 && Math.abs(total.armour() - points) < 1, "the armour stand shows " + total + ", but it's " + points + " and " + speed + " for " + suit);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void leatherMendsMediumArmour(GameTestHelper helper) {
        ItemStack armour = stack("iron_leather_chestplate");
        armour.setDamageValue(armour.getMaxDamage() - 1);
        ItemStack leather = new ItemStack(Items.LEATHER);
        ItemStack mended = craft(helper, armour, leather);
        helper.assertTrue(mended.getDamageValue() > armour.getMaxDamage() / 2 && mended.getDamageValue() < armour.getMaxDamage() * 0.7, "one should fix a third, it has " + mended.getDamageValue() + " of " + armour.getMaxDamage());
        helper.assertTrue(craft(helper, armour, leather, leather, leather).getDamageValue() == 0 && craft(helper, armour, leather, leather, leather, leather).isEmpty(), "three should fix it, and no more than that is used");
        ItemStack plate = new ItemStack(Items.IRON_CHESTPLATE);
        plate.setDamageValue(100);
        helper.assertTrue(craft(helper, plate, leather).isEmpty(), "metal needs a smith");
        helper.succeed();
    }
}
