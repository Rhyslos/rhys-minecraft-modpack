package com.rhyslos.blacksmithing.gametest;

import com.rhyslos.blacksmithing.smithing.ArmourStands;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.rhylib.RhylibClientConfig;
import com.rhyslos.blacksmithing.client.AnvilScreen;
import com.rhyslos.blacksmithing.client.Hammering;
import com.rhyslos.blacksmithing.client.WorkpieceRenderer;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.blacksmithing.smithing.Work;
import com.rhyslos.blacksmithing.smithing.WorkpieceEntity;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.skills.SkillScreen;
import com.rhyslos.rhylib.wiki.WikiBook;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;

/** Pictures of the smithy. */
@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static boolean hammering;
    private static int sinceHit;
    private static int lastHits;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        String m = " rhys_blacksmithing:";
        switch (Scene.tick(Blacksmithing.MOD_ID)) {
            case 40 -> {
                Scene.prepare();
                // The scene only has time for half of the hits.
                BlacksmithingConfig.HITS_MULTIPLIER.set(0.5);
                Scene.run("setblock 3 -60 4" + m + "crude_furnace[facing=north,lit=true]", "setblock 2 -60 4" + m + "flat_stone_anvil", "setblock 0 -60 4" + m + "brick_forge[facing=north]", "setblock 1 -60 4" + m + "bellows",
                        "setblock -2 -60 4" + m + "foundry[facing=north,lit=true]", "setblock -2 -59 4" + m + "hearth", "setblock 0 -59 4" + m + "hearth", "setblock -1 -60 4" + m + "crucible[lit=true]", "setblock -3 -60 4" + m + "bellows",
                        "setblock 3 -60 6" + m + "tin_ore", "setblock 2 -60 6" + m + "deepslate_mithril_ore", "setblock 1 -60 6" + m + "bronze_block", "setblock 0 -60 6" + m + "steel_block", "setblock -1 -60 6" + m + "mithril_block",
                        "item replace entity @a armor.head with" + m + "bronze_helmet", "item replace entity @a armor.chest with" + m + "mithril_chestplate", "give @a" + m + "steel_pickaxe", "give @a" + m + "bronze_axe", "give @a" + m + "mithril_sword",
                        "give @a" + m + "copper_pickaxe_head");
            }
            case 90 -> Scene.picture("20-smithy");
            case 91 -> {
                Scene.run("clear @a", "setblock 0 -60 2 anvil[facing=east]", "setblock 1 -60 2" + m + "quenching_tub[water=true]", "tp @a 0.5 -60 1.5 0 32", "summon armor_stand 2.9 -60 0.4 {Invisible:1b,NoGravity:1b,Rotation:[62f,14f]}");
                Scene.server(player -> {
                    player.getInventory().setItem(0, new ItemStack(ModItems.SMITHING_HAMMER.get()));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TONGS.get()));
                    player.getInventory().setItem(5, Hot.heat(new ItemStack(ModItems.STEEL_INGOT.get(), 9), player.level()));
                    player.getInventory().setItem(6, new ItemStack(Items.STICK, 4));
                });
                minecraft.player.getInventory().selected = 0;
            }
            case 108 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 116 -> {
                if (!(minecraft.screen instanceof AnvilScreen screen) || !screen.pick(BuiltInRegistries.ITEM.get(Blacksmithing.id("steel_pickaxe")).getDefaultInstance())) {
                    throw new IllegalStateException("Right-clicking an anvil with hot metal should open the list, not " + minecraft.screen);
                }
            }
            case 120 -> {
                Scene.picture("21-pick-from-the-list");
                ((AnvilScreen) minecraft.screen).pick(BuiltInRegistries.ITEM.get(Blacksmithing.id("steel_breastplate")).getDefaultInstance());
            }
            case 122 -> {
                Scene.picture("21-breastplate");
                ((AnvilScreen) minecraft.screen).pick(BuiltInRegistries.ITEM.get(Blacksmithing.id("steel_pickaxe")).getDefaultInstance());
                ((AnvilScreen) minecraft.screen).make();
            }
            case 130 -> {
                if (piece(minecraft) == null) {
                    throw new IllegalStateException("The metal isn't on the anvil");
                }
                hammering = true;
            }
            case 440 -> {
                hammering = false;
                if (!piece(minecraft).work().isDone() || Hammering.lastScore < 0.8F) {
                    throw new IllegalStateException("Five good hits should be enough, but it's " + piece(minecraft).work() + ", last hit " + Hammering.lastScore);
                }
                Scene.picture("27-finished-shape");
                KeyMapping.click(minecraft.options.keyUse.getKey());
            }
            case 450 -> {
                Scene.picture("28-in-the-tongs");
                Scene.run("tp @a 1.5 -60 1.3 0 45");
            }
            case 460 -> minecraft.options.keyUse.setDown(true);
            case 475, 510, 550 -> Scene.picture("29-cooling-" + (Scene.time() - 460) / 20);
            case 570 -> minecraft.options.keyUse.setDown(false);
            case 575 -> {
                ItemStack made = minecraft.player.getInventory().items.stream().filter(stack -> stack.is(BuiltInRegistries.ITEM.get(Blacksmithing.id("steel_pickaxe")))).findFirst().orElse(ItemStack.EMPTY);
                if (made.isEmpty() || Hot.isHot(made) || Quality.of(made).ordinal() < Quality.FINE.ordinal()) {
                    throw new IllegalStateException("Expected a cold and good steel pickaxe, not " + made + " " + Quality.of(made));
                }
            }
            case 580 -> {
                // Every shape and temperature next to each other, from the side.
                Scene.run("clear @a", "setblock 1 -60 2 air", "tp @a 2.5 -58.6 0.6 0 38", "fill 0 -60 2 4 -60 2 anvil[facing=east]", "fill 0 -60 3 4 -60 3 anvil[facing=east]", "gamemode spectator @a", "kill @e[type=rhys_blacksmithing:workpiece]");
            }
            case 585 -> Scene.server(player -> {
                String[] made = {"sword", "axe", "breastplate", "pauldrons", "gauntlets"};
                for (int i = 0; i < 10; i++) {
                    Metal metal = i < 5 ? Metal.BRONZE : Metal.MITHRIL;
                    String name = metal.id() + "_" + made[i % 5];
                    Forging.Choice choice = Forging.choices(player, metal).stream().filter(found -> found.made().is(BuiltInRegistries.ITEM.get(Blacksmithing.id(name)))).findFirst().orElseThrow();
                    ItemStack piece = Work.start(choice.made(), choice.look(), metal, 5, false, new Hot(player.level().getGameTime() + Hot.life(metal) * (5 - i % 5) / 5 + 10));
                    for (int hit = 0; hit < (i < 5 ? 5 - i : 5); hit++) {
                        piece.set(ModComponents.WORK, piece.get(ModComponents.WORK).hit(1));
                    }
                    WorkpieceEntity.place(player, new BlockPos(4 - i % 5, -60, i < 5 ? 2 : 3), piece);
                }
            });
            case 600 -> {
                minecraft.options.hideGui = true;
                Scene.picture("30-shapes");
            }
            case 610 -> {
                minecraft.options.hideGui = false;
                Scene.run("gamemode survival @a", "kill @e[type=rhys_blacksmithing:workpiece]", "fill 0 -60 2 4 -60 3 air", "kill @e[type=item]", "tp @a 0.5 -60 2.0 0 25", "data merge block 0 -60 4 {Items:[{Slot:0b,id:\"rhys_blacksmithing:raw_iron_nugget\",count:9},{Slot:4b,id:\"coal\",count:5}]}");
            }
            case 625 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 635 -> Scene.picture("31-forge-needs-bellows");
            case 670 -> {
                minecraft.player.closeContainer();
                Scene.run("clear @a", "tp @a 0.5 -60 0.5 0 18", "fill -5 -60 2 5 -58 7 air", "setblock 3 -60 5" + m + "rhycorium_ore", "setblock 2 -60 5" + m + "deepslate_rhycorium_ore", "setblock 1 -60 5" + m + "rhycorium_block",
                        "setblock -1 -60 5" + m + "deepslate_sinanite_ore", "setblock -2 -60 5" + m + "sinanite_block", "summon armor_stand -3.5 -60 4.5 {Rotation:[180f,0f],ArmorItems:[{id:\"rhys_blacksmithing:sinanite_boots\"},{id:\"rhys_blacksmithing:sinanite_leggings\"},{id:\"rhys_blacksmithing:sinanite_chestplate\"},{id:\"rhys_blacksmithing:sinanite_helmet\"}]}",
                        "give @a" + m + "sinanite_pickaxe", "give @a" + m + "sinanite_sword", "give @a" + m + "sinanite_ingot", "give @a" + m + "raw_sinanite_nugget", "give @a" + m + "rhycorium 12", "give @a" + m + "explosive_arrowhead 4", "give @a" + m + "explosive_arrow 16", "give @a" + m + "rhycorium_briquette 3", "give @a" + m + "blazing_rhycorium 2");
            }
            case 700 -> {
                Scene.picture("33-new-ores");
                Scene.run("fill -5 -60 2 5 -58 7 air", "kill @e[type=armor_stand]", "kill @e[type=item]", "summon husk 0.5 -60 6.5 {NoAI:1b,Rotation:[180f,0f]}", "summon husk 2.5 -60 6.5 {NoAI:1b,Rotation:[180f,0f]}");
            }
            case 720 -> {
                Scene.run("summon rhys_blacksmithing:explosive_arrow 1.2 -58.8 3 {NoGravity:1b,Motion:[0.0,0.0,0.02],Rotation:[0f,0f]}");
            }
            case 724 -> {
                Scene.picture("34-arrow-in-flight");
                Scene.run("kill @e[type=rhys_blacksmithing:explosive_arrow]", "summon rhys_blacksmithing:explosive_arrow 0.5 -58.8 3 {Motion:[0.0,0.0,1.5]}");
            }
            case 732 -> Scene.picture("35-explosion");
            case 750 -> {
                Scene.picture("36-burning");
                Scene.run("clear @a", "kill @e[type=!player]", "fill -5 -60 2 5 -58 7 air", "tp @a 0.5 -60 0.5 0 12");
                String[] metals = {"copper", "bronze", "steel", "mithril", "sinanite"};
                for (int i = 0; i < metals.length; i++) {
                    String id = "{id:\"rhys_blacksmithing:" + metals[i] + "_";
                    Scene.run("summon armor_stand " + (3.3 - i * 1.4) + " -60 5 {Rotation:[180f,0f],ArmorItems:[" + id + "boots\"}," + id + "leggings\"}," + id + "chestplate\"}," + id + "helmet\"}]}");
                }
                Scene.server(player -> {
                    String[] tools = {"pickaxe", "axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots"};
                    String[] pieces = {"skull_cap", "visor", "pauldrons", "breastplate", "gauntlets", "cuisses", "greaves", "sabatons", "pickaxe_head"};
                    for (int slot = 0; slot < 36; slot++) {
                        String name = slot < 27 ? metals[slot / 9 == 0 ? 1 : slot / 9 == 1 ? 3 : 4] + "_" + tools[slot % 9] : "steel_" + pieces[slot % 9];
                        player.getInventory().setItem((slot + 9) % 36, new ItemStack(BuiltInRegistries.ITEM.get(Blacksmithing.id(name))));
                    }
                });
            }
            case 775 -> Scene.picture("37-armour");
            case 776 -> minecraft.setScreen(new InventoryScreen(minecraft.player));
            case 785 -> {
                Scene.picture("38-all-the-gear");
                minecraft.setScreen(null);
                Skills.testing = false;
                Scene.run("execute as @a run skills reset", "clear @a", "give @a rhys_survival:crude_planks 12", "give @a rhys_survival:copper_saw_blade", "give @a ladder", "give @a oak_planks 6", "give @a stick 9", "give @a" + m + "tongs", "give @a" + m + "nails");
            }
            case 830 -> {
                // Two pages with something going on: one box being learned, and some finished.
                Scene.server(player -> {
                    Skills.attempt(player, Skills.box("smithing/a1"));
                    Skills.attempt(player, Skills.box("smithing/a1"));
                    Skills.giveLeftovers(player, ItemStack.EMPTY, List.of(new ItemStack(ModItems.BRONZE_INGOT.get()), new ItemStack(ModItems.STEEL_INGOT.get()), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)));
                });
                minecraft.setScreen(new SkillScreen());
            }
            case 890 -> Scene.picture("39-woodworking-skills");
            case 891 -> {
                SkillScreen.show(Skills.box("smithing/n1"));
                minecraft.setScreen(new SkillScreen());
            }
            case 900 -> {
                Scene.picture("40-smithing-skills");
                // Somewhere on the screen is a thing, and right-clicking it has to open its page.
                java.util.Set<String> opened = new java.util.HashSet<>();
                for (int x = 5; x < minecraft.screen.width; x += 7) {
                    for (int y = 40; y < minecraft.screen.height - 5; y += 6) {
                        if (minecraft.screen.mouseClicked(x, y, 1)) {
                            opened.add(WikiBook.lastOpened().split("/")[0]);
                        }
                    }
                }
                if (!opened.containsAll(List.of("item", "skill"))) {
                    throw new IllegalStateException("Right-clicking in the skill tree only opened " + opened);
                }
            }
            case 901 -> {
                minecraft.setScreen(new InventoryScreen(minecraft.player));
            }
            case 915 -> {
                Scene.picture("41-failed-work");
                if (!Skills.received().canTry(Skills.box("woodworking/a2")) || Skills.received().percent(Skills.box("woodworking/a2")) != 10) {
                    throw new IllegalStateException("The woodworking bench should be open, with a chance of 10%");
                }
                minecraft.setScreen(null);
                Skills.testing = true;
                Scene.run("clear @a", "kill @e[type=!player]", "fill -5 -60 2 5 -57 7 air", "setblock 0 -60 2" + m + "brick_forge[facing=north]{Items:[{Slot:4b,id:\"coal\",count:20}]}", "setblock 1 -60 2" + m + "bellows[blowing=true]", "setblock 0 -59 2" + m + "hearth[facing=north]",
                        "setblock -1 -60 2" + m + "foundry[facing=north]", "setblock -1 -59 2" + m + "hearth[facing=north,foundry=true]", "tp @a 0.5 -60 0.6 0 20", "summon armor_stand 3.5 -60 3.5 {Rotation:[160f,0f]}", "summon armor_stand 5 -60 3 {Rotation:[150f,0f]}");
                Scene.server(player -> {
                    player.getInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 3));
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TONGS.get()));
                });
            }
            // One ingot for each click, like a player would.
            case 930, 936, 942 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 955, 1030, 1100, 1160 -> Scene.picture("5" + (Scene.time() / 50 - 19) + "-in-the-fire-" + (Scene.time() - 942) / 20);
            case 1200 -> {
                Scene.picture("60-ready");
                KeyMapping.click(minecraft.options.keyUse.getKey());
            }
            case 1215 -> {
                Scene.picture("61-taken-out");
                ItemStack taken = minecraft.player.getInventory().items.stream().filter(Hot::isHot).findFirst().orElse(ItemStack.EMPTY);
                if (taken.getCount() != 3) {
                    throw new IllegalStateException("3 hot ingots should come out of the fire, not " + taken);
                }
                Scene.server(player -> {
                    int number = 0;
                    for (ArmorStand stand : player.level().getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(9))) {
                        for (Shape shape : Shape.PARTS) {
                            if (shape.armour() != null) {
                                player.setItemInHand(InteractionHand.MAIN_HAND, shape.made(number == 0 ? Metal.STEEL : Metal.MITHRIL));
                                ArmourStands.use(player, stand, 1);
                            }
                        }
                        // The second one is finished, apart from the boots.
                        for (int i = 0; number == 1 && i < 3; i++) {
                            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LEATHER_STRAPS.get()));
                            ArmourStands.use(player, stand, 1);
                        }
                        number++;
                    }
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                });
                Scene.run("tp @a 3.8 -60 0.2 5 12");
            }
            case 1235 -> {
                Scene.picture("62-armour-stands");
                minecraft.stop();
            }
            default -> {
            }
        }
        if (hammering && piece(minecraft) != null) {
            hammer(minecraft, piece(minecraft));
        }
    }

    private static WorkpieceEntity piece(Minecraft minecraft) {
        return minecraft.level.getEntitiesOfClass(WorkpieceEntity.class, minecraft.player.getBoundingBox().inflate(4)).stream().findFirst().orElse(null);
    }

    /** Hammers like a player would, with real clicks: aim at the spot, lift, and let go when it glows. */
    private static void hammer(Minecraft minecraft, WorkpieceEntity piece) {
        Vec3 spot = WorkpieceRenderer.spot(piece);
        if (spot == null) {
            minecraft.options.keyAttack.setDown(false);
            minecraft.setCameraEntity(minecraft.player);
            return;
        }
        minecraft.player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.add(0, 0.08, 0));
        int hits = piece.work().hits();
        sinceHit = hits == lastHits ? sinceHit + 1 : 0;
        lastHits = hits;
        // It falls for four ticks, and should land when the spot glows the most.
        if (sinceHit >= 3 && piece.pulse(0) < 0.5F) {
            boolean hold = piece.pulse(4) < 0.5F;
            if (!hold && minecraft.options.keyAttack.isDown()) {
                Scene.picture("2" + (2 + hits) + "-hammer-up");
            }
            KeyMapping.set(minecraft.options.keyAttack.getKey(), hold);
        }
        switch (sinceHit) {
            case 2 -> {
                if (hits > 0) {
                    Scene.picture("2" + (1 + hits) + "-hammer-landed");
                    minecraft.setCameraEntity(minecraft.player);
                }
                // The third hit from the side, and the fourth over the shoulder.
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                RhylibClientConfig.OVER_THE_SHOULDER.set(hits == 3);
            }
            case 5 -> {
                if (hits == 2) {
                    minecraft.level.entitiesForRendering().forEach(entity -> {
                        if (entity instanceof ArmorStand stand) {
                            minecraft.setCameraEntity(stand);
                        }
                    });
                }
            }
            default -> {
            }
        }
    }
}
