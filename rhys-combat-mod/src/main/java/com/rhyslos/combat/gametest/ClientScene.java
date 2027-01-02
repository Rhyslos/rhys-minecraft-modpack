package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatClientConfig;
import com.rhyslos.combat.archery.ArrowKind;
import com.rhyslos.combat.archery.BowKind;
import com.rhyslos.combat.archery.CrossbowKind;
import com.rhyslos.combat.archery.CombatArrow;
import com.rhyslos.combat.archery.Quiver;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Pattern;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.client.ArcheryClient;
import com.rhyslos.combat.client.FightClient;
import com.rhyslos.combat.fight.Fighter;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.combat.shield.ShieldKind;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.shared.ArmourPieces;
import com.rhyslos.rhylib.skills.SkillScreen;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Shows every set from the mockup, in the game. */
@EventBusSubscriber(modid = Combat.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static final String[][] SETS = {
            {"great_helm steel", "mail_shirt iron", "mail_sleeves iron", "plain steel", "mail_leggings iron", "plain steel", "round steel", ""},
            {"bascinet steel", "ridged steel", "layered steel", "hourglass steel", "winged_knees steel", "ridged steel", "pointed steel", "a03030"},
            {"kettle_hat iron", "plain bronze", "mail_sleeves iron", "mail_gloves iron", "mail_leggings iron", "splinted iron", "round bronze", ""},
            {"sallet black_steel", "round_belly black_steel", "great black_steel", "hourglass black_steel", "winged_knees black_steel", "ridged black_steel", "pointed black_steel", ""},
            {"barbute mithril", "ridged black_steel", "spiked sinanite", "layered mithril", "plain netherite", "ridged mithril", "layered sinanite", ""},
            {"grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "2c3f78"},
            {"rangers_hood dark_silver", "one_shouldered dark_silver", "one_shoulder dark_silver", "bracers dark_silver", "leather_and_plates dark_silver", "leather_wraps dark_silver", "soft_boots dark_silver", "4a6142"},
            {"rangers_hood dark_silver", "lamellar dark_silver", "lamellar dark_silver", "bracers dark_silver", "leather_and_plates dark_silver", "leather_wraps dark_silver", "soft_boots dark_silver", "4a6142"},
            {"rangers_hood dark_silver", "hardened_leather dark_silver", "hardened_leather dark_silver", "hardened_leather dark_silver", "hardened_leather dark_silver", "hardened_leather dark_silver", "soft_boots dark_silver", "4a6142"},
            {"spectacle_helm iron", "brigandine iron", "scale iron", "plain iron", "scale iron", "splinted iron", "round iron", "lined"},
            {"barbute silver", "plain silver", "layered silver", "hourglass silver", "plain silver", "ridged silver", "round silver", ""},
            {"mail_coif sinanite", "scale sinanite", "archers_caps sinanite", "clawed sinanite", "scale sinanite", "scale sinanite", "spurred sinanite", ""}};
    private static final int ROW_OF_HELMETS = 9;
    private static final Piece[] ORDER = {Piece.HELMET, Piece.BREASTPLATE, Piece.PAULDRONS, Piece.GAUNTLETS, Piece.CUISSES, Piece.GREAVES, Piece.BOOTS};

    private ClientScene() {
    }

    private static Part part(String[] set, int index) {
        String[] words = set[index].split(" ");
        return new Part(ORDER[index], words[0], ArmourMetal.valueOf(words[1].toUpperCase(java.util.Locale.ROOT)));
    }

    @SuppressWarnings("unchecked")
    private static void dress(LivingEntity wearer, String[] set) {
        Map<EquipmentSlot, ItemStack> armour = Map.of(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET), EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE), EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS), EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        armour.forEach((slot, stack) -> {
            List<Part> parts = new ArrayList<>();
            for (int i = 0; i < ORDER.length; i++) {
                if (ORDER[i].armour.getSlot() == slot) {
                    parts.add(part(set, i));
                }
            }
            stack.set(ModComponents.PARTS, parts);
            if (set[7].equals("lined")) {
                stack.set((DataComponentType<Unit>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("rhys_survival:lining")), Unit.INSTANCE);
            } else if (!set[7].isEmpty() && slot == EquipmentSlot.CHEST) {
                stack.set(ModComponents.CAPE, Integer.parseInt(set[7], 16));
            }
            wearer.setItemSlot(slot, stack);
        });
    }

    private static void stands(ServerPlayer player, int from, float turn) {
        for (int i = 0; i < 6; i++) {
            ArmorStand stand = new ArmorStand(player.level(), 4.25 - i * 1.5, -60, 4.6);
            stand.setYRot(turn);
            stand.setYBodyRot(turn);
            stand.setShowArms(true);
            dress(stand, SETS[from + i]);
            player.level().addFreshEntity(stand);
        }
    }

    private static void clickRow(Minecraft minecraft, int row) {
        minecraft.screen.mouseClicked(minecraft.screen.width / 2.0 - 100, minecraft.screen.height / 2.0 - 86 + 20 + row * 18 + 8, 0);
    }

    private static void nextShape(Minecraft minecraft) {
        minecraft.screen.mouseClicked(minecraft.screen.width / 2.0 + 122 - 13, minecraft.screen.height / 2.0 - 86 + 34, 0);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        int time = Scene.tick(Combat.MOD_ID);
        Minecraft minecraft = Minecraft.getInstance();
        String b = " rhys_blacksmithing:";
        switch (time) {
            case 40 -> {
                Scene.prepare();
                Scene.run("tp @a 0.5 -60 0 0 8");
                Scene.server(player -> stands(player, 0, 180));
                minecraft.options.hideGui = true;
            }
            case 80 -> {
                Scene.picture("80-knights");
                Scene.run("kill @e[type=armor_stand]");
                Scene.server(player -> stands(player, 6, 180));
            }
            case 100 -> {
                Scene.picture("81-rangers");
                Scene.run("kill @e[type=armor_stand]");
                Scene.server(player -> stands(player, 5, 0));
            }
            case 120 -> {
                Scene.picture("82-from-behind");
                Scene.run("kill @e[type=armor_stand]", "tp @a 0.5 -60 0 0 0");
                Scene.server(player -> dress(player, SETS[1]));
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 140 -> {
                Scene.picture("83-player-cape");
                minecraft.options.keyUp.setDown(true);
                minecraft.options.keySprint.setDown(true);
            }
            case 156 -> {
                Scene.picture("84-player-running");
                minecraft.options.keyUp.setDown(false);
                minecraft.options.keySprint.setDown(false);
                Scene.server(player -> dress(player, SETS[6]));
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 180 -> {
                Scene.picture("85-player-ranger");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
                Scene.server(player -> dress(player, SETS[1]));
            }
            case 200 -> {
                Scene.picture("86-own-hand");
                minecraft.options.hideGui = true;
                Scene.run("tp @a 0.5 -60 0 0 8");
                Scene.server(player -> {
                    EntityType<?>[] types = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.PIGLIN, EntityType.WITHER_SKELETON};
                    for (int i = 0; i < types.length; i++) {
                        Mob mob = (Mob) types[i].create(player.serverLevel());
                        mob.moveTo(3.2 - i * 1.8, -60, 4, 180, 0);
                        mob.setYBodyRot(180);
                        mob.setNoAi(true);
                        dress(mob, SETS[new int[]{2, 0, 7, 3}[i]]);
                        player.level().addFreshEntity(mob);
                    }
                });
            }
            case 220 -> {
                Scene.picture("87-monsters");
                Scene.run("kill @e[type=!player]");
                CombatClientConfig.NEW_ARMOUR.set(false);
                Scene.server(player -> stands(player, 6, 180));
            }
            case 240 -> {
                Scene.picture("88-old-look");
                CombatClientConfig.NEW_ARMOUR.set(true);
                Scene.run("kill @e[type=!player]", "clear @a");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    ArmorStand stand = new ArmorStand(player.level(), 0.5, -60, 2.6);
                    stand.setYRot(180);
                    stand.setYBodyRot(180);
                    player.level().addFreshEntity(stand);
                    String[] pieces = {"rhys_blacksmithing:black_steel_breastplate", "rhys_combat:iron_mail_sleeves", "rhys_blacksmithing:steel_skull_cap", "rhys_combat:dark_silver_plated_trousers", "rhys_blacksmithing:mithril_greaves", "rhys_combat:dark_silver_soft_boots"};
                    for (String piece : pieces) {
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(piece))));
                        net.neoforged.neoforge.common.CommonHooks.onInteractEntityAt(player, stand, new net.minecraft.world.phys.Vec3(0, 1, 0), net.minecraft.world.InteractionHand.MAIN_HAND);
                    }
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:black_steel_gauntlets"))));
                });
            }
            case 260 -> {
                Scene.picture("89-hanging-on-the-stand");
                Scene.run("kill @e[type=!player]", "clear @a");
                Scene.server(player -> {
                    int slot = 0;
                    for (String name : ModItems.MADE.keySet()) {
                        if ((name.startsWith("steel_") || name.startsWith("dark_silver_")) && slot < 27) {
                            player.getInventory().setItem(9 + slot++, new ItemStack(ModItems.item(name)));
                        }
                    }
                    int hotbar = 0;
                    for (Pattern pattern : Pattern.values()) {
                        player.getInventory().setItem(hotbar++, new ItemStack(ModItems.PATTERNS.get(pattern).get()));
                    }
                    player.getInventory().setItem(8, new ItemStack(ModItems.CAPE.get()));
                    dress(player, SETS[5]);
                });
            }
            case 275 -> minecraft.setScreen(new InventoryScreen(minecraft.player));
            case 285 -> {
                Scene.picture("90-inventory");
                minecraft.setScreen(null);
                Scene.run("clear @a", "setblock 0 -60 2 anvil[facing=east]", "tp @a 0.5 -60 1.5 0 32", "item replace entity @a weapon.offhand with" + b + "tongs", "item replace entity @a hotbar.4 with" + b + "steel_ingot[rhys_blacksmithing:hot=100000L] 20");
                Scene.server(player -> {
                    for (Pattern pattern : Pattern.values()) {
                        pattern.study(player);
                    }
                });
            }
            case 300 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 310 -> {
                if (minecraft.screen == null) {
                }
                nextShape(minecraft);
                nextShape(minecraft);
            }
            case 314 -> {
                Scene.picture("91-pick-a-shape");
                nextShape(minecraft);
                nextShape(minecraft);
                nextShape(minecraft);
            }
            case 330 -> {
                Scene.picture("92-another-shape");
                if (ArmourPieces.maker().shapes(minecraft.player, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:steel_skull_cap")))).size() != 8) {
                    throw new IllegalStateException("The player's game should know all eight helmets");
                }
                // The line that's already picked. Clicking it again starts.
                for (int i = 0; i < ROW_OF_HELMETS - 7; i++) {
                    minecraft.screen.mouseScrolled(minecraft.screen.width / 2.0, minecraft.screen.height / 2.0, 0, -1);
                }
                clickRow(minecraft, 7);
            }
            case 350 -> {
                Scene.server(player -> {
                    String all = player.serverLevel().getEntities(player, player.getBoundingBox().inflate(4)).stream().map(entity -> entity.saveWithoutId(new net.minecraft.nbt.CompoundTag()).toString()).reduce("", String::concat);
                    if (!all.contains("bascinet")) {
                        throw new IllegalStateException("The shape that was picked should be on the anvil: " + all);
                    }
                });
                Skills.testing = false;
                Scene.run("execute as @a run skills reset");
            }
            case 395 -> {
                SkillScreen.show(Skills.box("armour/a1"));
                minecraft.setScreen(new SkillScreen());
            }
            case 415 -> {
                Scene.picture("93-skill-tree");
                minecraft.setScreen(null);
                Skills.testing = true;
                Scene.run("clear @a", "kill @e[type=!player]", "setblock 0 -60 2 air", "tp @a 0.5 -60 0 0 0");
                Scene.server(player -> {
                    dress(player, SETS[7]);
                    ItemStack quiver = new ItemStack(ModItems.LARGE_QUIVER.get());
                    for (ArrowKind kind : ArrowKind.ARROWS) {
                        Quiver.add(quiver, new ItemStack(ModItems.ARROWS.get(kind).get(), 12), 64);
                    }
                    Quiver.wear(player, quiver);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BOWS.get(BowKind.WARBOW).get()));
                });
            }
            case 430 -> minecraft.options.keyUse.setDown(true);
            case 474 -> {
                Scene.picture("94-warbow-drawn");
                minecraft.options.hideGui = true;
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 480 -> {
                Scene.picture("95-archer-in-front");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 486 -> {
                Scene.picture("96-archer-from-behind");
                minecraft.options.keyUse.setDown(false);
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
            }
            case 500 -> {
                Scene.server(player -> {
                    if (Quiver.count(Quiver.worn(player)) != 35) {
                        throw new IllegalStateException("An arrow from the quiver should have been shot, and there are " + Quiver.count(Quiver.worn(player)));
                    }
                });
                KeyMapping.click(ArcheryClient.SWITCH.getKey());
            }
            case 512 -> {
                Scene.server(player -> {
                    if (!Quiver.selected(Quiver.worn(player)).is(ModItems.ARROWS.get(ArrowKind.BODKIN).get())) {
                        throw new IllegalStateException("The key should switch arrows");
                    }
                    int slot = 9;
                    for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
                        if (id.getNamespace().equals(Combat.MOD_ID) && slot < 36 && id.getPath().matches(".*(bow|arrow|arrowhead|quiver|fletching|shaft|sinew|silk_string|sinew_string|grip)")) {
                            player.getInventory().setItem(slot++, new ItemStack(BuiltInRegistries.ITEM.get(id)));
                        }
                    }
                });
            }
            case 518 -> minecraft.setScreen(new InventoryScreen(minecraft.player));
            case 528 -> {
                Scene.picture("97-archery-inventory");
                minecraft.setScreen(null);
                minecraft.options.hideGui = true;
                Scene.run("clear @a", "tp @a 0.5 -60 0 0 8");
                Scene.server(player -> {
                    Quiver.wear(player, ItemStack.EMPTY);
                    for (BowKind kind : BowKind.values()) {
                        ArmorStand stand = new ArmorStand(player.level(), 3.5 - kind.ordinal() * 1.5, -60, 3.6);
                        stand.setYRot(140);
                        stand.setYBodyRot(140);
                        stand.setShowArms(true);
                        stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BOWS.get(kind).get()));
                        player.level().addFreshEntity(stand);
                    }
                    for (ArrowKind kind : ArrowKind.ARROWS) {
                        CombatArrow arrow = new CombatArrow(player.level(), 2 - kind.ordinal() * 1.5, -57.2, 4, new ItemStack(ModItems.ARROWS.get(kind).get()), kind, false);
                        arrow.setNoGravity(true);
                        arrow.setYRot(70);
                        player.level().addFreshEntity(arrow);
                    }
                });
            }
            case 548 -> {
                Scene.picture("98-all-bows-and-arrows");
                minecraft.options.hideGui = false;
                Scene.run("kill @e[type=!player]", "clear @a", "tp @a 0.5 -60 0 0 6", "effect give @a minecraft:resistance 1000 4 true");
                Scene.server(player -> {
                    dress(player, SETS[1]);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SWORDS.get(ArmourMetal.STEEL).get()));
                });
            }
            case 575 -> {
                Scene.picture("99-sword-ready");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 583 -> Scene.picture("99b-cut-winding-up");
            case 586 -> {
                Scene.picture("99c-cut-hits");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 600 -> Scene.picture("99d-second-cut");
            case 640 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                minecraft.options.hideGui = true;
            }
            case 650 -> {
                Scene.picture("100-guard-in-front");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 657 -> Scene.picture("101-front-winding-up");
            case 661 -> Scene.picture("101b-front-hit");
            case 664 -> Scene.picture("101c-front-follow");
            case 700 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                minecraft.options.keyAttack.setDown(true);
            }
            case 715 -> Scene.picture("102-heavy-from-behind");
            case 720 -> {
                Scene.picture("102b-heavy-hit");
                minecraft.options.keyAttack.setDown(false);
            }
            case 750 -> minecraft.options.keyUse.setDown(true);
            case 760 -> {
                Scene.picture("103-block-from-behind");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
            }
            case 765 -> {
                Scene.picture("103b-block");
                minecraft.options.keyUse.setDown(false);
                Scene.run("gamemode survival @a", "difficulty normal");
                Scene.server(player -> {
                    for (int i = 0; i < 2; i++) {
                        Skeleton skeleton = EntityType.SKELETON.create(player.serverLevel());
                        skeleton.moveTo(-1.5 + i * 4, -60, 7, 180, 0);
                        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i == 0 ? ModItems.SWORDS.get(ArmourMetal.BRONZE).get() : ModItems.BOWS.get(BowKind.CRUDE).get()));
                        // So the sun doesn't burn it.
                        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                        player.level().addFreshEntity(skeleton);
                        skeleton.setTarget(player);
                    }
                });
            }
            case 790 -> Scene.picture("104-skeletons-come");
            case 805 -> Scene.picture("104b");
            case 815 -> Scene.picture("104c");
            case 825 -> Scene.picture("104d");
            case 835 -> {
                Scene.picture("104e");
                Scene.server(player -> {
                    if (Fighter.of(player).stamina < Fighter.FULL / 2) {
                        throw new IllegalStateException("The stamina should be back, and it's " + Fighter.of(player).stamina);
                    }
                });
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 845 -> Scene.picture("105-fight-from-behind");
            case 855 -> {
                Scene.picture("105b");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                Scene.run("kill @e[type=!player]", "tp @a 0.5 -60 0 0 6");
                Scene.server(player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BATTLE_AXES.get(ArmourMetal.BLACK_STEEL).get())));
            }
            case 875 -> {
                Scene.picture("106-axe-ready");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 887 -> Scene.picture("106b-axe-hits");
            case 920 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                minecraft.options.hideGui = true;
            }
            case 930 -> {
                Scene.picture("107-axe-in-front");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 942 -> Scene.picture("107b-axe-hit");
            case 970 -> {
                // A pig behind tall grass, and a normal sword.
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
                Scene.run("tp @a 0.5 -60 0.5 0 35", "setblock 0 -60 1 short_grass", "setblock 0 -60 2 short_grass", "summon pig 0.5 -60 2.4 {NoAI:1b}", "item replace entity @a weapon.mainhand with minecraft:iron_sword");
            }
            case 1000 -> {
                Scene.picture("108-pig-in-the-grass");
                if (!(minecraft.hitResult instanceof BlockHitResult hit) || minecraft.level.getBlockState(hit.getBlockPos()).isAir()) {
                    throw new IllegalStateException("The grass should be in the way");
                }
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1011 -> Scene.server(player -> {
                var pigs = player.serverLevel().getEntities(EntityType.PIG, pig -> pig.getHealth() < pig.getMaxHealth());
                if (pigs.size() != 1) {
                    throw new IllegalStateException("The sword should go through the grass and hit the pig");
                }
            });
            case 1012 -> {
                Scene.run("tp @e[type=!player] 0 -60 90", "setblock 0 -60 1 air", "setblock 0 -60 2 air", "tp @a 0.5 -60 0 0 6");
                Scene.server(player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPEARS.get(ArmourMetal.STEEL).get())));
            }
            case 1030 -> {
                Scene.picture("109-spear-ready");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1039 -> Scene.picture("109b-thrust");
            case 1060 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                minecraft.options.hideGui = true;
            }
            case 1070 -> {
                Scene.picture("110-spear-in-front");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1079 -> Scene.picture("110b-thrust-in-front");
            case 1100 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                Scene.run("summon horse 0.5 -60 1 {Tame:1b,SaddleItem:{id:\"minecraft:saddle\",count:1}}");
                Scene.server(player -> player.serverLevel().getEntities(EntityType.HORSE, horse -> true).forEach(horse -> player.startRiding(horse, true)));
            }
            case 1115 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1119 -> Scene.picture("111-riding-with-a-spear");
            case 1123 -> Scene.picture("111b-thrust-from-a-horse");
            case 1135 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
                minecraft.options.keyUp.setDown(true);
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1143 -> Scene.picture("112-through-your-eyes");
            case 1150 -> {
                minecraft.options.keyUp.setDown(false);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                Scene.server(player -> player.stopRiding());
                Scene.run("tp @e[type=!player] 0 -60 90", "tp @a 0.5 -60 0 0 6");
            }
            case 1170 -> {
                Scene.picture("113-spear-stance");
                minecraft.options.keyAttack.setDown(true);
            }
            case 1181 -> Scene.picture("113b-spinning");
            case 1184 -> Scene.picture("113c-spinning");
            case 1187 -> {
                Scene.picture("113d-spin-hits");
                minecraft.options.keyAttack.setDown(false);
            }
            case 1192 -> Scene.picture("113e-after-the-spin");
            case 1200 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                });
            }
            case 1220 -> {
                Scene.picture("114-sword-and-shield");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1226 -> Scene.picture("114b-cut");
            case 1229 -> {
                Scene.picture("114c-after");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1235 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1242 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1254 -> Scene.picture("114e-punch");
            case 1264 -> minecraft.options.keyUse.setDown(true);
            case 1272 -> {
                Scene.picture("114d-block");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 1276 -> {
                Scene.picture("115-block-first-person");
                minecraft.options.keyUse.setDown(false);
            }
            case 1288 -> {
                Scene.picture("115b-first-person");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1295 -> Scene.picture("115c-cut");
            case 1310 -> Scene.server(player -> player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH)));
            case 1325 -> {
                Scene.picture("116-sword-and-torch");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 1330 -> {
                Scene.picture("116b-sword-and-torch");
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                // A normal sword still cuts grass.
                Scene.run("tp @a 0.5 -60 0.5 0 35", "setblock 0 -60 1 short_grass");
            }
            case 1345 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1355 -> {
                if (!minecraft.level.getBlockState(new net.minecraft.core.BlockPos(0, -60, 1)).isAir()) {
                    throw new IllegalStateException("A normal sword should cut grass when there's nobody around");
                }
                Scene.run("tp @a 0.5 -60 0 0 -6");
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPEARS.get(ArmourMetal.STEEL).get()));
                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                });
            }
            case 1375 -> KeyMapping.click(FightClient.THROW.getKey());
            case 1384 -> Scene.picture("117-throwing");
            case 1388 -> Scene.picture("117b-spear-in-the-air");
            case 1395 -> Scene.run("tp @a 0.5 -60 0 0 8", "summon rhys_combat:thrown_spear 0.5 -58 3 {item:{id:\"rhys_combat:steel_spear\",count:1},Motion:[0.0,-0.5,0.3]}");
            case 1420 -> {
                Scene.picture("118-spear-in-the-ground");
                Scene.server(player -> {
                    if (player.getMainHandItem().getItem() == ModItems.SPEARS.get(ArmourMetal.STEEL).get()) {
                        throw new IllegalStateException("The spear should have been thrown");
                    }
                    Skeleton skeleton = EntityType.SKELETON.create(player.serverLevel());
                    skeleton.moveTo(0.5, -60, 6, 180, 0);
                    skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                    skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.level().addFreshEntity(skeleton);
                    skeleton.setTarget(player);
                });
            }
            case 1440 -> Scene.picture("119-skeleton-with-a-shield");
            case 1455 -> Scene.picture("119b");
            case 1470 -> Scene.picture("119c");
            case 1480 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                Scene.run("tp @e[type=!player] 300 -60 0", "clear @a", "tp @a 0.5 -60 0 0 6", "effect give @a minecraft:resistance 1000 4 true");
                Scene.server(player -> {
                    dress(player, SETS[6]);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.STEEL).get()));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.STEEL).get()));
                });
            }
            case 1500 -> {
                Scene.picture("120-daggers");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1506 -> {
                Scene.picture("120b-slash");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1513 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1518 -> Scene.picture("120c-both");
            case 1540 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            case 1545 -> {
                Scene.picture("121-daggers-first-person");
                KeyMapping.click(FightClient.DODGE.getKey());
            }
            case 1553 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1559 -> {
                Scene.picture("121b-dash");
                if (Fighter.of(minecraft.player).move() != com.rhyslos.combat.fight.Move.DASH) {
                    throw new IllegalStateException("It should dash after a dodge, and not " + Fighter.of(minecraft.player).move());
                }
            }
            case 1580 -> {
                minecraft.options.hideGui = true;
                Scene.run("clear @a", "tp @a 0.5 -60 0 0 8");
                Scene.server(player -> {
                    for (ShieldKind kind : ShieldKind.values()) {
                        Skeleton skeleton = EntityType.SKELETON.create(player.serverLevel());
                        skeleton.moveTo(2.5 - kind.ordinal() * 2, -60, 3.4, 160, 0);
                        skeleton.setYBodyRot(160);
                        skeleton.setYHeadRot(160);
                        skeleton.setNoAi(true);
                        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                        skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SHIELDS.get(kind).get()));
                        player.level().addFreshEntity(skeleton);
                        player.getInventory().setItem(9 + kind.ordinal(), new ItemStack(ModItems.SHIELDS.get(kind).get()));
                    }
                    player.getInventory().setItem(13, new ItemStack(Items.SHIELD));
                    player.getInventory().setItem(14, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.STEEL).get()));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SHIELDS.get(ShieldKind.ROUND).get()));
                });
            }
            case 1600 -> Scene.picture("122-three-shields");
            case 1605 -> minecraft.setScreen(new InventoryScreen(minecraft.player));
            case 1615 -> {
                Scene.picture("122b-in-the-inventory");
                minecraft.setScreen(null);
                minecraft.options.hideGui = false;
                Scene.run("tp @e[type=!player] 300 -60 0");
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SHIELDS.get(ShieldKind.TOWER).get()));
                });
            }
            case 1630 -> minecraft.options.keyUse.setDown(true);
            case 1640 -> {
                Scene.picture("123-tower-shield");
                Scene.server(player -> player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SHIELDS.get(ShieldKind.ROUND).get())));
            }
            case 1655 -> {
                Scene.picture("123b-round-shield");
                minecraft.options.keyUse.setDown(false);
                Scene.server(player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            }
            case 1670 -> Scene.picture("123c-without-a-sword");
            case 1680 -> {
                Scene.run("clear @a");
                Scene.server(player -> {
                    int slot = 9;
                    for (CrossbowKind kind : CrossbowKind.values()) {
                        player.getInventory().setItem(slot++, new ItemStack(ModItems.CROSSBOWS.get(kind).get()));
                    }
                    for (var bolt : ModItems.BOLTS.values()) {
                        player.getInventory().setItem(slot++, new ItemStack(bolt.get(), 8));
                    }
                    player.getInventory().setItem(slot++, new ItemStack(ModItems.BOLT_SHAFT.get()));
                    player.getInventory().setItem(slot++, new ItemStack(ModItems.BOLT_FLETCHING.get()));
                    player.getInventory().setItem(slot, new ItemStack(ModItems.IRON_TRIGGER.get()));
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CROSSBOWS.get(CrossbowKind.HAND).get()));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SHIELDS.get(ShieldKind.ROUND).get()));
                });
            }
            case 1690 -> minecraft.setScreen(new InventoryScreen(minecraft.player));
            case 1700 -> {
                Scene.picture("124-crossbows");
                minecraft.setScreen(null);
                minecraft.options.keyUse.setDown(true);
            }
            case 1716 -> Scene.picture("124b-loading");
            case 1730 -> minecraft.options.keyUse.setDown(false);
            case 1740 -> {
                Scene.picture("124c-loaded");
                if (!net.minecraft.world.item.CrossbowItem.isCharged(minecraft.player.getMainHandItem())) {
                    throw new IllegalStateException("The crossbow should be loaded");
                }
                KeyMapping.click(minecraft.options.keyUse.getKey());
            }
            case 1746 -> Scene.picture("124d-bolt");
            case 1755 -> {
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8", "effect give @a minecraft:resistance 1000 4 true");
                minecraft.options.hideGui = true;
                Scene.server(player -> {
                    Skeleton skeleton = EntityType.SKELETON.create(player.serverLevel());
                    skeleton.moveTo(0.5, -60, 2.5, 180, 0);
                    skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.BRONZE).get()));
                    skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.BRONZE).get()));
                    player.level().addFreshEntity(skeleton);
                    skeleton.setTarget(player);
                });
            }
            case 1762, 1770, 1778, 1786, 1794, 1802, 1810, 1818, 1826, 1834, 1842, 1850 -> Scene.picture("125-dagger-skeleton-" + ticks);
            case 1855 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
                });
            }
            case 1875 -> {
                Scene.picture("126-dual-swords");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1882 -> Scene.picture("126-dual-swords-first");
            case 1885, 1895 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1892 -> Scene.picture("126-dual-swords-second");
            case 1904 -> Scene.picture("126-dual-swords-third");
            case 1917 -> minecraft.options.keyUse.setDown(true);
            case 1925 -> {
                Scene.picture("126-dual-swords-block");
                minecraft.options.keyUse.setDown(false);
            }
            case 1930 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
                });
            }
            case 1950 -> {
                Scene.picture("127-dual-first-person");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 1957 -> Scene.picture("127-dual-first-person-first");
            case 1960, 1970 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 1967 -> Scene.picture("127-dual-first-person-second");
            case 1979 -> Scene.picture("127-dual-first-person-third");
            case 1992 -> minecraft.options.keyUse.setDown(true);
            case 2000 -> {
                Scene.picture("127-dual-first-person-block");
                minecraft.options.keyUse.setDown(false);
            }
            case 2005 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
                });
            }
            case 2025 -> {
                Scene.picture("128-left-hand");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 2032 -> Scene.picture("128-left-hand-first");
            case 2035, 2045 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 2042 -> Scene.picture("128-left-hand-second");
            case 2054 -> Scene.picture("128-left-hand-third");
            case 2080 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DAGGERS.get(ArmourMetal.STEEL).get()));
                });
            }
            case 2100 -> {
                Scene.picture("129-left-hand-first-person");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 2107 -> Scene.picture("129-left-hand-first-person-first");
            case 2110, 2120 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 2117 -> Scene.picture("129-left-hand-first-person-second");
            case 2129 -> Scene.picture("129-left-hand-first-person-third");
            case 2142 -> minecraft.options.keyUse.setDown(true);
            case 2150 -> {
                Scene.picture("129-left-hand-first-person-block");
                minecraft.options.keyUse.setDown(false);
            }
            case 2155 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                Scene.run("clear @a", "tp @e[type=!player] 300 -60 0", "tp @a 0.5 -60 0 0 8");
                minecraft.options.hideGui = false;
                Scene.server(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                });
            }
            case 2175 -> {
                Scene.picture("130-fist");
                KeyMapping.click(minecraft.options.keyAttack.getKey());
            }
            case 2182 -> Scene.picture("130-fist-first");
            case 2185, 2195 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 2192 -> Scene.picture("130-fist-second");
            case 2204 -> Scene.picture("130-fist-third");
            case 2230 -> minecraft.stop();
            default -> {
            }
        }
    }
}
