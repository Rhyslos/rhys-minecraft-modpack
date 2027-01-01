package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatClientConfig;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Pattern;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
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
            {"sallet netherite", "round_belly netherite", "great netherite", "hourglass netherite", "winged_knees netherite", "ridged netherite", "pointed netherite", ""},
            {"barbute mithril", "ridged netherite", "spiked sinanite", "layered mithril", "plain netherite", "ridged mithril", "layered sinanite", ""},
            {"grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "grand_master steel", "2c3f78"},
            {"rangers_hood rhycorium", "one_shouldered rhycorium", "one_shoulder rhycorium", "bracers rhycorium", "leather_and_plates rhycorium", "leather_wraps rhycorium", "soft_boots rhycorium", "4a6142"},
            {"rangers_hood rhycorium", "lamellar rhycorium", "lamellar rhycorium", "bracers rhycorium", "leather_and_plates rhycorium", "leather_wraps rhycorium", "soft_boots rhycorium", "4a6142"},
            {"rangers_hood rhycorium", "hardened_leather rhycorium", "hardened_leather rhycorium", "hardened_leather rhycorium", "hardened_leather rhycorium", "hardened_leather rhycorium", "soft_boots rhycorium", "4a6142"},
            {"spectacle_helm iron", "brigandine iron", "scale iron", "plain iron", "scale iron", "splinted iron", "round iron", "lined"},
            {"nasal_helm copper", "plain copper", "round copper", "plain copper", "plain copper", "plain copper", "round copper", ""},
            {"mail_coif sinanite", "scale sinanite", "archers_caps sinanite", "clawed sinanite", "scale sinanite", "scale sinanite", "spurred sinanite", ""}};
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
                    String[] pieces = {"rhys_blacksmithing:steel_breastplate", "rhys_combat:iron_mail_sleeves", "rhys_blacksmithing:steel_skull_cap"};
                    for (String piece : pieces) {
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(piece))));
                        net.neoforged.neoforge.common.CommonHooks.onInteractEntityAt(player, stand, new net.minecraft.world.phys.Vec3(0, 1, 0), net.minecraft.world.InteractionHand.MAIN_HAND);
                    }
                });
            }
            case 260 -> {
                Scene.picture("89-hanging-on-the-stand");
                Scene.run("kill @e[type=!player]", "clear @a");
                Scene.server(player -> {
                    int slot = 0;
                    for (String name : ModItems.MADE.keySet()) {
                        if ((name.startsWith("steel_") || name.startsWith("rhycorium_")) && slot < 27) {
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
                    Scene.picture("91-no-list");
                    minecraft.player.getInventory().items.forEach(stack -> com.mojang.logging.LogUtils.getLogger().info("rhys_combat scene: {} {}", stack, stack.getComponentsPatch()));
                    throw new IllegalStateException("The anvil should open");
                }
                Scene.picture("91-list");
                com.mojang.logging.LogUtils.getLogger().info("rhys_combat scene: {} {}", minecraft.screen.getClass(), minecraft.player.getInventory().getItem(4).getComponentsPatch());
                clickRow(minecraft, 5);
                com.mojang.logging.LogUtils.getLogger().info("rhys_combat scene: {}", minecraft.screen);
                nextShape(minecraft);
                com.mojang.logging.LogUtils.getLogger().info("rhys_combat scene: {}", minecraft.screen);
                nextShape(minecraft);
            }
            case 314 -> {
                Scene.picture("91-pick-a-shape");
                com.mojang.logging.LogUtils.getLogger().info("rhys_combat scene: {} {} {}", minecraft.screen, minecraft.player.getInventory().getItem(4), minecraft.player.getOffhandItem());
                nextShape(minecraft);
                nextShape(minecraft);
                nextShape(minecraft);
            }
            case 330 -> {
                Scene.picture("92-another-shape");
                if (ArmourPieces.maker().shapes(minecraft.player, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("rhys_blacksmithing:steel_skull_cap")))).size() != 8) {
                    throw new IllegalStateException("The player's game should know all eight helmets");
                }
                minecraft.setScreen(null);
                Skills.testing = false;
                Scene.run("execute as @a run skills reset");
            }
            case 380 -> {
                SkillScreen.show(Skills.box("armour/a1"));
                minecraft.setScreen(new SkillScreen());
            }
            case 400 -> {
                Scene.picture("93-skill-tree");
                minecraft.stop();
            }
            default -> {
            }
        }
    }
}
