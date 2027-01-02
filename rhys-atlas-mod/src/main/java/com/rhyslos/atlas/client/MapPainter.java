package com.rhyslos.atlas.client;

import com.mojang.blaze3d.platform.GlStateManager;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Draws a page like someone would by hand: first a bit of shade on the land, then water and coastlines,
 * and then the small drawings from the top down, so the ones in front cover the ones behind. Diagonal lines cover
 * everything nobody has seen, and the dashed roads come last, because you can hear about a road before you've been there.
 */
public final class MapPainter {
    private static final ResourceLocation STRIPES = Atlas.id("textures/gui/map/stripes.png");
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

    /** Land without a shade of its own is a little lighter than the paper, so it looks different from land nobody has seen. */
    private static final int BARE = 0xF2E2B4;
    private static final int SHADE = 0x80;
    /** How many chunks the land goes on past what's known, so it never ends before the edge does. */
    private static final int UNDER = 3;
    /** How big the picture with the diagonal lines is on the screen. */
    private static final double STRIPES_SIZE = 32;
    private static final int DARK = 0x4A3420;
    private static final int DARKEST = 0x50;
    /** How far into the unknown it is before the paper is darkest, and before the lines are strongest. */
    static final float DARK_AFTER = 34;
    private static final float LINES_AFTER = 16;
    private static final int BORDER = 0xB3543A26;
    private static final double BORDER_THICK = 1;
    private static final double BORDER_DASH = 4.2;
    private static final double BORDER_DASHES = 7.5;
    private static final int DASH_PARTS = 4;
    private static final int SEEN = 0xF2FFFFFF;
    private static final int HEARD_ABOUT = 0x70FFFFFF;
    /** How many times a picture can be halved before the parts of it run into each other. */
    private static final int SMALLER = 3;
    private static final int COAST_PIECE = 64;

    /** A picture that's put on the page after the ones above it. */
    private record Piece(double x, double y, float size, int cell) {
    }

    private final Matrix4f matrix;
    /** The part of the map that's on the screen, one chunk at a time, with some extra around it. */
    private int startX;
    private int startZ;
    private int columns;
    private int rows;
    private MapTile[] tiles;
    /** 1 for land that's on the map, and down to 0 for what goes on past the edge. */
    private float[] sure;
    private BufferBuilder buffer;

    private MapPainter(GuiGraphics graphics) {
        this.matrix = graphics.pose().last().pose();
    }

    /** Makes smaller copies of the pictures, so they stay smooth when you zoom out. Done each time an atlas is opened. */
    public static void prepare() {
        for (ResourceLocation picture : List.of(COAST, DRAWINGS, MARKS, SEA, STRIPES)) {
            AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(picture);
            texture.bind();
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, SMALLER);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            texture.setFilter(true, true);
        }
    }

    /**
     * @param bookX  where the picture of the book is
     * @param x      the block in the middle
     * @param scale  how big a chunk is on the screen
     */
    public static void paint(GuiGraphics graphics, AtlasPages.Page page, int bookX, int bookY, int left, int top, int width, int height, double x, double z, float scale) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        new MapPainter(graphics).paint(page, bookX, bookY, left, top, width, height, x / 16, z / 16, scale);
        RenderSystem.disableBlend();
    }

    private void paint(AtlasPages.Page page, int bookX, int bookY, int left, int top, int width, int height, double x, double z, float scale) {
        // Where chunk 0, 0 is on the screen.
        double originX = left + width / 2.0 - x * scale;
        double originZ = top + height / 2.0 - z * scale;
        int minX = Mth.floor((left - originX) / scale) - 2;
        int maxX = Mth.floor((left + width - originX) / scale) + 2;
        int minZ = Mth.floor((top - originZ) / scale) - 2;
        int maxZ = Mth.floor((top + height - originZ) / scale) + 3;

        collect(page, minX - 2, maxX + 2, minZ - 2, maxZ + 2);
        shades(originX, originZ, scale);
        water(originX, originZ, minX, maxX, minZ, maxZ, scale);
        seaCreatures(page, originX, originZ, minX, maxX, minZ, maxZ, scale);
        drawings(page, false, originX, originZ, minX, maxX, minZ, maxZ, scale);
        unknown(Frontier.of(page, minX, maxX, minZ, maxZ, scale), originX, originZ, bookX, bookY, scale);
        drawings(page, true, originX, originZ, minX, maxX, minZ, maxZ, scale);
        roads(page, originX, originZ, minX, maxX, minZ, maxZ, scale);
    }

    private void collect(AtlasPages.Page page, int minX, int maxX, int minZ, int maxZ) {
        startX = minX;
        startZ = minZ;
        columns = maxX - minX + 1;
        rows = maxZ - minZ + 1;
        tiles = new MapTile[columns * rows];
        sure = new float[columns * rows];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = MapTile.of(page.tile(minX + i % columns, minZ + i / columns));
            sure[i] = tiles[i] == MapTile.EMPTY ? 0 : 1;
        }
        for (int ring = 1; ring <= UNDER; ring++) {
            MapTile[] before = tiles.clone();
            for (int i = 0; i < tiles.length; i++) {
                if (before[i] != MapTile.EMPTY) {
                    continue;
                }
                int column = i % columns;
                MapTile next = column > 0 && before[i - 1] != MapTile.EMPTY ? before[i - 1] : column < columns - 1 && before[i + 1] != MapTile.EMPTY ? before[i + 1]
                        : i >= columns && before[i - columns] != MapTile.EMPTY ? before[i - columns] : i < tiles.length - columns ? before[i + columns] : MapTile.EMPTY;
                if (next != MapTile.EMPTY) {
                    tiles[i] = next;
                    sure[i] = 1 - ring / (UNDER + 1F);
                }
            }
        }
    }

    private int index(int cx, int cz) {
        return (cz - startZ) * columns + cx - startX;
    }

    /** Every chunk gets a mix of its own shade and its neighbours', and the shades run into each other like water colours. */
    private void shades(double originX, double originZ, float scale) {
        int[] colors = new int[tiles.length];
        for (int row = 1; row < rows - 1; row++) {
            for (int column = 1; column < columns - 1; column++) {
                float red = 0;
                float green = 0;
                float blue = 0;
                float total = 0;
                for (int z = -1; z <= 1; z++) {
                    for (int x = -1; x <= 1; x++) {
                        int i = (row + z) * columns + column + x;
                        if (tiles[i] == MapTile.EMPTY || tiles[i] == MapTile.VOID) {
                            continue;
                        }
                        int color = tiles[i].color == 0 ? BARE : tiles[i].color;
                        float weight = (2 - Math.abs(x)) * (2 - Math.abs(z)) / 16F * sure[i];
                        red += (color >> 16 & 255) * weight;
                        green += (color >> 8 & 255) * weight;
                        blue += (color & 255) * weight;
                        total += weight;
                    }
                }
                colors[row * columns + column] = total < 0.001F ? BARE : (int) (SHADE * total) << 24 | (int) (red / total) << 16 | (int) (green / total) << 8 | (int) (blue / total);
            }
        }
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int row = 1; row < rows - 2; row++) {
            for (int column = 1; column < columns - 2; column++) {
                int i = row * columns + column;
                shade(originX + (startX + column + 0.5) * scale, originZ + (startZ + row + 0.5) * scale, scale, colors[i], colors[i + 1], colors[i + columns], colors[i + columns + 1]);
            }
        }
        finishColors();
    }

    /** A square with its own colour in each corner. Nothing is drawn if all of them are see-through. */
    private void shade(double x, double y, float size, int topLeft, int topRight, int bottomLeft, int bottomRight) {
        if (((topLeft | topRight | bottomLeft | bottomRight) & 0xFF000000) == 0) {
            return;
        }
        float x0 = (float) x;
        float y0 = (float) y;
        buffer.addVertex(matrix, x0, y0, 0).setColor(topLeft);
        buffer.addVertex(matrix, x0, y0 + size, 0).setColor(bottomLeft);
        buffer.addVertex(matrix, x0 + size, y0 + size, 0).setColor(bottomRight);
        buffer.addVertex(matrix, x0 + size, y0, 0).setColor(topRight);
    }

    private void water(double originX, double originZ, int minX, int maxX, int minZ, int maxZ, float scale) {
        // The smaller copies of the picture need a bit of distance to the piece next to the one that's drawn.
        double onScreen = scale * Minecraft.getInstance().getWindow().getGuiScale();
        int smaller = Mth.clamp(Mth.ceil(Math.log(COAST_PIECE / onScreen) / Math.log(2)), 0, SMALLER);
        float inset = 0.5F * (1 << smaller) / COAST_PIECE / 4;
        begin();
        for (int cz = minZ; cz <= maxZ; cz++) {
            for (int cx = minX; cx <= maxX; cx++) {
                int shape = 0;
                float clear = 0;
                for (int i = 0; i < 4; i++) {
                    int at = index(cx + (i & 1), cz + (i >> 1));
                    if (tiles[at] == MapTile.WATER || tiles[at] == MapTile.DEEP_WATER) {
                        shape |= 1 << i;
                    }
                    clear = Math.max(clear, sure[at]);
                }
                if (shape != 0) {
                    float u = shape % 4 / 4F;
                    float v = shape / 4 / 4F;
                    quad(originX + (cx + 0.5) * scale, originZ + (cz + 0.5) * scale, scale, u + inset, v + inset, u + 0.25F - inset, v + 0.25F - inset, (int) (255 * clear) << 24 | 0xFFFFFF);
                }
            }
        }
        finish(COAST);
    }

    /** @param heard only the land someone has told about, which is faint and lies on top of the diagonal lines */
    private void drawings(AtlasPages.Page page, boolean heard, double originX, double originZ, int minX, int maxX, int minZ, int maxZ, float scale) {
        // Far out, there's only room for some of the drawings.
        int step = scale < 5 ? 3 : scale < 9 ? 2 : 1;
        float normal = Math.max(scale * step * 1.25F, 13);
        // Nothing is drawn on top of a place, so the places are easy to find.
        List<double[]> places = new ArrayList<>();
        for (Mark mark : page.marks) {
            int cx = mark.x() >> 4;
            int cz = mark.z() >> 4;
            if (cx >= minX && cx <= maxX && cz >= minZ && cz <= maxZ) {
                places.add(new double[]{originX + mark.x() / 16.0 * scale, originZ + mark.z() / 16.0 * scale});
            }
        }
        List<Piece> pieces = new ArrayList<>();
        for (int cz = minZ; cz <= maxZ; cz++) {
            if (Math.floorMod(cz, step) != 0) {
                continue;
            }
            for (int cx = minX; cx <= maxX; cx++) {
                int at = index(cx, cz);
                MapTile tile = tiles[at];
                if (tile.drawing == null || sure[at] < 1 || page.isSeen(cx, cz) == heard || Math.floorMod(cx + (Math.floorMod(cz, step * 2) >= step ? step / 2 : 0), step) != 0) {
                    continue;
                }
                int chance = Mth.murmurHash3Mixer(cx * 73856093 ^ cz * 19349663);
                if (Math.floorMod(chance, 100) >= tile.often || page.roads.containsKey(ChunkPos.asLong(cx, cz))) {
                    continue;
                }
                double x = originX + (cx + 0.5 + (Math.floorMod(chance >> 12, 100) / 100.0 - 0.5) * step * 0.6) * scale;
                double y = originZ + (cz + 0.5 + (Math.floorMod(chance >> 19, 100) / 100.0 - 0.5) * step * 0.6) * scale;
                if (places.stream().noneMatch(place -> Math.abs(place[0] - x) < 11 && Math.abs(place[1] - y) < 10)) {
                    float size = normal * (0.88F + Math.floorMod(chance >> 5, 25) / 100F);
                    pieces.add(new Piece(x - size / 2, y - size * 0.62, size, tile.drawing.ordinal() * 3 + Math.floorMod(chance >> 8, 3)));
                }
            }
        }
        // Small ones behind big ones would look wrong if they were sorted by where they begin.
        pieces.sort(Comparator.comparingDouble(piece -> piece.y + piece.size * 0.62));
        begin();
        for (Piece piece : pieces) {
            float u = piece.cell % COLUMNS / (float) COLUMNS;
            float v = piece.cell / COLUMNS / (float) ROWS;
            quad(piece.x, piece.y, piece.size, u, v, u + 1F / COLUMNS, v + 1F / ROWS, heard ? HEARD_ABOUT : SEEN);
        }
        finish(DRAWINGS);
    }

    /**
     * Covers everything nobody has seen with clean paper, which gets darker and fills up with diagonal lines further in.
     * A dashed line goes along the edge.
     *
     * @param bookX where the picture of the book is, so the clean paper is the same as the paper below
     */
    private void unknown(Frontier edge, double originX, double originZ, int bookX, int bookY, float scale) {
        int count = edge.columns * edge.rows;
        float[] cover = new float[count];
        for (int i = 0; i < count; i++) {
            cover[i] = Mth.clamp(0.5F + (0.5F - edge.known[i]) * edge.sharp, 0, 1);
        }
        double x0 = originX + edge.startX * (double) scale;
        double y0 = originZ + edge.startZ * (double) scale;

        begin();
        mesh(edge, x0, y0, bookX, bookY, (x, y) -> new float[]{(float) ((x - bookX) / 512), (float) ((y - bookY) / 256)}, i -> (int) (255 * cover[i]) << 24 | 0xFFFFFF);
        finish(AtlasScreen.BOOK);

        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int[] colors = new int[count];
        for (int i = 0; i < count; i++) {
            colors[i] = (int) (DARKEST * cover[i] * (0.25F + 0.75F * ease(edge.away[i] / DARK_AFTER))) << 24 | DARK;
        }
        for (int row = 0; row < edge.rows - 1; row++) {
            for (int column = 0; column < edge.columns - 1; column++) {
                if (isOutside(x0 + column * edge.step, y0 + row * edge.step, edge.step, bookX, bookY)) {
                    continue;
                }
                int i = row * edge.columns + column;
                shade(x0 + column * edge.step, y0 + row * edge.step, edge.step, colors[i], colors[i + 1], colors[i + edge.columns], colors[i + edge.columns + 1]);
            }
        }
        finishColors();

        // The lines lie still on the land when the map is moved.
        double lineX = originX + Math.floor((bookX - originX) / STRIPES_SIZE) * STRIPES_SIZE;
        double lineY = originZ + Math.floor((bookY - originZ) / STRIPES_SIZE) * STRIPES_SIZE;
        begin();
        mesh(edge, x0, y0, bookX, bookY, (x, y) -> new float[]{(float) ((x - lineX) / STRIPES_SIZE), (float) ((y - lineY) / STRIPES_SIZE)},
                i -> (int) (255 * cover[i] * ease(edge.away[i] / LINES_AFTER)) << 24 | 0xFFFFFF);
        finish(STRIPES);

        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Frontier.Line line : edge.lines) {
            for (double from = line.anchor() - Math.ceil(line.anchor() / BORDER_DASHES) * BORDER_DASHES; from < line.length(); from += BORDER_DASHES) {
                double start = Math.max(from, 0);
                double end = Math.min(from + BORDER_DASH, line.length());
                if (end - start > 0.3) {
                    dash(line, originX, originZ, start, end);
                }
            }
        }
        finishColors();
    }

    /** One dash that bends with the line. */
    private void dash(Frontier.Line line, double originX, double originZ, double start, double end) {
        double[] before = null;
        for (int i = 0; i <= DASH_PARTS; i++) {
            double at = start + (end - start) * i / DASH_PARTS;
            double[] a = line.at(Math.max(at - 1, 0));
            double[] b = line.at(Math.min(at + 1, line.length()));
            double[] middle = line.at(at);
            double length = Math.max(Math.hypot(b[0] - a[0], b[1] - a[1]), 0.001);
            double sideX = -(b[1] - a[1]) / length * BORDER_THICK / 2;
            double sideY = (b[0] - a[0]) / length * BORDER_THICK / 2;
            double x = originX + middle[0];
            double y = originZ + middle[1];
            double[] now = {x + sideX, y + sideY, x - sideX, y - sideY};
            if (before != null) {
                buffer.addVertex(matrix, (float) before[0], (float) before[1], 0).setColor(BORDER);
                buffer.addVertex(matrix, (float) now[0], (float) now[1], 0).setColor(BORDER);
                buffer.addVertex(matrix, (float) now[2], (float) now[3], 0).setColor(BORDER);
                buffer.addVertex(matrix, (float) before[2], (float) before[3], 0).setColor(BORDER);
            }
            before = now;
        }
    }

    private interface Place {
        float[] of(double x, double y);
    }

    /** Stretches a picture over the whole map, with its own colour in each point. */
    private void mesh(Frontier edge, double x0, double y0, int bookX, int bookY, Place picture, IntUnaryOperator color) {
        for (int row = 0; row < edge.rows - 1; row++) {
            for (int column = 0; column < edge.columns - 1; column++) {
                if (isOutside(x0 + column * edge.step, y0 + row * edge.step, edge.step, bookX, bookY)) {
                    continue;
                }
                int i = row * edge.columns + column;
                int[] corners = {color.applyAsInt(i), color.applyAsInt(i + edge.columns), color.applyAsInt(i + edge.columns + 1), color.applyAsInt(i + 1)};
                if (((corners[0] | corners[1] | corners[2] | corners[3]) & 0xFF000000) == 0) {
                    continue;
                }
                for (int corner = 0; corner < 4; corner++) {
                    double x = x0 + (column + (corner >> 1)) * edge.step;
                    double y = y0 + (row + (corner == 1 || corner == 2 ? 1 : 0)) * edge.step;
                    float[] uv = picture.of(x, y);
                    buffer.addVertex(matrix, (float) x, (float) y, 0).setUv(uv[0], uv[1]).setColor(corners[corner]);
                }
            }
        }
    }

    /** Whether a square is beside the book, where nothing can be seen. */
    private static boolean isOutside(double x, double y, float size, int bookX, int bookY) {
        return x + size < bookX || y + size < bookY || x > bookX + AtlasScreen.WIDTH || y > bookY + AtlasScreen.HEIGHT;
    }

    private static float ease(double part) {
        float t = (float) Mth.clamp(part, 0, 1);
        return t * t * (3 - 2 * t);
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
        finishColors();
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

    private void finishColors() {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
        }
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
