package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.bags.BagSlot;
import com.rhyslos.survival.client.BagsScreen;
import com.rhyslos.survival.client.SurvivalKeys;
import com.rhyslos.survival.client.ThirstHud;
import com.rhyslos.survival.ground.GroundItems;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.lang.reflect.Field;
import java.util.function.Consumer;

/**
 * Plays a short scene in the real game and takes pictures of it, so changes in how things look can be checked.
 * Only runs in the build on GitHub, and isn't part of the finished mod.
 */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private static boolean started;
    private static int time;
    private static int screenTime;
    private static int inventoryTime;
    private static float cold;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!Survival.MOD_ID.equals(System.getProperty("rhys.scene"))) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!started && minecraft.screen instanceof TitleScreen) {
            started = true;
            minecraft.createWorldOpenFlows().createFreshLevel("scene-" + System.currentTimeMillis(),
                    new LevelSettings("scene", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    minecraft.screen);
        }
        if (minecraft.screen instanceof BagsScreen screen) {
            // The clock stands still while a screen is open, so this part has its own.
            screenTime++;
            if (screenTime == 5) {
                for (int slot = 5; slot < 41; slot++) {
                    minecraft.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slot, 0, ClickType.QUICK_MOVE, minecraft.player);
                }
            } else if (screenTime > 15) {
                screen.onClose();
            } else if (screenTime == 15) {
                picture("12-bags");
                if (!screen.getMenu().getSlot(43).getItem().is(Items.BEEF)) {
                    throw new IllegalStateException("Shift-clicking didn't move things to the backpack, it has " + screen.getMenu().getSlot(43).getItem());
                }
                screen.onClose();
            }
            return;
        }
        if (minecraft.screen instanceof InventoryScreen screen) {
            inventoryTime++;
            int slotX = screen.getGuiLeft() + BagSlot.LEFT + 8;
            int slotY = screen.getGuiTop() + BagSlot.TOP + 8;
            if (inventoryTime == 3) {
                point(minecraft, screen.getGuiLeft() + screen.getXSize() + 20, screen.getGuiTop() + 12);
            } else if (inventoryTime == 15) {
                picture("19-shivering-in-the-inventory");
                point(minecraft, slotX, slotY);
            } else if (inventoryTime == 27) {
                picture("20-bag-slots");
                if (!(screen.getSlotUnderMouse() instanceof BagSlot slot) || !slot.getItem().is(ModItems.BACKPACK)) {
                    throw new IllegalStateException("The backpack should be in its slot in the inventory, not " + screen.getSlotUnderMouse());
                }
                // The same way a real click goes, so that the bags open.
                if (ClientHooks.onScreenMouseClickedPre(screen, slotX, slotY, 1)) {
                    return;
                }
                throw new IllegalStateException("Right-clicking the backpack should open it");
            } else if (inventoryTime > 100) {
                throw new IllegalStateException("The bags never opened");
            }
            return;
        }
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null || minecraft.screen != null) {
            return;
        }
        time++;
        if (cold != 0) {
            server(player -> player.getData(ModAttachments.BODY_TEMPERATURE).temperature = cold);
        }
        switch (time) {
            case 40 -> {
                run("gamerule sendCommandFeedback false", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "time set 3000", "tp @a 0.5 -60 0.5 0 25", "kill @e[type=!player]",
                        "place feature minecraft:oak 0 -60 7",
                        "setblock -3 -60 4 rhys_survival:resin_torch[lit=true]", "setblock -4 -60 4 rhys_survival:resin_torch",
                        "setblock 3 -60 4 rhys_survival:bedroll[facing=south,part=foot]", "setblock 3 -60 5 rhys_survival:bedroll[facing=south,part=head]",
                        "setblock 4 -60 7 rhys_survival:woodcutting_log", "setblock -2 -60 3 rhys_survival:loose_stone", "setblock -3 -60 2 rhys_survival:loose_flint",
                        "summon item -1 -60 3 {Item:{id:\"minecraft:oak_log\",count:1}}", "summon item 0 -60 3 {Item:{id:\"minecraft:cobblestone\",count:20}}",
                        "summon item 1 -60 3 {Item:{id:\"rhys_survival:crude_planks\",count:4}}", "summon item 1.8 -60 2.6 {Item:{id:\"rhys_survival:unlit_resin_torch\",count:1}}",
                        "summon item 0 -60 2 {Item:{id:\"minecraft:stick\",count:1}}");
            }
            case 100 -> picture("1-camp");
            case 101 -> run("tp @a 0.5 -60 0.5 0 26.5");
            case 110 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 118 -> {
                if (minecraft.player.getInventory().countItem(Items.COBBLESTONE) != 20) {
                    throw new IllegalStateException("Right-clicking the dropped cobblestone didn't pick it up. Aimed at "
                            + GroundItems.lookedAt(minecraft.player, 4.5) + " from " + minecraft.player.getEyePosition() + " looking " + minecraft.player.getLookAngle()
                            + ", in front of " + minecraft.hitResult.getLocation() + ", holding " + minecraft.player.getInventory().items);
                }
                run("clear @a", "tp @a 0.5 -60 0.5 0 25");
            }
            case 125 -> server(player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLINT_AXE.get()));
                player.gameMode.destroyBlock(new BlockPos(0, -59, 7));
            });
            case 132 -> picture("2-tree-starts-to-fall");
            case 146 -> picture("3-tree-falling");
            case 160 -> run("tp @a 0.5 -54 5.5 0 45", "effect give @a slow_falling 5 0 true");
            case 166 -> picture("4-tree-down");
            case 172 -> {
                run("kill @e[type=item]", "clear @a", "setblock 0 -60 2 rhys_survival:woodcutting_log", "tp @a 0.5 -60 0.5 0 17.5",
                        "give @a rhys_survival:flint_axe", "give @a birch_log 5");
            }
            case 185 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 193 -> picture("4-wood-1-ready");
            case 194 -> KeyMapping.click(minecraft.options.keyAttack.getKey());
            case 204 -> picture("4-wood-2-split");
            case 205 -> {
                if (minecraft.player.getInventory().countItem(Items.BIRCH_LOG) != 4 || minecraft.player.getMainHandItem().getDamageValue() != 1) {
                    throw new IllegalStateException("Splitting a log didn't work, holding " + minecraft.player.getInventory().items);
                }
                run("setblock 0 -60 2 air");
                run("tp @a 0.5 -60 0.5 0 0", "clear @a", "fill -30 -61 -30 30 -61 40 snow_block", "kill @e[type=item]");
                cold = -32;
            }
            case 340 -> picture("5-shivering");
            case 341 -> cold = -60;
            case 480 -> {
                picture("6-freezing");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 510, 514, 518, 522 -> picture("7-breath-" + time);
            case 530 -> {
                cold = 0;
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                run("fill -30 -61 -30 30 -61 40 grass_block", "fill -1 -61 2 1 -61 3 water", "tp @a 0.5 -60 0.5 0 45");
                server(player -> {
                    player.getData(ModAttachments.BODY_TEMPERATURE).temperature = 0;
                    player.getData(ModAttachments.THIRST).water = 9;
                });
            }
            case 555 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 562 -> picture("8-drinking");
            case 565 -> {
                if (ThirstHud.water() != 11) {
                    throw new IllegalStateException("Drinking with empty hands didn't work, the bar shows " + ThirstHud.water() + " in front of " + minecraft.hitResult.getLocation());
                }
                String pot = " -60 3 rhys_survival:clay_pot";
                run("fill -1 -61 2 1 -61 3 grass_block", "setblock 0 -60 3 campfire", "setblock 0 -59 3 rhys_survival:clay_pot[contents=swampy,drinks=4,legs=true]",
                        "setblock 2" + pot + "[contents=safe,drinks=3]", "setblock 1 -60 2 rhys_survival:clay_pot[contents=salt,drinks=2]",
                        "setblock -1 -60 2 rhys_survival:clay_pot[contents=snow,drinks=4]", "setblock -2" + pot, "tp @a 0.5 -59 0.2 0 32",
                        "setblock 0 -60 0 grass_block", "give @a rhys_survival:small_waterskin",
                        "give @a rhys_survival:small_waterskin[rhys_survival:water={water:safe,drinks:1}]", "give @a rhys_survival:clay_pot", "give @a rhys_survival:salt");
            }
            case 620 -> picture("9-clay-pots");
            case 621 -> run("setblock -2 -60 3 rhys_survival:clay_pot[contents=sea,drinks=2]", "effect give @a slow_falling 5 0 true", "tp @a 0.5 -57 1.4 0 65");
            case 630 -> picture("9-clay-pots-from-above");
            case 635 -> {
                run("kill @e[type=item]", "clear @a", "fill -5 -60 1 5 -58 6 air", "tp @a 0.5 -60 0.5 0 15", "give @a rhys_survival:backpack", "give @a rhys_survival:small_pouch",
                        "item replace entity @a armor.head with rhys_survival:bear_fur_hood", "item replace entity @a armor.chest with rhys_survival:fur_cloak",
                        "item replace entity @a armor.feet with rhys_survival:fur_lined_boots",
                        "setblock 2 -60 3 rhys_survival:food_drying_rack", "setblock 0 -60 3 campfire", "setblock 0 -59 3 rhys_survival:food_drying_rack",
                        "setblock -2 -60 3 rhys_survival:pelt_drying_rack", "setblock 3 -60 2 rhys_survival:crude_crate", "setblock 4 -60 3 rhys_survival:salted_barrel", "setblock -4 -60 3 rhys_survival:rock_salt",
                        "data merge block 2 -60 3 {Items:[{Slot:0b,id:\"minecraft:beef\",count:1},{Slot:1b,id:\"minecraft:cod\",count:1},{Slot:2b,id:\"minecraft:porkchop\",count:1}]}",
                        "data merge block 0 -59 3 {Fuel:10000,Items:[{Slot:0b,id:\"minecraft:salmon\",count:1},{Slot:3b,id:\"minecraft:chicken\",count:1}]}",
                        "data merge block -2 -60 3 {Items:[{Slot:0b,id:\"rhys_survival:raw_cow_hide\",count:1}]}");
            }
            case 700 -> picture("10-racks");
            case 701 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 710 -> server(player -> {
                player.getInventory().selected = 1;
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(1));
            });
            case 720 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 730 -> run("give @a beef 7", "give @a rhys_survival:thick_leather 12", "give @a cooked_cod[rhys_survival:freshness={stage:rotten}] 3", "give @a bread[rhys_survival:freshness={stage:stale}] 3");
            case 735 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                run("fill -5 -60 1 5 -58 6 air", "kill @e[type=item]", "tp @a 0.5 -60 0.5 0 10");
            }
            case 736 -> cold = -32;
            case 745 -> picture("11-backpack-worn");
            case 746 -> KeyMapping.click(SurvivalKeys.BAGS.getKey());
            case 747 -> {
                // The bags take a moment to open, and have to be closed again first.
                if (screenTime < 15) {
                    time--;
                } else {
                    minecraft.setScreen(new InventoryScreen(minecraft.player));
                }
            }
            case 750 -> {
                cold = 0;
                server(player -> player.getData(ModAttachments.BODY_TEMPERATURE).temperature = 0);
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                run("kill @e[type=item]", "clear @a", "fill -5 -60 -5 5 -55 6 air", "fill -2 -60 6 2 -52 8 stone", "tp @a 0.5 -60 3.0 0 -68.5", "item replace entity @a hotbar.1 with rhys_survival:grappling_hook",
                        "setblock 3 -60 3 rhys_survival:sawmill", "setblock 4 -60 3 rhys_survival:water_wheel[axis=x]", "setblock 5 -61 3 water", "setblock -3 -60 3 rhys_survival:woodworking_bench");
            }
            case 770 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 795 -> {
                picture("13-hook");
                minecraft.options.keyJump.setDown(true);
                minecraft.options.keyUp.setDown(true);
            }
            case 830 -> {
                picture("14-climbing");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 840 -> picture("15-climbing-from-behind");
            case 885 -> minecraft.options.keyUp.setDown(false);
            case 900 -> {
                minecraft.options.keyJump.setDown(false);
                picture("16-at-the-top");
                if (minecraft.player.getY() < -51.01) {
                    throw new IllegalStateException("Climbing the rope didn't work, the player is at " + minecraft.player.position());
                }
            }
            case 905 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                KeyMapping.click(minecraft.options.keyUse.getKey());
            }
            case 915 -> run("tp @a 2.5 -60 0.5 25 -35");
            case 935 -> picture("17-rope-left-hanging");
            case 936 -> run("tp @a 1 -59 0.5 -45 15", "fill 3 -60 4 5 -60 5 air");
            case 950 -> picture("18-sawmill");
            case 955 -> {
                if (inventoryTime < 27) {
                    throw new IllegalStateException("The inventory was never looked at");
                }
                minecraft.stop();
            }
            default -> {
            }
        }
    }

    /** There's no real mouse to move in the build, so this tells the game where it is. */
    private static void point(Minecraft minecraft, int x, int y) {
        double scale = minecraft.getWindow().getGuiScale();
        try {
            for (String axis : new String[]{"xpos", "ypos"}) {
                Field field = MouseHandler.class.getDeclaredField(axis);
                field.setAccessible(true);
                field.setDouble(minecraft.mouseHandler, (axis.equals("xpos") ? x : y) * scale);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void server(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().forEach(action));
    }

    private static void run(String... commands) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
        });
    }

    private static void picture(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        try (var image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            File folder = new File(minecraft.gameDirectory, "pictures");
            folder.mkdirs();
            image.writeToFile(new File(folder, name + ".png"));
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't take a picture", e);
        }
    }
}
