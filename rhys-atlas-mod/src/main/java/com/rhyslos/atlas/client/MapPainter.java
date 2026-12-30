package com.rhyslos.atlas.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.map.MapTile;
import com.rhyslos.atlas.map.Mark;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws a page like someone would by hand: first a bit of shade on the land, then water and coastlines,
 * then dashed roads, and then the small drawings from the top down, so the ones in front cover the ones behind.
 */
public final class MapPainter {
    private static final ResourceLocation WASH = Atlas.id("textures/gui/map/wash.png");
    private static final ResourceLocation COAST = Atlas.id("textures/gui/map/coast.png");
    private static final ResourceLocation DRAWINGS = Atlas.id("textures/gui/map/drawings.png");
    private static final ResourceLocation MARKS = Atlas.id("textures/gui/map/marks.png");
    private static final int COLUMNS = 9;
    private static final int ROWS = (MapTile.Drawing.values().length * 3 + COLUMNS - 1) / COLUMNS;
    private static final int MARK_COLUMNS = 4;
    private static final int MARK_ROWS = (Mark.PICTURES.size() + MARK_COLUMNS - 1) / MARK_COLUMNS;
    private static final ResourceLocation SEA = Atlas.id("textures/gui/map/sea.png");
    private static final int ROAD = 0xE88E2C20;
    /** How long a dash is on the screen, and how far it is to the next one. */
    private static final double DASH = 3.6;
    private static final double DASHES = 6.2;

    private final Matrix4f matrix;
    private BufferBuilder buffer;

    private MapPainter(GuiGraphics graphics) {
        this.matrix = graphics.pose().last().pose();
    }

    /**
     * @param x      the block in the middle
     * @param scale  how big a chunk is on the screen
     */
    public static void paint(GuiGraphics graphics, AtlasPages.Page page, int left, int top, int width, int height, double x, double z, float scale) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        new MapPainter(graphics).paint(page, left, top, width, height, x / 16, z / 16, scale);
        RenderSystem.disableBlend();
    }

    private void paint(AtlasPages.Page page, int left, int top, int width, int height, double x, double z, float scale) {
        // Where chunk 0, 0 is on the screen.
        double originX = left + width / 2.0 - x * scale;
        double originZ = top + height / 2.0 - z * scale;
        int minX = Mth.floor((left - originX) / scale) - 2;
        int maxX = Mth.floor((left + width - originX) / scale) + 2;
        int minZ = Mth.floor((top - originZ) / scale) - 2;
        int maxZ = Mth.floor((top + height - originZ) / scale) + 3;

        begin();
        for (int cz = minZ; cz <= maxZ; cz++) {
            for (int cx = minX; cx <= maxX; cx++) {
                MapTile tile = MapTile.of(page.tile(cx, cz));
                if (tile.color != 0) {
                    float far = scale * 0.62F;
                    quad(originX + cx * scale - far, originZ + cz * scale - far, scale + far * 2, 0, 0, 1, 1, 0x58000000 | tile.color);
                }
            }
        }
        finish(WASH);

        begin();
        for (int cz = minZ; cz <= maxZ; cz++) {
            for (int cx = minX; cx <= maxX; cx++) {
                int water = 0;
                int land = 0;
                for (int i = 0; i < 4; i++) {
                    MapTile tile = MapTile.of(page.tile(cx + (i & 1), cz + (i >> 1)));
                    if (tile == MapTile.WATER || tile == MapTile.DEEP_WATER) {
                        water |= 1 << i;
                    } else if (tile != MapTile.EMPTY) {
                        land |= 1 << i;
                    }
                }
                if (water == 0) {
                    continue;
                }
                if (land == 0 && water != 15) {
                    // The edge of what's known fades out instead of getting a coast.
                    for (int i = 0; i < 4; i++) {
                        if ((water >> i & 1) != 0) {
                            quad(originX + (cx + 0.5 + (i & 1) * 0.5) * scale, originZ + (cz + 0.5 + (i >> 1) * 0.5) * scale, scale / 2, 0.8F, 0.8F, 0.95F, 0.95F, 0x90FFFFFF);
                        }
                    }
                    continue;
                }
                // Unknown corners look like water, so there's never a coast nobody has seen.
                int shape = land == 0 ? 15 : ~land & 15;
                float u = shape % 4 / 4F;
                float v = shape / 4 / 4F;
                quad(originX + (cx + 0.5) * scale, originZ + (cz + 0.5) * scale, scale, u, v, u + 0.25F, v + 0.25F, -1);
            }
        }
        finish(COAST);

        seaCreatures(page, originX, originZ, minX, maxX, minZ, maxZ, scale);
        roads(page, originX, originZ, minX, maxX, minZ, maxZ, scale);

        begin();
        // Far out, there's only room for some of the drawings.
        int step = scale < 5 ? 3 : scale < 9 ? 2 : 1;
        float size = Math.max(scale * step * 1.25F, 13);
        for (int cz = minZ; cz <= maxZ; cz++) {
            for (int cx = minX; cx <= maxX; cx++) {
                MapTile tile = MapTile.of(page.tile(cx, cz));
                if (tile.drawing == null || Math.floorMod(cx + (Math.floorMod(cz, step * 2) >= step ? step / 2 : 0), step) != 0 || Math.floorMod(cz, step) != 0) {
                    continue;
                }
                int chance = Mth.murmurHash3Mixer(cx * 73856093 ^ cz * 19349663);
                if (Math.floorMod(chance, 100) >= tile.often || page.roads.containsKey(ChunkPos.asLong(cx, cz))) {
                    continue;
                }
                int cell = tile.drawing.ordinal() * 3 + Math.floorMod(chance >> 8, 3);
                double jitterX = (Math.floorMod(chance >> 12, 100) / 100.0 - 0.5) * scale * 0.4;
                double jitterZ = (Math.floorMod(chance >> 19, 100) / 100.0 - 0.5) * scale * 0.4;
                float u = cell % COLUMNS / (float) COLUMNS;
                float v = cell / COLUMNS / (float) ROWS;
                quad(originX + (cx + 0.5) * scale - size / 2 + jitterX, originZ + (cz + 0.5) * scale - size * 0.62 + jitterZ, size, u, v, u + 1F / COLUMNS, v + 1F / ROWS, 0xF2FFFFFF);
            }
        }
        finish(DRAWINGS);
    }

    private void roads(AtlasPages.Page page, double originX, double originZ, int minX, int maxX, int minZ, int maxZ, float scale) {
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float thick = Mth.clamp(scale * 0.09F, 0.55F, 1.1F);
        for (int cz = minZ; cz <= maxZ; cz++) {
            for (int cx = minX; cx <= maxX; cx++) {
                List<Integer> pieces = page.roads.get(ChunkPos.asLong(cx, cz));
                if (pieces == null) {
                    continue;
                }
                for (int piece : pieces) {
                    dashes(originX, originZ, scale, originX + (cx + ((piece >> 12 & 15) + 0.5) / 16) * scale, originZ + (cz + ((piece >> 8 & 15) + 0.5) / 16) * scale,
                            originX + (cx + ((piece >> 4 & 15) + 0.5) / 16) * scale, originZ + (cz + ((piece & 15) + 0.5) / 16) * scale, thick);
                }
            }
        }
        MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** Dashes are measured from the middle of the world, so they carry on from one chunk to the next. */
    private void dashes(double originX, double originZ, float scale, double x0, double y0, double x1, double y1, float thick) {
        boolean sideways = Math.abs(x1 - x0) >= Math.abs(y1 - y0);
        double length = sideways ? x1 - x0 : y1 - y0;
        if (Math.abs(length) < 0.05) {
            return;
        }
        // Steep roads get longer dashes along their way, which evens out how they look.
        double stretch = Math.hypot(x1 - x0, y1 - y0) / Math.abs(length);
        double every = DASHES / stretch;
        double from = sideways ? x0 - originX : y0 - originZ;
        double low = Math.min(from, from + length);
        double high = Math.max(from, from + length);
        for (double start = Math.floor(low / every) * every; start < high; start += every) {
            double a = Math.max(start, low);
            double b = Math.min(start + DASH / stretch, high);
            if (b - a > 0.05) {
                double t = (a - from) / length;
                double u = (b - from) / length;
                line(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, thick);
            }
        }
    }

    private static boolean isOpenSea(AtlasPages.Page page, int cx, int cz) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                MapTile tile = MapTile.of(page.tile(cx + x, cz + z));
                if (tile != MapTile.WATER && tile != MapTile.DEEP_WATER) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Ships and monsters, far from land. Always the same ones in the same places. */
    private void seaCreatures(AtlasPages.Page page, double originX, double originZ, int minX, int maxX, int minZ, int maxZ, float scale) {
        begin();
        float size = Math.max(scale * 5, 26);
        for (int gz = Math.floorDiv(minZ, 14) - 1; gz <= Math.floorDiv(maxZ, 14) + 1; gz++) {
            for (int gx = Math.floorDiv(minX, 14) - 1; gx <= Math.floorDiv(maxX, 14) + 1; gx++) {
                int chance = Mth.murmurHash3Mixer(gx * 40503 ^ gz * 12289 ^ 77);
                int cx = gx * 14 + Math.floorMod(chance >> 4, 14);
                int cz = gz * 14 + Math.floorMod(chance >> 10, 14);
                if (Math.floorMod(chance >> 16, 10) < 4 || !isOpenSea(page, cx, cz)) {
                    continue;
                }
                float u = Math.floorMod(chance >> 20, 4) / 4F;
                quad(originX + (cx + 0.5) * scale - size / 2, originZ + (cz + 0.5) * scale - size / 2, size, u, 0, u + 0.25F, 1, 0xE8FFFFFF);
            }
        }
        finish(SEA);
    }

    private void line(double x0, double y0, double x1, double y1, float thick) {
        double length = Math.max(Math.hypot(x1 - x0, y1 - y0), 0.01);
        double ax = (x1 - x0) / length * thick;
        double ay = (y1 - y0) / length * thick;
        point(x0 - ay, y0 + ax);
        point(x1 - ay, y1 + ax);
        point(x1 + ay, y1 - ax);
        point(x0 + ay, y0 - ax);
    }

    private void point(double x, double y) {
        buffer.addVertex(matrix, (float) x, (float) y, 0).setColor(ROAD);
    }

    private void begin() {
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private void quad(double x, double y, float size, float u0, float v0, float u1, float v1, int color) {
        float x0 = (float) x;
        float y0 = (float) y;
        buffer.addVertex(matrix, x0, y0, 0).setUv(u0, v0).setColor(color);
        buffer.addVertex(matrix, x0, y0 + size, 0).setUv(u0, v1).setColor(color);
        buffer.addVertex(matrix, x0 + size, y0 + size, 0).setUv(u1, v1).setColor(color);
        buffer.addVertex(matrix, x0 + size, y0, 0).setUv(u1, v0).setColor(color);
    }

    private void finish(ResourceLocation texture) {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            BufferUploader.drawWithShader(mesh);
        }
    }

    public static void mark(GuiGraphics graphics, String kind, int x, int y, int size) {
        int cell = Math.max(Mark.PICTURES.indexOf(kind), 0);
        RenderSystem.enableBlend();
        graphics.blit(MARKS, x, y, size, size, cell % MARK_COLUMNS * 32, cell / MARK_COLUMNS * 32, 32, 32, MARK_COLUMNS * 32, MARK_ROWS * 32);
    }
}
