package com.rhyslos.terrain.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.sea.SeaAnimal;
import com.rhyslos.terrain.sea.Species;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the animals in the sea from the files in assets/rhys_terrain/sea. Each has a list of painted faces, and the whole body
 * bends when it swims: fish from side to side, rays by flapping, and jellyfish by opening and closing.
 */
public class SeaRenderer extends EntityRenderer<SeaAnimal> {
    /** Four corners with x, y, z, u and v each, in sixteenths of a block. The head is towards the negative x. */
    private record Face(float[] v, float nx, float ny, float nz, boolean glow) {
    }

    private record Look(List<Face> faces, ResourceLocation texture, float front, float length, float high, float wide) {
    }

    private final Species species;
    private final Look look;
    private final Look other;

    public SeaRenderer(EntityRendererProvider.Context context, Species species) {
        super(context);
        this.species = species;
        shadowRadius = species.life == Species.Life.CRAWLS ? species.wide * 0.5F : 0;
        look = read(context, species.id());
        other = species == Species.SEAHORSE ? read(context, "pink_seahorse") : species == Species.STINGRAY ? read(context, "dark_stingray") : look;
    }

    private static Look read(EntityRendererProvider.Context context, String name) {
        List<Face> faces = new ArrayList<>();
        float front = 999;
        float back = -999;
        float high = 0;
        float wide = 0;
        ResourceLocation texture;
        try (Reader reader = context.getResourceManager().openAsReader(Terrain.id("sea/" + name + ".json"))) {
            JsonObject file = JsonParser.parseReader(reader).getAsJsonObject();
            texture = ResourceLocation.parse(file.get("texture").getAsString()).withPath(path -> "textures/" + path + ".png");
            for (JsonElement element : file.getAsJsonArray("faces")) {
                JsonObject face = element.getAsJsonObject();
                JsonArray normal = face.getAsJsonArray("n");
                float[] v = new float[20];
                for (int i = 0; i < 20; i++) {
                    v[i] = face.getAsJsonArray("v").get(i).getAsFloat();
                }
                for (int i = 0; i < 20; i += 5) {
                    front = Math.min(front, v[i]);
                    back = Math.max(back, v[i]);
                    high = Math.max(high, v[i + 1]);
                    wide = Math.max(wide, Math.abs(v[i + 2]));
                }
                faces.add(new Face(v, normal.get(0).getAsFloat(), normal.get(1).getAsFloat(), normal.get(2).getAsFloat(), face.get("glow").getAsBoolean()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("There's no animal called " + name, e);
        }
        return new Look(faces, texture, front, back - front, high, wide);
    }

    private Look look(SeaAnimal animal) {
        return (animal.getUUID().getLeastSignificantBits() & 1) == 0 ? look : other;
    }

    @Override
    public ResourceLocation getTextureLocation(SeaAnimal animal) {
        return look(animal).texture;
    }

    @Override
    public void render(SeaAnimal animal, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        Look look = look(animal);
        poses.pushPose();
        float turn = Mth.rotLerp(partial, animal.yBodyRotO, animal.yBodyRot);
        boolean dead = animal.deathTime > 0;
        boolean stranded = !animal.isInWater() && !animal.isNoAi() && species.life != Species.Life.CRAWLS;
        poses.translate(0, species.tall * 0.5, 0);
        poses.mulPose(Axis.YP.rotationDegrees(90 - turn));
        if (species.life != Species.Life.DRIFTS) {
            poses.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partial, animal.xRotO, animal.getXRot())));
        }
        if (dead || stranded) {
            poses.mulPose(Axis.XP.rotationDegrees(dead ? Math.min(1, (animal.deathTime + partial) / 12) * 90 : 90));
        }
        // The flat ones on the bottom lie right on it.
        boolean low = species.life == Species.Life.CRAWLS || species.life == Species.Life.RESTS;
        poses.translate(0, low ? -species.tall * 0.5 + 0.02 : -look.high / 32, 0);
        poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
        float time = animal.tickCount + partial + animal.getId() * 13;
        float moved = Math.min(1, animal.walkAnimation.speed(partial) * 2.5F);
        int overlay = LivingEntityRenderer.getOverlayCoords(animal, 0);
        boolean clear = species.life == Species.Life.DRIFTS;
        VertexConsumer buffer = buffers.getBuffer(clear ? RenderType.entityTranslucent(look.texture) : RenderType.entityCutoutNoCull(look.texture));
        PoseStack.Pose pose = poses.last();
        for (Face face : look.faces) {
            int bright = face.glow ? LightTexture.pack(Math.max(13, LightTexture.block(light)), LightTexture.sky(light)) : light;
            for (int i = 0; i < 20; i += 5) {
                vertex(buffer, pose, look, face, i, time, moved, bright, overlay);
            }
        }
        poses.popPose();
        super.render(animal, yaw, partial, poses, buffers, light);
    }

    private void vertex(VertexConsumer buffer, PoseStack.Pose pose, Look look, Face face, int i, float time, float moved, int light, int overlay) {
        float x = face.v[i];
        float y = face.v[i + 1];
        float z = face.v[i + 2];
        // From 0 at the nose to 1 at the end of the tail.
        float back = (x - look.front) / look.length;
        switch (species.life) {
            case SWIMS, STAYS_HOME -> {
                if (species == Species.SEAHORSE) {
                    x += Mth.sin(time * 0.1F + y * 0.15F) * 0.25F;
                } else {
                    // The quicker it swims the quicker the tail goes.
                    float much = look.length * (species == Species.LEMON_SHARK ? 0.07F : 0.1F) * back * back * (0.45F + 0.55F * moved);
                    z += Mth.sin(time * (species.health > 12 ? 0.18F : 0.45F) - back * 3.2F) * much;
                }
            }
            case GLIDES -> {
                float out = Math.abs(z) / look.wide;
                // The tips come a little after the rest of the wing.
                y += Mth.sin(time * 0.09F - out * 1.1F) * out * out * look.wide * 0.34F;
                z *= 1 - 0.08F * out * Math.abs(Mth.sin(time * 0.09F - out * 1.1F));
            }
            case RESTS -> {
                float out = Math.abs(z) / look.wide;
                y += out * (moved * Mth.sin(time * 0.5F + x * 0.35F) * 1.5F + 0.12F * Mth.sin(time * 0.07F));
                z += back * back * Mth.sin(time * 0.1F) * 0.8F;
            }
            case DRIFTS -> {
                float beat = Mth.sin(time * 0.12F);
                float down = 1 - y / look.high;
                float open = down < 0.45F ? 1 + 0.1F * beat * (1 - down) : 1 + 0.06F * beat;
                x = x * open + Mth.sin(time * 0.06F + down * 4) * down * down * 1.6F;
                z = z * open + Mth.cos(time * 0.05F + down * 3.4F) * down * down * 1.6F;
            }
            case CRAWLS -> {
                // The outer end of every leg lifts in turn.
                float out = Math.max(0, Math.abs(z) - look.wide * 0.45F) / look.wide;
                y += out * moved * 3 * Math.max(0, Mth.sin(time * 0.9F + x * 1.3F + (z > 0 ? 0 : Mth.PI)));
            }
        }
        buffer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(face.v[i + 3], face.v[i + 4]).setOverlay(overlay).setLight(light).setNormal(pose, face.nx, face.ny, face.nz);
    }
}
