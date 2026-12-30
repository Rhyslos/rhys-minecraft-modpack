package com.rhyslos.survival.client;

import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.SurvivalClientConfig;
import com.rhyslos.survival.temperature.Climate;
import com.rhyslos.survival.temperature.TemperatureEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** What the cold looks like: frost creeping in from the corners, and a shivering view. */
@EventBusSubscriber(modid = Survival.MOD_ID, value = Dist.CLIENT)
public final class ColdEffects {
    /** How many squares of frost fit from the top of the screen to the bottom. */
    private static final int ROWS = 40;
    /** How strong each line of frost is, from white to a gap. */
    private static final float[] LINES = {.95F, .1F, 0, .85F, .7F, 0, 0, .95F, .45F, 0};
    /** How far each line is pushed in, so it ripples in square steps. */
    private static final int[] RIPPLE = {0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 1, 1, 0, 0, 0, 0, 1, 1, 1, 0, 0, -1, -1, -1, 0, 0, 1, 1, 1, 1, 2, 2, 1, 1, 1, 0, 0, 0};

    /** One second of shivering, then five seconds without. Only half as long without once the cold hurts you. */
    private static final int SHIVER_TICKS = 20;
    private static final int PAUSE_TICKS = 100;
    private static final int FREEZING_PAUSE_TICKS = 50;
    private static int sinceShiver;

    /** Follows the real temperature smoothly, because the server only sends it once a second. */
    private static float shown;
    private static float shownBefore;

    private ColdEffects() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        shownBefore = shown;
        shown = TemperatureHud.hidden() ? 0 : shown + (PlayerStats.received(TemperatureEvents.STAT, 0) - shown) * 0.05F;

        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        // Counted here, so the pause can get shorter without cutting a shiver in half.
        boolean freezing = PlayerStats.received(TemperatureEvents.STAT, 0) <= Climate.FREEZING;
        sinceShiver++;
        if (sinceShiver >= SHIVER_TICKS + (freezing ? FREEZING_PAUSE_TICKS : PAUSE_TICKS)) {
            sinceShiver = 0;
        }
    }

    private static float temperature(float partialTick) {
        return shownBefore + (shown - shownBefore) * partialTick;
    }

    public static void renderFrost(GuiGraphics graphics, DeltaTracker delta) {
        if (TemperatureHud.hidden()) {
            return;
        }
        // Starts a little before you shiver, and is complete a little after you start freezing.
        float cold = Math.min((Climate.COLD + 10 - temperature(delta.getGameTimeDeltaPartialTick(false))) / 40, 1) * SurvivalClientConfig.FROST.get().floatValue();
        if (cold <= 0) {
            return;
        }
        float size = graphics.guiHeight() / (float) ROWS;
        int columns = (int) Math.ceil(graphics.guiWidth() / size);
        float reach = -9.2F + cold * 10.6F;
        float[][] strength = new float[columns + 2][ROWS + 2];
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < ROWS; y++) {
                float depth = depth(x, y, columns);
                strength[x + 1][y + 1] = reach <= depth ? 0 : Math.min((reach - depth) / 2.5F, 1) * LINES[Math.floorMod((int) Math.floor(depth), LINES.length)];
            }
        }
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < ROWS; y++) {
                float here = strength[x + 1][y + 1];
                float beside = Math.max(Math.max(strength[x][y + 1], strength[x + 2][y + 1]), Math.max(strength[x + 1][y], strength[x + 1][y + 2]));
                int color;
                if (here < 0.24F && beside > 0.35F) {
                    // A pale blue rim, so the white still shows against snow.
                    color = (int) (beside * 0.3F * 255) << 24 | 0xA0CDF0;
                } else if (here > 0.02F) {
                    color = (int) (here * 255) << 24 | (here < 0.15F ? 0xC8E4F8 : 0xFFFFFF);
                } else {
                    continue;
                }
                graphics.fill(Math.round(x * size), Math.round(y * size), Math.round((x + 1) * size), Math.round((y + 1) * size), color);
            }
        }
    }

    /** How deep into the frost a square is. Lowest in the corners, which is where it starts. */
    private static float depth(int x, int y, int columns) {
        int fromSide = Math.min(x, columns - 1 - x);
        int fromTop = Math.min(y, ROWS - 1 - y);
        float corner = Math.max(0, 15 - (fromSide + fromTop) * 0.55F - Math.max(fromSide, fromTop) * 0.45F) * 0.62F;
        return Math.min(fromSide, fromTop) - corner + RIPPLE[Math.floorMod(fromSide - fromTop + 19, RIPPLE.length)] * 0.55F;
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.isPaused() || TemperatureHud.hidden()) {
            return;
        }
        float partialTick = (float) event.getPartialTick();
        float cold = (Climate.COLD - temperature(partialTick)) / (Climate.COLD - Climate.FREEZING);
        if (cold <= 0) {
            return;
        }
        // One short shiver, then a pause where the view is completely still.
        double time = minecraft.player.tickCount + partialTick;
        double sinceStart = sinceShiver + partialTick;
        if (sinceStart >= SHIVER_TICKS) {
            return;
        }
        // Builds up and dies down again, so it doesn't start or stop with a jerk.
        double burst = Math.sin(Math.PI * sinceStart / SHIVER_TICKS);
        double strength = (0.12 + 0.3 * Math.min(cold, 1.3F)) * burst * SurvivalClientConfig.SHIVER.get() * minecraft.options.screenEffectScale().get();
        event.setRoll((float) (event.getRoll() + Math.sin(time * 2.7) * strength * 1.4));
        event.setYaw((float) (event.getYaw() + Math.sin(time * 3.1) * strength * 0.7));
        event.setPitch((float) (event.getPitch() + Math.sin(time * 2.3 + 1) * strength * 0.5));
    }
}
