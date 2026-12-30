package com.rhyslos.blacksmithing.gametest;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.client.SmithingScreen;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smithing.SmithingMenu;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.scene.Scene;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Pictures of the smithy. */
@EventBusSubscriber(modid = Blacksmithing.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        String m = " rhys_blacksmithing:";
        switch (Scene.tick(Blacksmithing.MOD_ID)) {
            case 40 -> {
                Scene.prepare();
                Scene.run("setblock 3 -60 4" + m + "crude_furnace[facing=north,lit=true]", "setblock 2 -60 4" + m + "flat_stone_anvil", "setblock 0 -60 4" + m + "brick_forge[facing=north]", "setblock 1 -60 4" + m + "bellows",
                        "setblock -2 -60 4" + m + "foundry[facing=north,lit=true]", "setblock -1 -60 4" + m + "crucible[lit=true]", "setblock -3 -60 4" + m + "bellows", "setblock -4 -60 3" + m + "water_hammer",
                        "setblock 3 -60 6" + m + "tin_ore", "setblock 2 -60 6" + m + "deepslate_mithril_ore", "setblock 1 -60 6" + m + "bronze_block", "setblock 0 -60 6" + m + "steel_block", "setblock -1 -60 6" + m + "mithril_block",
                        "item replace entity @a armor.head with" + m + "bronze_helmet", "item replace entity @a armor.chest with" + m + "mithril_chestplate", "give @a" + m + "steel_pickaxe", "give @a" + m + "bronze_axe", "give @a" + m + "mithril_sword",
                        "give @a" + m + "copper_pickaxe_head");
            }
            case 90 -> Scene.picture("20-smithy");
            case 91 -> {
                Scene.run("clear @a", "setblock 0 -60 2 anvil", "tp @a 0.5 -60 0.5 0 40", "data merge block 0 -60 4 {Items:[{Slot:0b,id:\"rhys_blacksmithing:raw_iron_nugget\",count:9},{Slot:4b,id:\"coal\",count:5}]}");
                Scene.server(player -> {
                    player.getInventory().setItem(4, new ItemStack(ModItems.SMITHING_HAMMER.get()));
                    player.getInventory().setItem(5, Hot.heat(new ItemStack(ModItems.STEEL_INGOT.get(), 9), player.level()));
                });
            }
            case 105 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 115 -> {
                if (!(minecraft.screen instanceof SmithingScreen screen)) {
                    throw new IllegalStateException("Right-clicking an anvil should open the smithing screen, not " + minecraft.screen);
                }
                minecraft.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 2 + 27 + 5, 0, ClickType.QUICK_MOVE, minecraft.player);
            }
            case 125 -> {
                Scene.picture("21-pick-a-shape");
                PlayerActions.send(SmithingMenu.START, Shape.PICKAXE_HEAD.ordinal());
            }
            case 140 -> Scene.picture("22-hammering");
            case 141, 150, 159, 168, 177 -> {
                if (minecraft.screen instanceof SmithingScreen screen) {
                    screen.hit();
                }
            }
            case 190 -> {
                Scene.picture("23-finished-head");
                if (minecraft.player.getInventory().items.stream().noneMatch(Hot::isHot)) {
                    throw new IllegalStateException("Hammering didn't give a hot part, holding " + minecraft.player.getInventory().items);
                }
                minecraft.player.closeContainer();
                Scene.run("setblock 0 -60 2 air", "tp @a 0.5 -60 2.0 0 25");
            }
            case 205 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 215 -> Scene.picture("24-forge-needs-bellows");
            case 220 -> minecraft.stop();
            default -> {
            }
        }
    }
}
