package com.rhyslos.atlas.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.rhyslos.atlas.Atlas;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.map.Mark;
import com.rhyslos.atlas.map.Messages;
import com.rhyslos.atlas.party.PartyMessages;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** The open book. Drag to move, scroll to zoom, and right-click to make a mark. */
public class AtlasScreen extends Screen {
    private static final ResourceLocation BOOK = Atlas.id("textures/gui/book.png");
    private static final ResourceLocation CENTER = Atlas.id("textures/gui/center.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 212;
    private static final int EDGE = 16;
    private static final ResourceLocation FRAME = Atlas.id("textures/gui/frame.png");
    private static final int INK = 0xFF3A2416;
    /** Important places were written in red. */
    private static final int RED = 0xFF8A2418;
    private static final int PAPER = 0xD8DEC596;
    private static final Style LETTERS = Style.EMPTY.withFont(Atlas.id("old"));
    private static final Style CAPITALS = Style.EMPTY.withFont(Atlas.id("old_capitals"));
    private static final float[] SCALES = {2, 3, 4, 6, 8, 12, 16, 24, 32};

    private final UUID atlas;
    private ResourceLocation dimension;
    private int left;
    private int top;
    private double x;
    private double z;
    private static int zoom = 4;
    /** New marks start with what you chose the last time. */
    private static boolean shareNext;

    /** The mark that's being made or changed, or null. */
    private Mark editing;
    private EditBox name;
    private Button done;
    private Button remove;

    public AtlasScreen(UUID atlas) {
        super(Component.translatable("item.rhys_atlas.atlas"));
        this.atlas = atlas;
    }

    @Override
    protected void init() {
        MapPainter.prepare();
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (dimension == null && minecraft.level != null) {
            turnTo(minecraft.level.dimension().location());
        }
        String written = name == null ? "" : name.getValue();
        name = new EditBox(font, 0, 0, 110, 16, Component.translatable("screen.rhys_atlas.name"));
        name.setMaxLength(Mark.LONGEST_NAME);
        name.setHint(Component.translatable("screen.rhys_atlas.name"));
        name.setValue(written);
        done = Button.builder(Component.translatable("gui.done"), button -> save()).size(53, 16).build();
        remove = Button.builder(Component.translatable("screen.rhys_atlas.remove"), button -> remove()).size(53, 16).build();
        // Comes first, so it ends up behind the text field and the buttons.
        addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> {
            if (editing != null) {
                renderEditor(graphics, mouseX, mouseY);
            }
        });
        addRenderableWidget(name);
        addRenderableWidget(done);
        addRenderableWidget(remove);
        showEditor();
    }

    private AtlasPages.Page page() {
        return AtlasPages.page(atlas, dimension);
    }

    private boolean isHere() {
        return minecraft != null && minecraft.level != null && minecraft.level.dimension().location().equals(dimension);
    }

    private void turnTo(ResourceLocation world) {
        dimension = world;
        editing = null;
        center();
        PacketDistributor.sendToServer(new Messages.Open(atlas, dimension, page().changes, page().markChanges));
    }

    /** On yourself, or on a mark or the middle of the world when you're somewhere else. */
    private void center() {
        if (isHere() && minecraft.player != null) {
            x = minecraft.player.getX();
            z = minecraft.player.getZ();
        } else if (!page().marks.isEmpty()) {
            x = page().marks.getFirst().x();
            z = page().marks.getFirst().z();
        } else {
            x = 0;
            z = 0;
        }
    }

    public void look(double x, double z, int zoom) {
        this.x = x;
        this.z = z;
        AtlasScreen.zoom = zoom;
    }

    private float scale() {
        return SCALES[zoom];
    }

    private double screenX(double blockX) {
        return left + WIDTH / 2.0 + (blockX - x) / 16 * scale();
    }

    private double screenZ(double blockZ) {
        return top + HEIGHT / 2.0 + (blockZ - z) / 16 * scale();
    }

    private boolean isOnPaper(double mouseX, double mouseY) {
        return mouseX >= left + EDGE && mouseX < left + WIDTH - EDGE && mouseY >= top + EDGE && mouseY < top + HEIGHT - EDGE;
    }

    private Mark markAt(double mouseX, double mouseY) {
        if (!isOnPaper(mouseX, mouseY)) {
            return null;
        }
        List<Mark> marks = page().marks;
        for (int i = marks.size() - 1; i >= 0; i--) {
            if (Math.abs(screenX(marks.get(i).x()) - mouseX) <= 7 && Math.abs(screenZ(marks.get(i).z()) - mouseY) <= 7) {
                return marks.get(i);
            }
        }
        return null;
    }

    private PartyMessages.Mate mateAt(double mouseX, double mouseY) {
        return !isOnPaper(mouseX, mouseY) ? null : PartyClient.mates().stream().filter(mate -> mate.world().equals(dimension)
                && Math.abs(screenX(PartyClient.position(mate)[0]) - mouseX) <= 6 && Math.abs(screenZ(PartyClient.position(mate)[1]) - mouseY) <= 6).findFirst().orElse(null);
    }

    // Drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.blit(BOOK, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
        AtlasPages.Page page = page();
        graphics.enableScissor(left + EDGE, top + EDGE, left + WIDTH - EDGE, top + HEIGHT - EDGE);
        MapPainter.paint(graphics, page, left + EDGE, top + EDGE, WIDTH - EDGE * 2, HEIGHT - EDGE * 2, x, z, scale());
        if (page.tiles.isEmpty()) {
            Component empty = Component.translatable("screen.rhys_atlas.empty").withStyle(LETTERS);
            label(graphics, empty, left + WIDTH / 4.0, top + HEIGHT / 2.0 - 4, INK);
        }
        for (Mark mark : page.marks) {
            // Smaller far out, so they don't cover the land around them.
            int size = Math.round((mark.isOwn() ? 13 : mark.kind().equals("village") ? 21 : 17) * Mth.clamp(scale() / 6, 0.6F, 1));
            MapPainter.mark(graphics, mark.kind(), (int) Math.round(screenX(mark.x())) - size / 2, (int) Math.round(screenZ(mark.z())) - size / 2, size);
        }
        for (Mark mark : page.marks) {
            if (!mark.name().isEmpty() && (scale() >= 6 || !mark.isOwn() && scale() >= 3)) {
                label(graphics, Component.literal(mark.name()).withStyle(mark.isOwn() ? LETTERS : CAPITALS), screenX(mark.x()), screenZ(mark.z()) + (mark.isOwn() ? 7 : 10), mark.isOwn() ? INK : RED);
            }
        }
        if (editing != null && editing.key().isEmpty()) {
            MapPainter.mark(graphics, editing.kind(), (int) Math.round(screenX(editing.x())) - 6, (int) Math.round(screenZ(editing.z())) - 6, 13);
        }
        for (PartyMessages.Mate mate : PartyClient.mates()) {
            if (mate.world().equals(dimension)) {
                double[] at = PartyClient.position(mate);
                int headX = (int) Math.round(screenX(at[0])) - 5;
                int headY = (int) Math.round(screenZ(at[1])) - 5;
                graphics.fill(headX - 1, headY - 1, headX + 11, headY + 11, INK);
                PartyClient.head(graphics, mate.id(), headX, headY, 10);
                if (scale() >= 6) {
                    label(graphics, Component.literal(mate.name()).withStyle(LETTERS), screenX(at[0]), screenZ(at[1]) + 7, INK);
                }
            }
        }
        if (isHere() && minecraft.player != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(screenX(Mth.lerp(partialTick, minecraft.player.xo, minecraft.player.getX())), screenZ(Mth.lerp(partialTick, minecraft.player.zo, minecraft.player.getZ())), 0);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getViewYRot(partialTick) + 180));
            MapPainter.mark(graphics, "player", -5, -5, 10);
            graphics.pose().popPose();
        }
        // The fold between the pages stays dark, also where there's something drawn.
        int middle = left + WIDTH / 2;
        for (int i = 0; i < 9; i++) {
            int shade = (int) (70 * (1 - i / 9.0) * (1 - i / 9.0)) << 24 | 0x2A1A0E;
            graphics.fill(middle + i, top + EDGE, middle + i + 1, top + HEIGHT - EDGE, shade);
            graphics.fill(middle - i - 1, top + EDGE, middle - i, top + HEIGHT - EDGE, shade);
        }
        graphics.disableScissor();
        RenderSystem.enableBlend();
        graphics.blit(FRAME, left, top, WIDTH, HEIGHT, 0, 0, WIDTH * 2, HEIGHT * 2, 1024, 512);
        RenderSystem.disableBlend();
    }

    private void label(GuiGraphics graphics, Component text, double centerX, double y, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - font.width(text) / 2.0, y, 0);
        // The paper is scraped clean around the letters, so they can be read on top of a forest.
        for (int i = 0; i < 9; i++) {
            if (i != 4) {
                graphics.pose().pushPose();
                graphics.pose().translate((i % 3 - 1) * 0.8, (i / 3 - 1) * 0.8, 0);
                graphics.drawString(font, text, 0, 0, PAPER, false);
                graphics.pose().popPose();
            }
        }
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    /** The bookmarks on the right side: back to yourself, and one for each world. */
    private int bookmarkAt(double mouseX, double mouseY) {
        int index = (int) Math.floor((mouseY - top - 16) / 22);
        int count = AtlasPages.worlds(atlas).size() > 1 ? AtlasPages.worlds(atlas).size() + 1 : 1;
        return mouseX >= left + WIDTH - 1 && mouseX < left + WIDTH + 21 && index >= 0 && index < count && mouseY - top - 16 - index * 22 < 18 ? index : -1;
    }

    private static Component worldName(ResourceLocation world) {
        return Component.translatableWithFallback("world.rhys_atlas." + world.getPath(), world.getPath().replace('_', ' '));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<ResourceLocation> worlds = AtlasPages.worlds(atlas);
        int hovered = bookmarkAt(mouseX, mouseY);
        for (int i = 0; i < (worlds.size() > 1 ? worlds.size() + 1 : 1); i++) {
            int y = top + 16 + i * 22;
            boolean open = i > 0 && worlds.get(i - 1).equals(dimension);
            int out = open || hovered == i ? 21 : 18;
            graphics.fill(left + WIDTH - 1, y, left + WIDTH - 1 + out, y + 18, 0xFF2A1A0E);
            graphics.fill(left + WIDTH - 1, y + 1, left + WIDTH - 2 + out, y + 17, open ? 0xFFB8483A : i == 0 ? 0xFFD8B86A : 0xFF8A5A3A);
            if (i == 0) {
                graphics.blit(CENTER, left + WIDTH + 1, y + 1, 0, 0, 16, 16, 16, 16);
            } else {
                graphics.drawString(font, worldName(worlds.get(i - 1)).getString().substring(0, 1).toUpperCase(Locale.ROOT), left + WIDTH + 6, y + 5, 0xFFF3E6C8, false);
            }
        }
        if (editing != null) {
            return;
        }
        Mark mark = markAt(mouseX, mouseY);
        PartyMessages.Mate mate = mateAt(mouseX, mouseY);
        if (mate != null) {
            graphics.renderTooltip(font, Component.literal(mate.name()), mouseX, mouseY);
        } else if (hovered >= 0) {
            graphics.renderTooltip(font, hovered == 0 ? Component.translatable("screen.rhys_atlas.center") : worldName(worlds.get(hovered - 1)), mouseX, mouseY);
        } else if (mark != null && !mark.name().isEmpty()) {
            List<Component> about = new ArrayList<>(List.of(Component.literal(mark.name())));
            if (mark.shared()) {
                about.add(Component.translatable("screen.rhys_atlas.is_shared").withStyle(ChatFormatting.GRAY));
            }
            graphics.renderComponentTooltip(font, about, mouseX, mouseY);
        }
    }

    // Making marks

    private int editorX() {
        return Mth.clamp((int) screenX(editing.x()) + 12, left + EDGE, left + WIDTH - EDGE - 122);
    }

    private int editorY() {
        return Mth.clamp((int) screenZ(editing.z()) - 30, top + EDGE, top + HEIGHT - EDGE - editorHeight());
    }

    /** There's only something to choose in a party that doesn't share everything already. */
    private static boolean canShare() {
        return !PartyClient.overview().party().isEmpty() && AtlasConfig.SHARING.get() != AtlasConfig.Sharing.PARTY;
    }

    private static int editorHeight() {
        return canShare() ? 96 : 82;
    }

    private boolean isOnShare(double mouseX, double mouseY) {
        return canShare() && mouseX >= editorX() + 6 && mouseX < editorX() + 116 && mouseY >= editorY() + 60 && mouseY < editorY() + 73;
    }

    private void showEditor() {
        boolean open = editing != null;
        name.visible = open;
        done.visible = open;
        remove.visible = open;
        if (open) {
            name.setPosition(editorX() + 6, editorY() + 6);
            done.setPosition(editorX() + 6, editorY() + editorHeight() - 22);
            remove.setPosition(editorX() + 63, editorY() + editorHeight() - 22);
            remove.setMessage(Component.translatable(editing.key().isEmpty() ? "gui.cancel" : "screen.rhys_atlas.remove"));
        }
    }

    public void edit(Mark mark) {
        editing = mark;
        name.setValue(mark.name());
        showEditor();
        setFocused(name);
    }

    private void save() {
        PacketDistributor.sendToServer(new Messages.SetMark(atlas, dimension, editing.withName(name.getValue())));
        stopEditing();
    }

    private void remove() {
        if (!editing.key().isEmpty()) {
            PacketDistributor.sendToServer(new Messages.RemoveMark(atlas, dimension, editing.key()));
        }
        stopEditing();
    }

    private void stopEditing() {
        editing = null;
        showEditor();
        setFocused(null);
    }

    private int pictureAt(double mouseX, double mouseY) {
        int column = (int) Math.floor((mouseX - editorX() - 6) / 22);
        int row = (int) Math.floor((mouseY - editorY() - 25) / 17);
        return column >= 0 && column < 5 && row >= 0 && row < 2 ? row * 5 + column : -1;
    }

    private void renderEditor(GuiGraphics graphics, int mouseX, int mouseY) {
        int ex = editorX();
        int ey = editorY();
        graphics.fill(ex, ey, ex + 122, ey + editorHeight(), 0xFFDEC596);
        graphics.renderOutline(ex, ey, 122, editorHeight(), INK);
        if (canShare()) {
            graphics.renderOutline(ex + 7, ey + 62, 9, 9, isOnShare(mouseX, mouseY) ? RED : INK);
            if (editing.shared()) {
                graphics.fill(ex + 9, ey + 64, ex + 14, ey + 69, RED);
            }
            graphics.drawString(font, Component.translatable("screen.rhys_atlas.share").withStyle(LETTERS), ex + 20, ey + 63, INK, false);
        }
        for (int i = 0; i < Mark.KINDS.size(); i++) {
            int px = ex + 6 + i % 5 * 22;
            int py = ey + 25 + i / 5 * 17;
            if (Mark.KINDS.get(i).equals(editing.kind())) {
                graphics.fill(px, py, px + 20, py + 16, 0x60B8483A);
            } else if (pictureAt(mouseX, mouseY) == i) {
                graphics.fill(px, py, px + 20, py + 16, 0x40422C1C);
            }
            MapPainter.mark(graphics, Mark.KINDS.get(i), px + 3, py + 1, 14);
        }
    }

    // Mouse and keys

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (editing != null) {
            int picture = pictureAt(mouseX, mouseY);
            if (picture >= 0) {
                editing = editing.withKind(Mark.KINDS.get(picture));
                return true;
            }
            if (isOnShare(mouseX, mouseY)) {
                editing = editing.withShared(!editing.shared());
                shareNext = editing.shared();
                return true;
            }
            boolean inside = mouseX >= editorX() && mouseX < editorX() + 122 && mouseY >= editorY() && mouseY < editorY() + editorHeight();
            if (!inside) {
                stopEditing();
            }
            return true;
        }
        int bookmark = bookmarkAt(mouseX, mouseY);
        if (bookmark == 0) {
            if (!isHere()) {
                turnTo(minecraft.level.dimension().location());
            }
            center();
            return true;
        }
        if (bookmark > 0) {
            turnTo(AtlasPages.worlds(atlas).get(bookmark - 1));
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && isOnPaper(mouseX, mouseY)) {
            Mark mark = markAt(mouseX, mouseY);
            if (mark == null) {
                edit(new Mark("", Mark.KINDS.getFirst(), "", Mth.floor(x + (mouseX - left - WIDTH / 2.0) * 16 / scale()), Mth.floor(z + (mouseY - top - HEIGHT / 2.0) * 16 / scale())).withShared(shareNext && canShare()));
            } else if (mark.isOwn()) {
                edit(mark);
            }
            return true;
        }
        return isOnPaper(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (super.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (button == 0 && editing == null) {
            x -= dragX * 16 / scale();
            z -= dragY * 16 / scale();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (editing != null) {
            return true;
        }
        double atX = (mouseX - left - WIDTH / 2.0) * 16;
        double atZ = (mouseY - top - HEIGHT / 2.0) * 16;
        double blockX = x + atX / scale();
        double blockZ = z + atZ / scale();
        zoom = Mth.clamp(zoom + (int) Math.signum(scrollY), 0, SCALES.length - 1);
        // What's under the mouse stays under the mouse.
        x = blockX - atX / scale();
        z = blockZ - atZ / scale();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (editing != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                save();
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                stopEditing();
                return true;
            }
            return super.keyPressed(key, scan, modifiers);
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new Messages.Close());
        PartyClient.forgetMates();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
