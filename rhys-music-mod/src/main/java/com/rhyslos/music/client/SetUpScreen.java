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
    private static final int WIDTH = 320;
    private static final int HEIGHT = 220;
    private static final int ROW = 13;
    private static final int ROWS = 11;
    private static final int MIDDLE = 168;

    /** A place that can be ticked, or a heading when the id is null. */
    private record Choice(String id, Component name) {
    }

    private int left;
    private int top;
    private int songScroll;
    private int placeScroll;
    private String searched = "";
    private String selected;
    private List<Choice> choices = List.of();
    private Button listen;

    public SetUpScreen() {
        super(Component.translatable("screen.rhys_music.set_up"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (selected == null && !SongFiles.songs().isEmpty()) {
            selected = SongFiles.songs().getFirst().id();
        }
        choices = findChoices();
        EditBox search = new EditBox(font, left + 8, top + 22, MIDDLE - 12, 16, Component.translatable("screen.rhys_music.search"));
        search.setHint(Component.translatable("screen.rhys_music.search"));
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            songScroll = 0;
        });
        addRenderableWidget(search);
        int y = top + HEIGHT - 26;
        listen = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.listen"), button -> SongPlayer.pick(selected)).bounds(left + 8, y, 60, 18).build());
        if (SongServer.library() != null) {
            addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.open_folder"), button -> Util.getPlatform().openPath(SongServer.library().folder())).bounds(left + 72, y, 92, 18).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose()).bounds(left + WIDTH - 68, y, 60, 18).build());
    }

    private List<Choice> findChoices() {
        List<Choice> found = new ArrayList<>();
        found.add(new Choice(null, Component.translatable("screen.rhys_music.special")));
        Groups.SPECIAL.forEach(place -> found.add(new Choice(place, Look.place(place))));
        found.add(new Choice(null, Component.translatable("screen.rhys_music.kinds")));
        Groups.BIOMES.forEach(place -> found.add(new Choice(place, Look.place(place))));
        found.add(new Choice(null, Component.translatable("screen.rhys_music.single")));
        if (minecraft != null && minecraft.level != null) {
            minecraft.level.registryAccess().registryOrThrow(Registries.BIOME).keySet().stream().map(id -> new Choice(id.toString(), Look.place(id.toString())))
                    .sorted(Comparator.comparing(choice -> choice.name.getString())).forEach(found::add);
        }
        return found;
    }

    private List<Messages.Song> shown() {
        String text = searched.toLowerCase(Locale.ROOT);
        return SongFiles.songs().stream().filter(song -> song.name().toLowerCase(Locale.ROOT).contains(text)).toList();
    }

    private int listTop() {
        return top + 42;
    }

    private int rowAt(double mouseY) {
        int row = (int) Math.floor((mouseY - listTop() - 2) / ROW);
        return row >= 0 && row < ROWS ? row : -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        listen.active = selected != null && SongFiles.isReady(selected);
        super.render(graphics, mouseX, mouseY, partialTick);
        List<Messages.Song> songs = shown();
        songScroll = Mth.clamp(songScroll, 0, Math.max(songs.size() - ROWS, 0));
        placeScroll = Mth.clamp(placeScroll, 0, Math.max(choices.size() - ROWS, 0));
        graphics.drawString(font, title, left + 8, top + 8, Look.TEXT);
        for (int i = songScroll; i < Math.min(songs.size(), songScroll + ROWS); i++) {
            Messages.Song song = songs.get(i);
            int y = listTop() + 2 + (i - songScroll) * ROW;
            if (song.id().equals(selected)) {
                graphics.fill(left + 9, y, left + MIDDLE - 9, y + ROW, 0x50E9B44C);
            }
            graphics.drawString(font, font.plainSubstrByWidth(song.name(), MIDDLE - 44), left + 12, y + 3, Look.TEXT);
            // How many places it has, so it's easy to see which ones are left to do.
            String count = String.valueOf(song.places().size());
            graphics.drawString(font, count, left + MIDDLE - 12 - font.width(count), y + 3, song.places().isEmpty() ? Look.WARNING : Look.FAINT);
        }
        Look.scrollbar(graphics, left + MIDDLE - 8, listTop() + 1, ROWS * ROW + 2, songScroll, ROWS, songs.size());

        Messages.Song song = selected == null ? null : SongFiles.song(selected);
        Component heading = song == null ? Component.translatable("screen.rhys_music.no_songs") : Component.translatable("screen.rhys_music.where", song.name());
        graphics.drawString(font, font.plainSubstrByWidth(heading.getString(), WIDTH - MIDDLE - 12), left + MIDDLE + 2, top + 26, Look.GOLD);
        for (int i = placeScroll; i < Math.min(choices.size(), placeScroll + ROWS); i++) {
            Choice choice = choices.get(i);
            int y = listTop() + 2 + (i - placeScroll) * ROW;
            if (choice.id == null) {
                graphics.drawString(font, choice.name, left + MIDDLE + 4, y + 3, Look.FAINT);
                continue;
            }
            int box = left + MIDDLE + 6;
            graphics.renderOutline(box, y + 2, 9, 9, Look.FAINT);
            if (song != null && song.places().contains(choice.id)) {
                graphics.fill(box + 2, y + 4, box + 7, y + 9, Look.GOLD);
            }
            graphics.drawString(font, font.plainSubstrByWidth(choice.name.getString(), WIDTH - MIDDLE - 36), box + 14, y + 3, Look.TEXT);
        }
        Look.scrollbar(graphics, left + WIDTH - 10, listTop() + 1, ROWS * ROW + 2, placeScroll, ROWS, choices.size());

        if (!SongFiles.problems().isEmpty()) {
            Component text = Component.translatable("screen.rhys_music.problems", SongFiles.problems().size());
            int x = left + WIDTH - 8 - font.width(text);
            graphics.drawString(font, text, x, top + 8, Look.WARNING);
            if (mouseX >= x && mouseY >= top + 4 && mouseY < top + 18 && mouseX < left + WIDTH) {
                graphics.renderComponentTooltip(font, SongFiles.problems().stream().limit(15).map(problem -> (Component) Component.literal(problem)).toList(), mouseX, mouseY);
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Look.panel(graphics, left, top, WIDTH, HEIGHT);
        Look.list(graphics, left + 8, listTop(), MIDDLE - 12, ROWS * ROW + 4);
        Look.list(graphics, left + MIDDLE, listTop(), WIDTH - MIDDLE - 6, ROWS * ROW + 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseY);
        if (row >= 0 && mouseX >= left + 8 && mouseX < left + MIDDLE - 9) {
            List<Messages.Song> songs = shown();
            if (row + songScroll < songs.size()) {
                selected = songs.get(row + songScroll).id();
            }
            return true;
        }
        if (row >= 0 && mouseX >= left + MIDDLE && mouseX < left + WIDTH - 11) {
            if (row + placeScroll < choices.size()) {
                toggle(choices.get(row + placeScroll).id);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void toggle(String place) {
        Messages.Song song = selected == null ? null : SongFiles.song(selected);
        if (song == null || place == null) {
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
        if (mouseX < left + MIDDLE) {
            songScroll -= step;
        } else {
            placeScroll -= step;
        }
        return true;
    }

    /** Back to the music player. */
    @Override
    public void onClose() {
        minecraft.setScreen(new MusicScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
