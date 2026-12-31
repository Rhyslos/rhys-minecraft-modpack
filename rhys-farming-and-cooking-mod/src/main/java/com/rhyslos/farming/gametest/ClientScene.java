package com.rhyslos.farming.gametest;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.client.OvenScreen;
import com.rhyslos.farming.cooking.OvenMenu;
import com.rhyslos.farming.crops.Crop;
import com.rhyslos.farming.registry.ModAttachments;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.shared.Discoveries;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/** Pictures of the farm and kitchen. */
@EventBusSubscriber(modid = Farming.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    private ClientScene() {
    }

    private static long ice(Minecraft minecraft) {
        return BlockPos.betweenClosedStream(-9, -61, 3, 9, -61, 16).filter(pos -> minecraft.level.getBlockState(pos).is(ModBlocks.WINTER_ICE)).count();
    }

    private static int deepest(Minecraft minecraft) {
        return BlockPos.betweenClosedStream(-20, -60, -10, 20, -60, 30).map(pos -> minecraft.level.getBlockState(pos)).filter(state -> state.is(ModBlocks.WINTER_SNOW))
                .mapToInt(state -> state.getValue(SnowLayerBlock.LAYERS)).max().orElse(0);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        String m = " rhys_farming:";
        int tick = Scene.tick(Farming.MOD_ID);
        // Every spot is looked at about once a minute, so the last snow can take that long.
        if (tick > 2400 && tick % 20 == 0 && deepest(minecraft) == 0) {
            Scene.picture("42-spring");
            minecraft.stop();
        } else if (tick == 3000) {
            var server = minecraft.getSingleplayerServer().overworld();
            String left = BlockPos.betweenClosedStream(-20, -60, -10, 20, -60, 30).filter(pos -> minecraft.level.getBlockState(pos).is(ModBlocks.WINTER_SNOW)).limit(6)
                    .map(pos -> pos.getX() + "," + pos.getZ() + "=" + minecraft.level.getBlockState(pos).getValue(SnowLayerBlock.LAYERS) + "/" + server.getBlockState(pos).getBlock() + "/h" + server.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())).collect(java.util.stream.Collectors.joining(" "));
            throw new IllegalStateException("The snow should be gone in spring, time " + server.getDayTime() + " cover " + com.rhyslos.farming.seasons.SnowCover.cover(server) + " LEFT " + left + " QUEUE " + com.rhyslos.farming.seasons.SnowCover.debug(server));
        }
        switch (tick) {
            case 40 -> {
                Scene.prepare();
                List<String> commands = new ArrayList<>(List.of("fill -4 -61 3 4 -61 5 farmland[moisture=7]", "fill 3 -61 3 4 -61 5 farmland"));
                Crop[] crops = Crop.values();
                for (int i = 0; i < 17; i++) {
                    commands.add("setblock " + (4 - i % 9) + " -60 " + (3 + i / 9) + m + crops[i].id() + "[age=" + crops[i].lastAge() + "]");
                }
                commands.addAll(List.of("setblock -4 -60 5" + m + "weeds", "setblock -3 -60 5" + m + "weeds[tall=true]", "setblock 4 -60 5" + m + "blueberry_bush[age=2]", "setblock 3 -60 5" + m + "strawberry_bush[age=2]",
                        "setblock 1 -60 5" + m + "chanterelle", "setblock 0 -60 5" + m + "porcini", "place feature" + m + "pear_tree 6 -60 9", "place feature" + m + "cherry_tree 0 -60 10", "place feature" + m + "plum_tree -6 -60 9",
                        "fill -9 -60 6 9 -52 12" + m + "cherry_leaves[fruit=1,persistent=true] replace" + m + "cherry_leaves", "tp @a 0.5 -59 -0.5 0 18", "setblock 0 -60 -1 grass_block", "give @a" + m + "copper_watering_can"));
                Scene.run(commands.toArray(String[]::new));
            }
            case 100 -> Scene.picture("30-farm");
            case 101 -> Scene.run("clear @a", "fill -9 -60 1 9 -50 12 air", "fill -4 -61 3 4 -61 5 grass_block", "setblock 0 -60 -1 air", "tp @a 0.5 -60 0.5 0 25", "setblock 0 -60 3" + m + "cooking_oven[facing=north]", "setblock 1 -60 3" + m + "pantry[facing=north]",
                    "setblock -1 -60 3" + m + "brewing_barrel[facing=north]", "data merge block 0 -60 3 {Items:[{Slot:0b,id:\"beef\",count:3},{Slot:1b,id:\"potato\",count:3},{Slot:4b,id:\"rhys_farming:pan\",count:1},{Slot:5b,id:\"coal\",count:4}]}");
            case 115 -> KeyMapping.click(minecraft.options.keyUse.getKey());
            case 125 -> PlayerActions.send(OvenMenu.COOK, 0);
            case 150 -> {
                Scene.picture("31-oven");
                if (!(minecraft.screen instanceof OvenScreen) || Discoveries.received().size() != 1) {
                    throw new IllegalStateException("Cooking should teach one dish, but the screen is " + minecraft.screen + " and it knows " + Discoveries.received());
                }
                minecraft.player.closeContainer();
                Scene.run("give @a" + m + "beer 2", "give @a" + m + "roast_dinner", "give @a" + m + "berry_pie", "give @a" + m + "fresh_bread", "give @a" + m + "tomato_soup", "give @a" + m + "garden_salad", "time set 730000");
                Scene.server(player -> player.setData(ModAttachments.DRUNK, 5F));
            }
            case 195 -> Scene.picture("32-kitchen-while-drunk");
            case 200 -> {
                minecraft.player.closeContainer();
                Scene.server(player -> player.setData(ModAttachments.DRUNK, 0F));
                Scene.run("clear @a", "fill -4 -60 1 4 -58 5 air", "fill -9 -61 3 9 -61 16 water", "fill -9 -62 3 9 -62 16 dirt", "setblock 3 -61 2 torch", "place feature minecraft:oak -8 -60 20", "place feature minecraft:oak 7 -60 22", "place feature minecraft:oak 0 -60 30",
                        "tp @a 0.5 -60 0.5 0 12", "time set 726000");
            }
            case 380 -> {
                Scene.picture("33-winter-day");
                Scene.run("weather rain");
            }
            case 500 -> {
                Scene.picture("34-winter-shower");
                Scene.run("weather clear", "time set 735000", "gamerule randomTickSpeed 200");
            }
            case 640 -> Scene.run("time set 742500", "gamerule randomTickSpeed 0");
            case 650 -> {
                Scene.picture("35-frozen-lake");
                long ice = ice(minecraft);
                if (ice < 60) {
                    throw new IllegalStateException("The lake should freeze at night, but there are only " + ice + " blocks of ice");
                }
                Scene.run("time set 750000");
            }
            case 700 -> {
                Scene.picture("36-ice-in-daylight");
                Scene.run("gamerule randomTickSpeed 200");
            }
            case 820 -> {
                if (ice(minecraft) > 5) {
                    throw new IllegalStateException("The ice should melt in the morning, but there are still " + ice(minecraft) + " blocks");
                }
                Scene.picture("37-melted");
                Scene.run("gamerule randomTickSpeed 3", "time set 760000", "blizzard 15");
            }
            case 860 -> Scene.run("time set 777000");
            case 1260 -> {
                Scene.picture("38-blizzard");
                Scene.run("time set 794000");
            }
            case 1660 -> {
                Scene.picture("39-after-the-blizzard");
                int deepest = deepest(minecraft);
                if (deepest < 2 || deepest > 6) {
                    throw new IllegalStateException("A blizzard should leave 2 to 6 layers of snow, not " + deepest);
                }
                // Far away, where the snow has to catch up.
                Scene.run("time set 918000", "tp @a 1000.5 -58 0.5 0 20");
            }
            case 1860 -> {
                Scene.picture("40-late-winter");
                Scene.run("time set 1010000", "tp @a 2000.5 -58 0.5 0 20");
            }
            case 2060 -> {
                Scene.picture("41-melting");
                Scene.run("time set 1062000", "tp @a 0.5 -60 0.5 0 12");
            }
            default -> {
            }
        }
    }
}
