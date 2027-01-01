package com.rhyslos.combat.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.rhyslos.combat.Combat;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The shapes of armour, from assets/rhys_combat/armour. Each is a list of boxes, measured in pixels from the middle of the
 * head, body, arm or leg, with up as +y and the front as +z. They're turned into Minecraft's own directions here.
 */
public final class ArmourShapes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static Map<String, Shape> shapes = Map.of();

    /** What gives a box its colour. */
    private enum Paint {
        OWN, METAL, CAPE, LINING;

        static Paint of(String look) {
            return switch (look) {
                case "plate", "mail", "scale", "lames" -> METAL;
                case "cape_cloth" -> CAPE;
                case "lining" -> LINING;
                default -> OWN;
            };
        }
    }

    /** Four corners with x, y, z, u and v each. */
    private record Face(Paint paint, float[] corners, Vector3f normal) {
    }

    public record Colours(int metal, int cape, int lining) {
    }

    /** @param left and right are different for arms and legs. On the head and the body they're the same. */
    public record Shape(ResourceLocation texture, List<Face> left, List<Face> right) {
        public void draw(boolean leftSide, PoseStack.Pose pose, VertexConsumer buffer, int light, Colours colours) {
            draw(leftSide, pose, buffer, light, colours, null, 0, 0);
        }

        /** @param bend the elbow or the knee, or null. Then how far the middle of this is from the shoulder or the hip. */
        public void draw(boolean leftSide, PoseStack.Pose pose, VertexConsumer buffer, int light, Colours colours, Bend bend, float middleX, float middleY) {
            Vector3f point = new Vector3f();
            Vector3f normal = new Vector3f();
            for (Face face : leftSide ? left : right) {
                int colour = switch (face.paint) {
                    case METAL -> colours.metal;
                    case CAPE -> colours.cape;
                    case LINING -> colours.lining;
                    default -> -1;
                };
                if (bend != null) {
                    bend.face(face.corners, face.normal, middleX, middleY, pose, buffer, light, OverlayTexture.NO_OVERLAY, 0xFF000000 | colour);
                    continue;
                }
                pose.transformNormal(face.normal.x, face.normal.y, face.normal.z, normal);
                for (int i = 0; i < 20; i += 5) {
                    pose.pose().transformPosition(face.corners[i], face.corners[i + 1], face.corners[i + 2], point);
                    buffer.addVertex(point.x, point.y, point.z, 0xFF000000 | colour, face.corners[i + 3], face.corners[i + 4], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
                }
            }
        }

        /** The smallest and the biggest corner, for drawing it in the middle of something. */
        public float[] bounds() {
            float[] bounds = {9, 9, 9, -9, -9, -9};
            for (Face face : left) {
                for (int i = 0; i < 20; i++) {
                    int axis = i % 5;
                    if (axis < 3) {
                        bounds[axis] = Math.min(bounds[axis], face.corners[i]);
                        bounds[axis + 3] = Math.max(bounds[axis + 3], face.corners[i]);
                    }
                }
            }
            return bounds;
        }
    }

    private ArmourShapes() {
    }

    /** Null when there's no such shape. */
    public static Shape get(String piece, String shape) {
        return shapes.get(piece + "/" + shape);
    }

    static void load(ResourceManager manager) {
        Map<String, Shape> read = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> file : manager.listResources("armour", id -> id.getNamespace().equals(Combat.MOD_ID) && id.getPath().endsWith(".json")).entrySet()) {
            String name = file.getKey().getPath().substring("armour/".length(), file.getKey().getPath().length() - ".json".length());
            try (Reader reader = file.getValue().openAsReader()) {
                read.put(name, read(name, JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Couldn't read the armour shape {}", name, e);
            }
        }
        shapes = read;
    }

    private static Shape read(String name, JsonObject json) {
        JsonArray texture = json.getAsJsonArray("texture");
        float width = texture.get(0).getAsFloat();
        float height = texture.get(1).getAsFloat();
        ResourceLocation picture = Combat.id("textures/armour/" + name + ".png");
        if (json.has("boxes")) {
            List<Face> faces = faces(json.getAsJsonArray("boxes"), width, height);
            return new Shape(picture, faces, faces);
        }
        return new Shape(picture, faces(json.getAsJsonArray("left"), width, height), faces(json.getAsJsonArray("right"), width, height));
    }

    private static float[] numbers(JsonObject box, String name) {
        float[] numbers = new float[3];
        JsonArray array = box.getAsJsonArray(name);
        for (int i = 0; array != null && i < array.size(); i++) {
            numbers[i] = array.get(i).getAsFloat();
        }
        return numbers;
    }

    private static List<Face> faces(JsonArray boxes, float width, float height) {
        List<Face> faces = new ArrayList<>();
        for (JsonElement element : boxes) {
            JsonObject box = element.getAsJsonObject();
            Paint paint = Paint.of(box.get("look").getAsString());
            float[] at = numbers(box, "at");
            float[] size = numbers(box, "size");
            float[] turn = numbers(box, "turn");
            float[] uv = numbers(box, "uv");
            float x = size[0] / 2;
            float y = size[1] / 2;
            float z = size[2] / 2;
            float w = Math.max(1, Math.round(size[0]));
            float h = Math.max(1, Math.round(size[1]));
            float d = Math.max(1, Math.round(size[2]));
            Quaternionf rotation = new Quaternionf().rotationXYZ((float) Math.toRadians(turn[0]), (float) Math.toRadians(turn[1]), (float) Math.toRadians(turn[2]));
            // Each starts with the corner at the top left, as seen from outside, and goes down first.
            add(faces, paint, at, rotation, new float[]{-x, y, -z, -x, y, z, x, y, z, x, y, -z}, 0, 1, 0, uv[0] + d, uv[1], w, d, width, height);
            add(faces, paint, at, rotation, new float[]{-x, -y, z, -x, -y, -z, x, -y, -z, x, -y, z}, 0, -1, 0, uv[0] + d + w, uv[1], w, d, width, height);
            add(faces, paint, at, rotation, new float[]{-x, y, -z, -x, -y, -z, -x, -y, z, -x, y, z}, -1, 0, 0, uv[0], uv[1] + d, d, h, width, height);
            add(faces, paint, at, rotation, new float[]{-x, y, z, -x, -y, z, x, -y, z, x, y, z}, 0, 0, 1, uv[0] + d, uv[1] + d, w, h, width, height);
            add(faces, paint, at, rotation, new float[]{x, y, z, x, -y, z, x, -y, -z, x, y, -z}, 1, 0, 0, uv[0] + d + w, uv[1] + d, d, h, width, height);
            add(faces, paint, at, rotation, new float[]{x, y, -z, x, -y, -z, -x, -y, -z, -x, y, -z}, 0, 0, -1, uv[0] + 2 * d + w, uv[1] + d, w, h, width, height);
        }
        return List.copyOf(faces);
    }

    private static void add(List<Face> faces, Paint paint, float[] at, Quaternionf rotation, float[] points, float nx, float ny, float nz, float u, float v, float across, float down, float width, float height) {
        float[] corners = new float[20];
        for (int i = 0; i < 4; i++) {
            Vector3f point = rotation.transform(new Vector3f(points[i * 3], points[i * 3 + 1], points[i * 3 + 2])).add(at[0], at[1], at[2]);
            // Minecraft's models are upside down and face the other way.
            corners[i * 5] = point.x / 16;
            corners[i * 5 + 1] = -point.y / 16;
            corners[i * 5 + 2] = -point.z / 16;
            corners[i * 5 + 3] = (u + (i >= 2 ? across : 0)) / width;
            corners[i * 5 + 4] = (v + (i == 1 || i == 2 ? down : 0)) / height;
        }
        Vector3f normal = rotation.transform(new Vector3f(nx, ny, nz));
        faces.add(new Face(paint, corners, new Vector3f(normal.x, -normal.y, -normal.z)));
    }
}
