package com.rhyslos.rhylib.wiki;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.Rhylib;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Writes the wiki to a folder and opens it in the browser. Nothing leaves the computer. */
@EventBusSubscriber(modid = Rhylib.MOD_ID, value = Dist.CLIENT)
public final class WikiBook {
    private static final int COLUMNS = 40;
    private static final int ICON = 64;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    /** The connection it was written for. Another server can have other recipes. */
    private static Object writtenFor;

    private static String lastOpened = "";

    private WikiBook() {
    }

    public static Path folder() {
        return FMLPaths.GAMEDIR.get().resolve("rhylib_wiki").toAbsolutePath();
    }

    /** Which page was opened last. Empty for the front page. */
    public static String lastOpened() {
        return lastOpened;
    }

    public static void openItem(Item item) {
        open("item/" + BuiltInRegistries.ITEM.getKey(item));
    }

    /** @param page what comes after the # in the address, or empty for the front page */
    public static void open(String page) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        try {
            if (writtenFor != minecraft.getConnection() || !Files.exists(folder().resolve("index.html"))) {
                write(folder());
                writtenFor = minecraft.getConnection();
            }
            // Windows forgets what's after the # when it opens a file, so a tiny page sends you on to the right one.
            Path start = folder().resolve("open.html");
            Files.writeString(start, "<!DOCTYPE html><meta charset=\"utf-8\"><title>Wiki</title><script>location.replace(\"index.html#\" + encodeURI(" + GSON.toJson(page).replace("<", "\\u003c") + "))</script>");
            lastOpened = page;
            // The build's own test scenes have no browser.
            if (System.getProperty("rhys.scene") == null) {
                Util.getPlatform().openPath(start);
            }
            minecraft.player.displayClientMessage(Component.translatable("message.rhylib.wiki_opened"), true);
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Couldn't write the wiki", e);
            minecraft.player.displayClientMessage(Component.translatable("message.rhylib.wiki_failed").withStyle(ChatFormatting.RED), false);
        }
    }

    public static void write(Path folder) throws IOException {
        Files.createDirectories(folder);
        for (String file : List.of("index.html", "style.css", "wiki.js")) {
            try (InputStream in = Files.newInputStream(ModList.get().getModFileById(Rhylib.MOD_ID).getFile().findResource("assets", Rhylib.MOD_ID, "wiki", file))) {
                Files.write(folder.resolve(file), in.readAllBytes());
            }
        }
        List<Item> items = WikiData.items();
        JsonObject data = WikiData.write(Minecraft.getInstance().level, Skills.received());
        JsonObject icons = new JsonObject();
        icons.addProperty("columns", COLUMNS);
        icons.addProperty("rows", rows(items));
        data.add("icons", icons);
        Files.writeString(folder.resolve("data.js"), "window.WIKI = " + GSON.toJson(data).replace("</", "<\\/") + ";\n");
        drawIcons(items, folder.resolve("icons.png"));
    }

    private static int rows(List<Item> items) {
        return (items.size() + COLUMNS - 1) / COLUMNS;
    }

    /** One picture with every item next to each other, in the same order as in the data. The game draws them itself. */
    private static void drawIcons(List<Item> items, Path file) throws IOException {
        Minecraft minecraft = Minecraft.getInstance();
        int width = COLUMNS * ICON;
        int height = rows(items) * ICON;
        RenderTarget target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, width / (ICON / 16F), height / (ICON / 16F), 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.translation(0, 0, -11000);
        RenderSystem.applyModelViewMatrix();
        GuiGraphics graphics = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
        for (int i = 0; i < items.size(); i++) {
            graphics.renderFakeItem(new ItemStack(items.get(i)), i % COLUMNS * 16, i / COLUMNS * 16);
        }
        graphics.flush();
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        try (NativeImage image = new NativeImage(width, height, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            image.flipY();
            image.writeToFile(file);
        } finally {
            target.destroyBuffers();
            minecraft.getMainRenderTarget().bindWrite(true);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rhylib").then(Commands.literal("help")
                .executes(context -> help(context.getSource(), ""))
                .then(Commands.argument("what", StringArgumentType.greedyString()).executes(context -> help(context.getSource(), StringArgumentType.getString(context, "what"))))));
    }

    private static int help(CommandSourceStack source, String what) {
        open(what.isBlank() ? "" : "search/" + what.strip());
        return 1;
    }
}
