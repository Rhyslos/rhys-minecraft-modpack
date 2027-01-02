package com.rhyslos.music.client;

import com.rhyslos.music.songs.Groups;
import com.rhyslos.music.songs.Messages;
import com.rhyslos.music.songs.SongServer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Pick a song on the left, and tick where it plays on the right. Only for those who run the server. */
public class SetUpScreen extends Screen {
    private static final int HEIGHT = 236;
    private static final int LIST_TOP = 62;
    private static final int PLACES_TOP = 66;
    private static final int BOTTOM = 202;
    private static final int ROW = 14;
    private static final int ROWS = (BOTTOM - LIST_TOP - 2) / ROW;
    private static final int PLACE_ROW = 11;
    private static final int PLACE_ROWS = (BOTTOM - PLACES_TOP - 2) / PLACE_ROW;
    private static final int ICON = 14;

    private enum Kind {
        HEADING, PLACE, ADD
    }

    /** Something on the right side, and where it is. */
    private record Item(Kind kind, String id, Component name, int row, int column, int columns) {
    }

    private int panelWidth;
    private int left;
    private int top;
    private int middle;
    private int songScroll;
    private int placeScroll;
    private String searched = "";
    private String searchedBiome = "";
    private String selected;
    private boolean unusedOnly;
    /** Choosing one particular biome, instead of all the usual places. */
    private boolean adding;
    private Button listen;
    private Button turnOn;
    private VolumeSlider volume;

    public SetUpScreen() {
        super(Component.translatable("screen.rhys_music.set_up"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 6, 420);
        left = (width - panelWidth) / 2;
        top = Math.max((height - HEIGHT) / 2, 0);
        middle = panelWidth * 2 / 5;
        if (selected == null && !SongFiles.songs().isEmpty()) {
            selected = SongFiles.songs().getFirst().id();
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose()).bounds(left + panelWidth - 58, top + 5, 50, 16).build());
        if (SongServer.library() != null) {
            addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.open_folder"), button -> Util.getPlatform().openPath(SongServer.library().folder())).bounds(left + panelWidth - 154, top + 5, 92, 16).build());
        }
        EditBox search = new EditBox(font, left + 8, top + 26, middle - 14, 16, Component.translatable("screen.rhys_music.search"));
        search.setHint(Component.translatable("screen.rhys_music.search"));
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            songScroll = 0;
        });
        addRenderableWidget(search);
        int half = (middle - 16) / 3;
        Button all = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.all"), button -> showUnused(false)).bounds(left + 8, top + 45, half, 14).build());
        Button unused = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.unused_only"), button -> showUnused(true)).bounds(left + 10 + half, top + 45, middle - 16 - half, 14).build());
        all.active = unusedOnly;
        unused.active = !unusedOnly;

        if (adding) {
            int back = 40;
            EditBox biome = new EditBox(font, left + middle + 6, top + 46, panelWidth - middle - 20 - back, 16, Component.translatable("screen.rhys_music.search_biome"));
            biome.setHint(Component.translatable("screen.rhys_music.search_biome"));
            biome.setValue(searchedBiome);
            biome.setResponder(text -> {
                searchedBiome = text;
                placeScroll = 0;
            });
            addRenderableWidget(biome);
            setInitialFocus(biome);
            addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> choose(false)).bounds(left + panelWidth - 12 - back, top + 46, back, 16).build());
        }

        int y = top + BOTTOM + 7;
        listen = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.listen"), button -> listen(SongPlayer.playing() == null ? selected : SongPlayer.playing().id())).bounds(left + 12, y, 42, 16).build());
        volume = addRenderableWidget(new VolumeSlider(left + panelWidth - 80, y, 68, 16));
        turnOn = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.turn_on"), button -> SongPlayer.unmute()).bounds(left + panelWidth - 80, y, 68, 16).build());
        tick();
    }

    private void showUnused(boolean only) {
        unusedOnly = only;
        songScroll = 0;
        rebuildWidgets();
    }

    private void choose(boolean biome) {
        adding = biome;
        searchedBiome = "";
        placeScroll = 0;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        boolean muted = SongPlayer.isMuted();
        listen.visible = !muted;
        volume.visible = !muted;
        turnOn.visible = muted;
        listen.setMessage(Component.translatable(SongPlayer.playing() != null ? "screen.rhys_music.stop" : "screen.rhys_music.listen"));
        listen.active = SongPlayer.playing() != null || selected != null && SongFiles.isReady(selected);
    }

    /** Starts a song, or stops it if it's the one that's playing. */
    private void listen(String song) {
        if (song == null) {
            return;
        }
        if (SongPlayer.playing() != null && SongPlayer.playing().id().equals(song)) {
            SongPlayer.quiet();
        } else {
            SongPlayer.pick(song);
        }
        tick();
    }

    private List<Messages.Song> shown() {
        String text = searched.toLowerCase(Locale.ROOT);
        return SongFiles.songs().stream().filter(song -> song.name().toLowerCase(Locale.ROOT).contains(text) && (!unusedOnly || song.places().isEmpty())).toList();
    }

    private Messages.Song song() {
        return selected == null ? null : SongFiles.song(selected);
    }

    /** Everything on the right side, in as many columns as there's room for. */
    private List<Item> items() {
        List<Item> items = new ArrayList<>();
        Messages.Song song = song();
        if (song == null) {
            return items;
        }
        if (adding) {
            String text = searchedBiome.toLowerCase(Locale.ROOT);
            add(items, biomes().stream().filter(choice -> choice.name.getString().toLowerCase(Locale.ROOT).contains(text)).toList(), columns(104));
            return items;
        }
        heading(items, "screen.rhys_music.special");
        add(items, Groups.SPECIAL.stream().map(SetUpScreen::place).toList(), columns(72));
        heading(items, "screen.rhys_music.kinds");
        add(items, Groups.BIOMES.stream().map(SetUpScreen::place).toList(), columns(72));
        heading(items, "screen.rhys_music.single");
        List<Item> single = new ArrayList<>(song.places().stream().filter(place -> !place.equals(Groups.MENU) && !place.equals(Groups.KNOWN) && !Groups.SPECIAL.contains(place) && !Groups.BIOMES.contains(place)).map(SetUpScreen::place).toList());
        single.add(new Item(Kind.ADD, null, Component.translatable("screen.rhys_music.add_biome"), 0, 0, 1));
        add(items, single, columns(104));
        return items;
    }

    private int columns(int wide) {
        return Math.max((panelWidth - middle - 18) / wide, 1);
    }

    private static Item place(String place) {
        return new Item(Kind.PLACE, place, Look.place(place), 0, 0, 1);
    }

    private static int nextRow(List<Item> items) {
        return items.isEmpty() ? 0 : items.getLast().row + 1;
    }

    private static void heading(List<Item> items, String text) {
        items.add(new Item(Kind.HEADING, null, Component.translatable(text), nextRow(items), 0, 1));
    }

    private static void add(List<Item> items, List<Item> more, int columns) {
        int first = nextRow(items);
        for (int i = 0; i < more.size(); i++) {
            Item item = more.get(i);
            items.add(new Item(item.kind, item.id, item.name, first + i / columns, i % columns, columns));
        }
    }

    private List<Item> biomes() {
        if (minecraft == null || minecraft.level == null) {
            return List.of();
        }
        return minecraft.level.registryAccess().registryOrThrow(Registries.BIOME).keySet().stream().map(id -> place(id.toString())).sorted(Comparator.comparing(item -> item.name.getString())).toList();
    }

    private int itemWidth(Item item) {
        return (panelWidth - middle - 18) / item.columns;
    }

    private int itemX(Item item) {
        return left + middle + 6 + item.column * itemWidth(item);
    }

    /** Where the second of the two boxes at the top begins. */
    private int knownX() {
        return left + middle + 4 + (panelWidth - middle - 16) * 2 / 5;
    }

    /** The main menu, or that everyone knows the song from the start. Null when the mouse isn't on any of them. */
    private String topBox(double mouseX, double mouseY) {
        boolean over = !adding && song() != null && mouseX >= left + middle + 4 && mouseX < left + panelWidth - 12 && mouseY >= top + 50 && mouseY < top + 63;
        return !over ? null : mouseX < knownX() ? Groups.MENU : Groups.KNOWN;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 8, top + 9, Look.TEXT);
        renderSongs(graphics, mouseX, mouseY);
        renderPlaces(graphics, mouseX, mouseY);
        renderPlaying(graphics);
        if (!SongFiles.problems().isEmpty()) {
            Component text = Component.translatable("screen.rhys_music.problems", SongFiles.problems().size());
            int x = left + 14 + font.width(title);
            graphics.drawString(font, text, x, top + 9, Look.WARNING);
            if (mouseX >= x && mouseX < x + font.width(text) && mouseY >= top + 5 && mouseY < top + 20) {
                graphics.renderComponentTooltip(font, SongFiles.problems().stream().limit(15).map(problem -> (Component) Component.literal(problem)).toList(), mouseX, mouseY);
            }
        }
    }

    private void renderSongs(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Messages.Song> songs = shown();
        songScroll = Mth.clamp(songScroll, 0, Math.max(songs.size() - ROWS, 0));
        int right = left + middle - 12;
        for (int i = songScroll; i < Math.min(songs.size(), songScroll + ROWS); i++) {
            Messages.Song song = songs.get(i);
            int y = top + LIST_TOP + 1 + (i - songScroll) * ROW;
            boolean playing = SongPlayer.playing() != null && SongPlayer.playing().id().equals(song.id());
            boolean ready = SongFiles.isReady(song.id());
            if (song.id().equals(selected)) {
                graphics.fill(left + 9, y, right, y + ROW, 0x50E9B44C);
            }
            if (ready) {
                boolean over = mouseX >= left + 9 && mouseX < left + 9 + ICON && mouseY >= y && mouseY < y + ROW;
                Look.playIcon(graphics, left + 13, y + 3, playing, over || playing ? Look.GOLD : Look.TEXT);
            }
            int places = (int) song.places().stream().filter(place -> !place.equals(Groups.MENU) && !place.equals(Groups.KNOWN)).count();
            Component info = !ready ? SongFiles.percent(song) >= 0 ? Component.literal(SongFiles.percent(song) + "%") : Component.translatable("screen.rhys_music.waiting")
                    : song.places().isEmpty() ? Component.translatable("screen.rhys_music.unused") : Component.literal(places == 0 ? "" : String.valueOf(places));
            int x = right - 3 - font.width(info);
            graphics.drawString(font, info, x, y + 3, ready && song.places().isEmpty() ? Look.WARNING : Look.FAINT);
            if (song.places().contains(Groups.MENU)) {
                x -= places == 0 ? 9 : 12;
                Look.house(graphics, x, y + 2, Look.GOLD);
            }
            graphics.drawString(font, font.plainSubstrByWidth(song.name(), x - left - 12 - ICON), left + 9 + ICON, y + 3, playing ? Look.GOLD : Look.TEXT);
        }
        Look.scrollbar(graphics, left + middle - 10, top + LIST_TOP + 1, BOTTOM - LIST_TOP - 2, songScroll, ROWS, songs.size());
    }

    private void renderPlaces(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + middle + 6;
        int wide = panelWidth - middle - 20;
        Messages.Song song = song();
        if (song == null) {
            graphics.drawWordWrap(font, Component.translatable("screen.rhys_music.empty_owner"), x, top + 32, wide, Look.FAINT);
            return;
        }
        String time = Look.time(song.seconds());
        graphics.drawString(font, time, left + panelWidth - 14 - font.width(time), top + 30, Look.FAINT);
        graphics.drawString(font, font.plainSubstrByWidth(song.name(), wide - font.width(time) - 6), x, top + 30, Look.GOLD);
        if (!adding) {
            String where = Look.places(song.places()).getString();
            graphics.drawString(font, font.width(where) > wide ? font.plainSubstrByWidth(where, wide - 8) + "..." : where, x, top + 40, Look.FAINT);
            String over = topBox(mouseX, mouseY);
            graphics.fill(x - 2, top + 50, knownX() - 1, top + 63, Groups.MENU.equals(over) ? 0x40FFFFFF : 0x20FFFFFF);
            graphics.fill(knownX(), top + 50, left + panelWidth - 12, top + 63, Groups.KNOWN.equals(over) ? 0x40FFFFFF : 0x20FFFFFF);
            Look.checkbox(graphics, x + 1, top + 52, song.places().contains(Groups.MENU));
            Look.house(graphics, x + 14, top + 52, Look.TEXT);
            write(graphics, Component.translatable("place.rhys_music.menu"), x + 26, knownX() - 3);
            Look.checkbox(graphics, knownX() + 3, top + 52, song.places().contains(Groups.KNOWN));
            write(graphics, Component.translatable("screen.rhys_music.known"), knownX() + 16, left + panelWidth - 14);
            if (over != null) {
                setTooltipForNextRenderPass(Component.translatable("screen.rhys_music." + (over.equals(Groups.MENU) ? "menu" : "known_about")));
            }
        }
        List<Item> items = items();
        int rows = nextRow(items);
        placeScroll = Mth.clamp(placeScroll, 0, Math.max(rows - PLACE_ROWS, 0));
        Item under = item(mouseX, mouseY);
        for (Item item : items) {
            int row = item.row - placeScroll;
            if (row < 0 || row >= PLACE_ROWS) {
                continue;
            }
            int itemX = itemX(item);
            int y = top + PLACES_TOP + 1 + row * PLACE_ROW;
            if (item.kind == Kind.HEADING) {
                graphics.drawString(font, item.name, x, y + 2, Look.FAINT);
                continue;
            }
            boolean over = item.equals(under);
            if (item.kind == Kind.ADD) {
                graphics.drawString(font, item.name, itemX, y + 2, over ? Look.TEXT : Look.GOLD);
                continue;
            }
            Look.checkbox(graphics, itemX, y + 1, song.places().contains(item.id));
            graphics.drawString(font, font.plainSubstrByWidth(item.name.getString(), itemWidth(item) - 14), itemX + 12, y + 2, over ? Look.GOLD : Look.TEXT);
        }
        Look.scrollbar(graphics, left + panelWidth - 11, top + PLACES_TOP + 1, BOTTOM - PLACES_TOP - 2, placeScroll, PLACE_ROWS, rows);
    }

    private void write(GuiGraphics graphics, Component text, int x, int end) {
        graphics.drawString(font, font.plainSubstrByWidth(text.getString(), end - x), x, top + 53, Look.TEXT);
    }

    /** What's playing, or why nothing can be heard. */
    private void renderPlaying(GuiGraphics graphics) {
        int y = top + BOTTOM + 7;
        if (SongPlayer.isMuted()) {
            Component text = Component.translatable("screen.rhys_music.muted");
            // In the middle, on one line or two.
            graphics.drawWordWrap(font, text, left + 14, y + 8 - font.wordWrapHeight(text, panelWidth - 100) / 2, panelWidth - 100, Look.WARNING);
            return;
        }
        Messages.Song playing = SongPlayer.playing();
        int x = left + 60;
        int right = left + panelWidth - 86;
        if (playing == null) {
            graphics.drawString(font, Component.translatable("screen.rhys_music.silence"), x, y + 4, Look.FAINT);
            return;
        }
        int seconds = Math.min(SongPlayer.secondsPlayed(), playing.seconds());
        String time = Look.time(seconds) + " / " + Look.time(playing.seconds());
        graphics.drawString(font, time, right - font.width(time), y + 1, Look.FAINT);
        graphics.drawString(font, font.plainSubstrByWidth(playing.name(), right - x - font.width(time) - 6), x, y + 1, Look.TEXT);
        graphics.fill(x, y + 12, right, y + 15, 0x50FFFFFF);
        graphics.fill(x, y + 12, x + (right - x) * seconds / Math.max(playing.seconds(), 1), y + 15, Look.GOLD);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Look.panel(graphics, left, top, panelWidth, HEIGHT);
        Look.list(graphics, left + 8, top + LIST_TOP, middle - 14, BOTTOM - LIST_TOP);
        Look.list(graphics, left + middle, top + 26, panelWidth - middle - 8, BOTTOM - 26);
        Look.list(graphics, left + 8, top + BOTTOM + 3, panelWidth - 16, 24);
    }

    /** The place under the mouse, or null. */
    private Item item(double mouseX, double mouseY) {
        int row = Mth.floor((mouseY - top - PLACES_TOP - 1) / PLACE_ROW);
        if (row < 0 || row >= PLACE_ROWS || mouseX < left + middle || mouseX >= left + panelWidth - 12) {
            return null;
        }
        return items().stream().filter(item -> item.kind != Kind.HEADING && item.row == row + placeScroll && mouseX >= itemX(item) && mouseX < itemX(item) + itemWidth(item)).findFirst().orElse(null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = Mth.floor((mouseY - top - LIST_TOP - 1) / ROW);
        if (row >= 0 && row < ROWS && mouseX >= left + 9 && mouseX < left + middle - 12) {
            List<Messages.Song> songs = shown();
            if (row + songScroll < songs.size()) {
                selected = songs.get(row + songScroll).id();
                if (mouseX < left + 9 + ICON) {
                    listen(selected);
                }
                tick();
            }
            return true;
        }
        String box = topBox(mouseX, mouseY);
        if (box != null) {
            toggle(box);
            return true;
        }
        Item item = item(mouseX, mouseY);
        if (item != null) {
            if (item.kind == Kind.ADD) {
                choose(true);
            } else {
                toggle(item.id);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void toggle(String place) {
        Messages.Song song = song();
        if (song == null) {
            return;
        }
        List<String> places = new ArrayList<>(song.places());
        if (!places.remove(place)) {
            places.add(place);
        }
        PacketDistributor.sendToServer(new Messages.SetPlaces(song.id(), places));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY) * 2;
        if (mouseX < left + middle) {
            songScroll -= step;
        } else {
            placeScroll -= step;
        }
        return true;
    }

    /** Back to the usual places, or to the music player. */
    @Override
    public void onClose() {
        if (adding) {
            choose(false);
        } else {
            minecraft.setScreen(new MusicScreen());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
