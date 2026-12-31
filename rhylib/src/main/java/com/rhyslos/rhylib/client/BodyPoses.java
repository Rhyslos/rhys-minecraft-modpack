package com.rhyslos.rhylib.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lets mods move the arms and legs of players, like when they swing a hammer. */
public final class BodyPoses {
    public interface Pose {
        /** Changes the model after Minecraft has posed it. It's called for every player that's drawn, so do nothing if it isn't for them. */
        void apply(Player player, HumanoidModel<?> model, float partialTick);
    }

    private static final List<Pose> POSES = new CopyOnWriteArrayList<>();

    private BodyPoses() {
    }

    public static void add(Pose pose) {
        POSES.add(pose);
    }

    public static void apply(Player player, HumanoidModel<?> model, float partialTick) {
        POSES.forEach(pose -> pose.apply(player, model, partialTick));
    }
}
