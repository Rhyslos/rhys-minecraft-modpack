package com.rhyslos.music.client;

import com.rhyslos.music.MusicConfig;
import com.rhyslos.music.songs.Messages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The music player: every song you've unlocked, and hints about the others. */
public class MusicScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 220;
    private static final int ROW = 13;
    private static final int ROWS = 8;

    private int left;
    private int top;
    private int scroll;
    private EditBox search;
    private String searched = "";
    private Button pause;
    private Button skip;
    private Button repeat;
    private Button follow;

    public MusicScreen() {
        super(Component.translatable("screen.rhys_music.title"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        search = new EditBox(font, left + 8, top + 22, SongFiles.canEdit() ? 186 : 284, 16, Component.translatable("screen.rhys_music.search"));
        search.setHint(Component.translatable("screen.rhys_music.search"));
        search.setValue(searched);
        search.setResponder(text -> {
            searched = text;
            scroll = 0;
        });
        addRenderableWidget(search);
        if (SongFiles.canEdit()) {
            addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.set_up"), button -> minecraft.setScreen(new SetUpScreen())).bounds(left + 198, top + 21, 94, 18).build());
        }
        int y = top + HEIGHT - 26;
        pause = addRenderableWidget(Button.builder(Component.empty(), button -> SongPlayer.togglePause()).bounds(left + 8, y, 46, 18).build());
        skip = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.skip"), button -> SongPlayer.skip()).bounds(left + 56, y, 36, 18).build());
        repeat = addRenderableWidget(Button.builder(Component.empty(), button -> SongPlayer.toggleRepeat()).bounds(left + 94, y, 64, 18).build());
        follow = addRenderableWidget(Button.builder(Component.translatable("screen.rhys_music.follow"), button -> SongPlayer.followPlaces()).bounds(left + 160, y, 62, 18).build());
        addRenderableWidget(new Volume(left + 224, y, 68, 18));
        tick();
    }

    @Override
    public void tick() {
        pause.setMessage(Component.translatable(SongPlayer.isPaused() ? "screen.rhys_music.play" : "screen.rhys_music.pause"));
        pause.active = SongPlayer.playing() != null;
        skip.active = SongPlayer.playing() != null;
        repeat.setMessage(Component.translatable(SongPlayer.isRepeating() ? "screen.rhys_music.repeat_on" : "screen.rhys_music.repeat_off"));
        follow.active = SongPlayer.isPicked();
    }

    /** Unlocked songs first, and then the secrets. */
    private List<Messages.Song> shown() {
        String text = searched.toLowerCase(Locale.ROOT);
        return SongFiles.songs().stream().filter(song -> text.isEmpty() || song.unlocked() && song.name().toLowerCase(Locale.ROOT).contains(text))
                .sorted(Comparator.comparing(song -> !song.unlocked())).toList();
    }

    private int listTop() {
        return top + 44;
    }

    private Messages.Song songAt(double mouseX, double mouseY) {
        int row = (int) Math.floor((mouseY - listTop() - 2) / ROW);
        List<Messages.Song> songs = shown();
        return mouseX >= left + 8 && mouseX < left + WIDTH - 12 && row >= 0 && row < ROWS && row + scroll < songs.size() ? songs.get(row + scroll) : null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<Messages.Song> songs = shown();
        scroll = Mth.clamp(scroll, 0, Math.max(songs.size() - ROWS, 0));
        graphics.drawString(font, title, left + 8, top + 8, Look.TEXT);
        long unlocked = SongFiles.songs().stream().filter(Messages.Song::unlocked).count();
        Component count = Component.translatable("screen.rhys_music.count", unlocked, SongFiles.songs().size());
        graphics.drawString(font, count, left + WIDTH - 8 - font.width(count), top + 8, Look.GOLD);

        Messages.Song hovered = songAt(mouseX, mouseY);
        Messages.Song playing = SongPlayer.playing();
        for (int i = scroll; i < Math.min(songs.size(), scroll + ROWS); i++) {
            Messages.Song song = songs.get(i);
            int y = listTop() + 2 + (i - scroll) * ROW;
            boolean ready = SongFiles.isReady(song.id());
            boolean now = playing != null && playing.id().equals(song.id());
            if (song == hovered && song.unlocked() && ready) {
                graphics.fill(left + 9, y, left + WIDTH - 13, y + ROW, 0x30FFFFFF);
            }
            String right = ready ? Look.time(song.seconds()) : SongFiles.percent(song) >= 0 ? SongFiles.percent(song) + "%" : Component.translatable("screen.rhys_music.waiting").getString();
            String name = song.unlocked() ? song.name() : "???";
            graphics.drawString(font, font.plainSubstrByWidth(name, WIDTH - 90), left + 12, y + 3, now && song.unlocked() ? Look.GOLD : song.unlocked() && ready ? Look.TEXT : Look.FAINT);
            graphics.drawString(font, right, left + WIDTH - 16 - font.width(right), y + 3, Look.FAINT);
        }
        if (SongFiles.songs().isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable(SongFiles.canEdit() ? "screen.rhys_music.empty_owner" : "screen.rhys_music.empty"), left + 14, listTop() + 8, WIDTH - 30, Look.FAINT);
        }
        Look.scrollbar(graphics, left + WIDTH - 12, listTop() + 1, ROWS * ROW + 2, scroll, ROWS, songs.size());

        int y = listTop() + ROWS * ROW + 12;
        if (playing != null) {
            Component name = playing.unlocked() ? Component.literal(font.plainSubstrByWidth(playing.name(), WIDTH - 90)) : Component.translatable("screen.rhys_music.new_song");
            graphics.drawString(font, name, left + 8, y, Look.TEXT);
            String time = Look.time(Math.min(SongPlayer.secondsPlayed(), playing.seconds())) + " / " + Look.time(playing.seconds());
            graphics.drawString(font, time, left + WIDTH - 8 - font.width(time), y, Look.FAINT);
            int bar = WIDTH - 16;
            graphics.fill(left + 8, y + 12, left + 8 + bar, y + 15, 0x50FFFFFF);
            graphics.fill(left + 8, y + 12, left + 8 + (int) (bar * Math.min(SongPlayer.secondsPlayed() / (double) Math.max(playing.seconds(), 1), 1)), y + 15, Look.GOLD);
        } else {
            graphics.drawString(font, Component.translatable("screen.rhys_music.silence"), left + 8, y, Look.FAINT);
        }
        Component mode = SongPlayer.isPicked() ? Component.translatable("screen.rhys_music.picked")
                : Component.translatable("screen.rhys_music.following", SongPlayer.places().isEmpty() ? Component.literal("...") : Look.place(SongPlayer.places().getFirst()));
        graphics.drawString(font, mode, left + 8, y + 19, Look.FAINT);
        if (hovered != null) {
            graphics.renderTooltip(font, hovered.unlocked() || !hovered.places().isEmpty() ? Look.places(hovered.places()) : Component.translatable("screen.rhys_music.nowhere_yet"), mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Look.panel(graphics, left, top, WIDTH, HEIGHT);
        Look.list(graphics, left + 8, listTop(), WIDTH - 16, ROWS * ROW + 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Messages.Song song = songAt(mouseX, mouseY);
        if (song != null) {
            if (song.unlocked()) {
                SongPlayer.pick(song.id());
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY) * 2;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!search.isFocused() && MusicClient.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class Volume extends AbstractSliderButton {
        Volume(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), MusicConfig.VOLUME.get());
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.rhys_music.volume", (int) Math.round(value * 100)));
        }

        @Override
        protected void applyValue() {
            MusicConfig.VOLUME.set(value);
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            MusicConfig.VOLUME.save();
        }
    }
}
