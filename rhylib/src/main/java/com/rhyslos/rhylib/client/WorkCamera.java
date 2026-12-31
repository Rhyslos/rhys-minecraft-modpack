package com.rhyslos.rhylib.client;

import com.rhyslos.rhylib.RhylibClientConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Looks over your shoulder while you work with your hands, for those who have turned it on. */
public final class WorkCamera {
    private static final int STAYS = 15;

    private static CameraType before;
    private static int time;

    private WorkCamera() {
    }

    /** Called every tick by whatever you're working at. */
    public static void working() {
        if (RhylibClientConfig.OVER_THE_SHOULDER.get()) {
            time = STAYS;
        }
    }

    public static boolean isOn() {
        return before != null;
    }

    private static void stop() {
        if (before != null) {
            Minecraft.getInstance().options.setCameraType(before);
            before = null;
        }
        time = 0;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        time = Math.max(time - 1, 0);
        if (time > 0 && before == null && minecraft.options.getCameraType().isFirstPerson()) {
            before = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (before != null && time == 0) {
            stop();
        }
    }

    @SubscribeEvent
    public static void onDistance(CalculateDetachedCameraDistanceEvent event) {
        if (isOn()) {
            event.setDistance(1.7F);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
