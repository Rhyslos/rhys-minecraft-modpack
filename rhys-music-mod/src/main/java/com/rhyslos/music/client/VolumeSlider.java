package com.rhyslos.music.client;

import com.rhyslos.music.MusicConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** How loud the songs are. Minecraft's own music slider counts too. */
class VolumeSlider extends AbstractSliderButton {
    VolumeSlider(int x, int y, int width, int height) {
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
