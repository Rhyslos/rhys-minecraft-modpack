package com.rhyslos.rhylib.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Draws a piece of armour the way it looks when it's worn. Set by the Combat mod. */
public final class ArmourPreview {
    public interface Drawing {
        /** @return false when it isn't armour, so the normal picture is used */
        boolean draw(GuiGraphics graphics, ItemStack piece, int middleX, int middleY, int size);
    }

    public static Drawing drawing = (graphics, piece, middleX, middleY, size) -> false;

    /** Whether pieces that hang on an armour stand are already drawn the way they'll be worn. */
    public static Supplier<Boolean> drawsStands = () -> false;

    private ArmourPreview() {
    }
}
