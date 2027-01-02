package com.rhyslos.atlas.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.AtlasItem;
import com.rhyslos.atlas.client.AtlasPages;
import com.rhyslos.atlas.client.AtlasScreen;
import com.rhyslos.atlas.client.PartyClient;
import com.rhyslos.atlas.client.PartyScreen;
import com.rhyslos.atlas.map.AtlasStore;
import com.rhyslos.atlas.map.MapTile;
import com.rhyslos.atlas.map.Mark;
import com.rhyslos.atlas.map.Messages;
import com.rhyslos.atlas.party.PartyMessages;
import com.rhyslos.rhylib.scene.Scene;
import com.rhyslos.rhylib.shared.Cartography;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Flies over a natural world with an atlas, and then opens it. */
@EventBusSubscriber(modid = Atlas.MOD_ID, value = Dist.CLIENT)
public final class ClientScene {
    /** A village by the water, with roads out of it. */
    private static final int X = 2400;
    private static final int Z = -4200;
    private static final int APART = 190;
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");
    private static int stop;
    private static int waited;

    private ClientScene() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        int time = Scene.tick(Atlas.MOD_ID, true);
        if (time < 40) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (time == 40) {
            minecraft.options.renderDistance().set(8);
            Scene.run("gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "time set 3000");
            Scene.server(player -> {
                player.setGameMode(GameType.SPECTATOR);
                AtlasConfig.SIGHT.set(8);
                player.getInventory().setItem(0, new ItemStack(Atlas.ATLAS.get()));
            });
            return;
        }
        waited++;
        if (stop < 12) {
            // Four by three stops, with time to make and draw the land at each of them.
            if (waited == 1) {
                int x = X + (stop % 4 - 2) * APART;
                int z = Z + (stop / 4 - 1) * APART;
                Scene.server(player -> player.teleportTo(player.serverLevel(), x, 160, z, Set.of(), 135, 40));
            }
            if (waited == 260) {
                stop++;
                waited = 0;
            }
            return;
        }
        ItemStack book = minecraft.player.getInventory().getItem(0);
        UUID id = AtlasItem.idOrNull(book);
        if (waited > 142 && waited < 155) {
            // There's only one real player here, so the others are made up. The server disagrees, so this is repeated.
            PartyClient.onMates(new PartyMessages.Mates(List.of(new PartyMessages.Mate(friend(3), "Astrid", OVERWORLD, X - 260, Z - 10), new PartyMessages.Mate(friend(9), "Bjørn", OVERWORLD, X + 10, Z - 70))));
        }
        if (waited >= 170) {
            PartyClient.onOverview(new PartyMessages.Overview(List.of(new PartyMessages.Someone(minecraft.player.getUUID(), "Rhy", 1), new PartyMessages.Someone(friend(3), "Astrid", 1)), List.of(), List.of(), true));
        }
        switch (waited) {
            case 1 -> Scene.server(player -> {
                player.teleportTo(player.serverLevel(), X, 160, Z, Set.of(), 135, 40);
                player.setGameMode(GameType.CREATIVE);
            });
            case 20 -> book.use(minecraft.level, minecraft.player, InteractionHand.MAIN_HAND);
            case 40 -> {
                AtlasPages.Page page = AtlasPages.page(id, OVERWORLD);
                LogUtils.getLogger().info("rhys_atlas scene: {} tiles, {} with roads, marks {}", page.tiles.size(), page.roads.size(), page.marks);
                PacketDistributor.sendToServer(new Messages.SetMark(id, OVERWORLD, new Mark("", "house", "Home", X - 150, Z - 60)));
                PacketDistributor.sendToServer(new Messages.SetMark(id, OVERWORLD, new Mark("", "skull", "Don't go here", X + 60, Z + 120)));
                Scene.server(ClientScene::hearsay);
                ((AtlasScreen) minecraft.screen).look(X - 50, Z, 4);
            }
            case 60 -> {
                Scene.picture("70-atlas");
                ((AtlasScreen) minecraft.screen).look(X, Z, 0);
            }
            case 70 -> {
                Scene.picture("71-atlas-far");
                ((AtlasScreen) minecraft.screen).look(X + 360, Z, 4);
            }
            case 75 -> {
                Scene.picture("71-atlas-hearsay");
                ((AtlasScreen) minecraft.screen).look(X + 80, Z, 6);
            }
            case 80 -> {
                Scene.picture("72-atlas-close");
                ((AtlasScreen) minecraft.screen).look(X - 50, Z, 4);
                ((AtlasScreen) minecraft.screen).edit(new Mark("", "chest", "Treasure", X - 100, Z - 20));
            }
            case 90 -> {
                Scene.picture("73-atlas-mark");
                Scene.server(ClientScene::everyKind);
                minecraft.setScreen(null);
            }
            case 110 -> book.use(minecraft.level, minecraft.player, InteractionHand.MAIN_HAND);
            case 130 -> {
                ((AtlasScreen) minecraft.screen).look(100_000 + 190, 100_000 + 130, 4);
            }
            case 135 -> {
                Scene.picture("74-every-kind");
                ((AtlasScreen) minecraft.screen).look(-100_000, -100_000, 4);
            }
            case 140 -> {
                Scene.picture("75-sea");
                ((AtlasScreen) minecraft.screen).look(X - 50, Z, 4);
            }
            case 152 -> {
                Scene.picture("76-party-on-the-map");
            }
            case 156 -> minecraft.setScreen(null);
            case 160 -> KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_P));
            case 165 -> {
                if (!(minecraft.screen instanceof PartyScreen)) {
                    throw new IllegalStateException("P opened " + minecraft.screen);
                }
                Scene.picture("77-no-party");
                UUID me = minecraft.player.getUUID();
                PartyClient.onOverview(new PartyMessages.Overview(List.of(new PartyMessages.Someone(me, "Rhy", 1), new PartyMessages.Someone(friend(3), "Astrid", 1), new PartyMessages.Someone(friend(9), "Bjørn", 1), new PartyMessages.Someone(friend(5), "Sigrid", 0)),
                        List.of(new PartyMessages.Someone(friend(12), "Torstein", 0)),
                        List.of(new PartyMessages.Someone(friend(20), "Eskil", PartyMessages.FREE), new PartyMessages.Someone(friend(21), "Ingrid", PartyMessages.INVITED), new PartyMessages.Someone(friend(12), "Torstein", PartyMessages.TAKEN)), true));
            }
            case 170 -> {
                Scene.picture("78-party");
                minecraft.setScreen(null);
            }
            case 175 -> book.use(minecraft.level, minecraft.player, InteractionHand.MAIN_HAND);
            case 185 -> {
                ((AtlasScreen) minecraft.screen).look(X - 50, Z, 4);
                int x = minecraft.screen.width / 2 - 40;
                int y = minecraft.screen.height / 2;
                minecraft.screen.mouseClicked(x, y, 1);
                for (char letter : "Meet here".toCharArray()) {
                    minecraft.screen.charTyped(letter, 0);
                }
                // The flag, and then the box under the pictures.
                minecraft.screen.mouseClicked(x + 12 + 6 + 2 * 22 + 8, y - 30 + 25 + 6, 0);
                minecraft.screen.mouseClicked(x + 12 + 12, y - 30 + 66, 0);
            }
            case 188 -> {
                Scene.picture("79-sharing-a-mark");
                minecraft.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            }
            case 200 -> {
                Mark made = AtlasPages.page(id, OVERWORLD).marks.stream().filter(mark -> mark.name().equals("Meet here")).findFirst().orElse(null);
                if (made == null || !made.kind().equals("flag") || !made.shared()) {
                    throw new IllegalStateException("The mark became " + made);
                }
                minecraft.stop();
            }
            default -> {
            }
        }
    }

    private static UUID friend(int number) {
        return new UUID(number * 7919L, number * 104729L);
    }

    /** A road someone told you about, out of the land you know. */
    private static void hearsay(ServerPlayer player) {
        Map<ChunkPos, int[]> way = new HashMap<>();
        for (int i = 0; i < 16; i++) {
            way.put(new ChunkPos((X >> 4) + 16 + i, Z >> 4), new int[]{Cartography.piece(0, 8, 15, 8)});
        }
        Cartography.atlases().sketch(player, player.serverLevel(), way, List.of(new Cartography.Landmark("village Hearsay", "village", "Hearsay", new BlockPos(X + 520, 70, Z + 8))));
    }

    /** A made-up land far away with every kind of tile next to each other. */
    private static void everyKind(ServerPlayer player) {
        var map = AtlasStore.map(player.server, AtlasItem.id(player.getInventory().getItem(0))).in(OVERWORLD);
        for (int x = -30; x <= 30; x++) {
            for (int z = -20; z <= 20; z++) {
                boolean land = Math.hypot(x - 14, z + 6) < 6 + 2 * Math.sin(x * 0.9 + z) || Math.hypot(x + 22, z - 12) < 9;
                map.draw(new ChunkPos(-6250 + x, -6250 + z), land ? Math.hypot(x - 14, z + 6) < 3 ? MapTile.MOUNTAINS : MapTile.TAIGA : MapTile.DEEP_WATER, new int[0], false);
            }
        }
        var kinds = MapTile.values();
        for (int i = 1; i < kinds.length; i++) {
            for (int j = 0; j < 16; j++) {
                map.draw(new ChunkPos(6250 + i % 7 * 4 + j % 4 - 2, 6250 + i / 7 * 4 + j / 4 - 1), kinds[i], new int[0], false);
            }
        }
    }
}
