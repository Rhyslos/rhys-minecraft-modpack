package com.rhyslos.combat.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rhyslos.combat.Combat;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Reads how each move goes. The file is the same one the previews are made from.
 * Everything is in pixels from the ground between the feet, with up as +y, the front as +z and the right hand at -x.
 */
public final class Moves {
    /** @param end when you're standing ready again. All in seconds. */
    public record Timing(float wind, float hit, float follow, float end, boolean tilts) {
    }

    private record Key(float time, float[] value, String ease) {
    }

    private record Data(Timing timing, Map<String, Key[]> body, Map<String, Key[]> firstPerson) {
    }

    private static final Map<Style, Map<Move, Data>> MOVES = new EnumMap<>(Style.class);

    static {
        for (Style style : Style.values()) {
            MOVES.put(style, read("/assets/" + Combat.MOD_ID + "/fight/" + style.moves + ".json"));
        }
    }

    private static Map<Move, Data> read(String path) {
        Map<Move, Data> moves = new EnumMap<>(Move.class);
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(Moves.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            for (Move move : Move.values()) {
                // Not every weapon has every move.
                JsonObject one = json.getAsJsonObject(json.has(move.id()) ? move.id() : Move.GUARD.id());
                Timing timing = new Timing(one.get("wind").getAsFloat(), one.get("hit").getAsFloat(), one.get("follow").getAsFloat(), one.get("end").getAsFloat(), one.has("tilt"));
                moves.put(move, new Data(timing, channels(one), channels(one.getAsJsonObject("fp"))));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read " + path, e);
        }
        return moves;
    }

    private Moves() {
    }

    private static Map<String, Key[]> channels(JsonObject json) {
        Map<String, Key[]> channels = new java.util.HashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (entry.getValue() instanceof JsonArray array) {
                Key[] keys = new Key[array.size()];
                for (int i = 0; i < keys.length; i++) {
                    JsonArray key = array.get(i).getAsJsonArray();
                    float[] value = key.get(1) instanceof JsonArray numbers ? new float[]{numbers.get(0).getAsFloat(), numbers.get(1).getAsFloat(), numbers.get(2).getAsFloat()} : new float[]{key.get(1).getAsFloat()};
                    keys[i] = new Key(key.get(0).getAsFloat(), value, key.size() > 2 ? key.get(2).getAsString() : "io");
                }
                channels.put(entry.getKey(), keys);
            }
        }
        return channels;
    }

    public static Timing timing(Style style, Move move) {
        return MOVES.get(style).get(move).timing;
    }

    private static float ease(String name, float u) {
        return switch (name) {
            case "in" -> (float) Math.pow(u, 2.3);
            case "out" -> 1 - (float) Math.pow(1 - u, 2.4);
            case "lin" -> u;
            case "soft" -> 1 - (1 - u) * (1 - u) * (1 - u);
            case "in2" -> u * u * (1.35F - 0.35F * u);
            case "out2" -> 1 - (1 - u) * (1 - u) * (1.35F - 0.35F * (1 - u));
            default -> u * u * (3 - 2 * u);
        };
    }

    private static float[] at(Key[] keys, float time) {
        if (time <= keys[0].time) {
            return keys[0].value.clone();
        }
        for (int i = 1; i < keys.length; i++) {
            if (time <= keys[i].time) {
                float u = ease(keys[i].ease, (time - keys[i - 1].time) / (keys[i].time - keys[i - 1].time));
                float[] value = new float[keys[i].value.length];
                for (int j = 0; j < value.length; j++) {
                    value[j] = keys[i - 1].value[j] + (keys[i].value[j] - keys[i - 1].value[j]) * u;
                }
                return value;
            }
        }
        return keys[keys.length - 1].value.clone();
    }

    private static Vector3f vector(Key[] keys, float time) {
        return new Vector3f(at(keys, time));
    }

    /** Turns the shortest way from one direction to another. */
    static Vector3f turn(Vector3f from, Vector3f to, float u) {
        Vector3f a = new Vector3f(from).normalize();
        Quaternionf whole = new Quaternionf().rotationTo(a, new Vector3f(to).normalize());
        return new Quaternionf().slerp(whole, u).transform(a);
    }

    private static Vector3f direction(Key[] keys, float time) {
        if (time <= keys[0].time) {
            return new Vector3f(keys[0].value).normalize();
        }
        for (int i = 1; i < keys.length; i++) {
            if (time <= keys[i].time) {
                return turn(new Vector3f(keys[i - 1].value), new Vector3f(keys[i].value), ease(keys[i].ease, (time - keys[i - 1].time) / (keys[i].time - keys[i - 1].time)));
            }
        }
        return new Vector3f(keys[keys.length - 1].value).normalize();
    }

    /** How many blocks you've moved forward since the move started. */
    public static float step(Style style, Move move, float time) {
        return at(MOVES.get(style).get(move).body.get("step"), time)[0] / 16;
    }

    /** What the whole body looks like at one moment. */
    public static class Pose {
        public Vector3f hip;
        public float yaw;
        /** Forward, sideways and tilted, in degrees. */
        public Vector3f chest;
        public Vector3f grip;
        public Vector3f blade;
        /** The flat that the sword moves in. Its edge points along it. */
        public Vector3f plane;
        public Vector3f footL;
        public Vector3f footR;
        /** How far behind the right hand the left one is, along the shaft. Below zero is in front. */
        public float left = 4.6F;
        /** Where the left hand is when it isn't on the weapon, or null. */
        public Vector3f leftHand;
        /** Where the blade in the left hand points, or null. */
        public Vector3f bladeL;
        /** Where the shield points, or null. */
        public Vector3f face;
        /** How the head moves along in first person. */
        public Vector3f look = new Vector3f();

        /** The other way around, for the weapon in the left hand. Then the grip and the blade are for that hand, and leftHand is the right one. */
        public boolean mirrored;

        public Pose mirror() {
            mirrored = true;
            for (Vector3f part : new Vector3f[]{hip, grip, blade, footL, footR, leftHand, bladeL, face}) {
                if (part != null) {
                    part.x = -part.x;
                }
            }
            // The edge is found from this one, and in a mirror that goes the other way.
            plane.set(plane.x, -plane.y, -plane.z);
            yaw = -yaw;
            chest.set(chest.x, -chest.y, -chest.z);
            look.set(look.x, -look.y, -look.z);
            Vector3f foot = footL;
            footL = footR;
            footR = foot;
            return this;
        }

        /** After a whole turn you face the same way as before it, and shouldn't turn all the way back. */
        Pose unwound() {
            yaw = Mth.wrapDegrees(yaw);
            chest.y = Mth.wrapDegrees(chest.y);
            return this;
        }

        /** Somewhere between this and another one. */
        Pose towards(Pose other, float u) {
            Pose pose = new Pose();
            pose.hip = new Vector3f(hip).lerp(other.hip, u);
            pose.yaw = yaw + (other.yaw - yaw) * u;
            pose.chest = new Vector3f(chest).lerp(other.chest, u);
            pose.grip = new Vector3f(grip).lerp(other.grip, u);
            pose.blade = turn(blade, other.blade, u);
            pose.plane = new Vector3f(plane).lerp(other.plane, u);
            pose.footL = new Vector3f(footL).lerp(other.footL, u);
            pose.footR = new Vector3f(footR).lerp(other.footR, u);
            pose.left = left + (other.left - left) * u;
            pose.leftHand = leftHand == null || other.leftHand == null ? other.leftHand : new Vector3f(leftHand).lerp(other.leftHand, u);
            pose.bladeL = bladeL == null || other.bladeL == null ? other.bladeL : turn(bladeL, other.bladeL, u);
            pose.face = face == null || other.face == null ? other.face : turn(face, other.face, u);
            pose.look = new Vector3f(look).lerp(other.look, u);
            return pose;
        }
    }

    public static Pose pose(Style style, Move move, float time, boolean firstPerson) {
        Data data = MOVES.get(style).get(move);
        Map<String, Key[]> hands = firstPerson ? data.firstPerson : data.body;
        float step = at(data.body.get("step"), time)[0];
        float forward = data.body.containsKey("go") ? at(data.body.get("go"), time)[0] - step : 0;
        Pose pose = new Pose();
        pose.hip = vector(data.body.get("hip"), time).add(0, 0, forward);
        pose.yaw = at(data.body.get("yaw"), time)[0];
        pose.chest = vector(data.body.get("chest"), time);
        pose.grip = vector(hands.get("grip"), time).add(0, 0, firstPerson ? 0 : forward);
        pose.blade = direction(hands.get("blade"), time);
        pose.plane = vector(hands.get("plane"), time);
        if (hands.containsKey("left")) {
            pose.left = at(hands.get("left"), time)[0];
        }
        if (hands.containsKey("handL")) {
            pose.leftHand = vector(hands.get("handL"), time);
        }
        if (hands.containsKey("bladeL")) {
            pose.bladeL = direction(hands.get("bladeL"), time);
        }
        if (hands.containsKey("face")) {
            pose.face = direction(hands.get("face"), time);
        }
        // The feet stand still on the ground while the body moves on.
        pose.footL = vector(data.body.get("footL"), time).sub(0, 0, step);
        pose.footR = vector(data.body.get("footR"), time).sub(0, 0, step);
        if (firstPerson) {
            pose.look = vector(hands.get("look"), time);
        }
        return pose;
    }
}
