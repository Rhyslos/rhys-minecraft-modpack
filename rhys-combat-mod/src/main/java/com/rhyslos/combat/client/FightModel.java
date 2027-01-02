package com.rhyslos.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.fight.Dagger;
import com.rhyslos.combat.fight.Fighter;
import com.rhyslos.combat.fight.Move;
import com.rhyslos.combat.fight.Moves;
import com.rhyslos.combat.fight.Style;
import com.rhyslos.combat.fight.TwoHanded;
import com.rhyslos.combat.shield.CombatShield;
import com.rhyslos.combat.shield.ShieldKind;
import com.rhyslos.combat.fight.Weapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Puts a body in the pose it has in a fight, the same way as the previews do it: the sword goes where the move says,
 * the hands follow the sword, and the elbows, the knees and the feet follow from that.
 * Everything here is measured like in the previews, and turned into Minecraft's own directions at the very end.
 */
public final class FightModel {
    private static final float RAD = Mth.DEG_TO_RAD;
    /** From the shoulder to the elbow, and from there to the hand. */
    private static final float UPPER_ARM = 6;
    private static final float LOWER_ARM = 5.2F;
    private static final float UPPER_LEG = 6;
    private static final float LOWER_LEG = 5.1F;
    /** An arm in Minecraft is a bit too short from the elbow to hold on with both hands. */
    private static final float LONGER_ARM = 1.3F;

    private FightModel() {
    }

    static float partialTick(LivingEntity entity) {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(!entity.level().tickRateManager().isEntityFrozen(entity));
    }

    /** Null for everyone who doesn't stand with a two-handed sword. */
    public static Fighter posing(LivingEntity entity) {
        boolean stands = entity.getPose() == Pose.STANDING || entity.getPose() == Pose.CROUCHING;
        // Other monsters hold their arms in their own way.
        boolean poses = entity instanceof Player || entity instanceof AbstractSkeleton;
        return poses && stands && !entity.isBaby() && entity.isAlive() && Weapons.isHeldBy(entity) ? Fighter.of(entity) : null;
    }

    private static Quaternionf flip(Quaternionf q) {
        return new Quaternionf(q.x, -q.y, -q.z, q.w);
    }

    private static void place(ModelPart part, Vector3f at, Quaternionf turned) {
        part.setPos(at.x, 24 - at.y, -at.z);
        Quaternionf q = flip(turned);
        // JOML has this too, but it's wrong for arms that turn further than 90 degrees.
        part.setRotation((float) Mth.atan2(q.y * q.z + q.w * q.x, 0.5F - q.x * q.x - q.y * q.y),
                (float) Math.asin(Math.clamp(-2 * (q.x * q.z - q.w * q.y), -1, 1)),
                (float) Mth.atan2(q.y * q.x + q.w * q.z, 0.5F - q.y * q.y - q.z * q.z));
    }

    /** Turned so that down points along the limb, with its front as close to the front as it goes. */
    private static Quaternionf along(Vector3f direction, Vector3f front) {
        Vector3f y = new Vector3f(direction).negate().normalize();
        Vector3f z = new Vector3f(front).sub(new Vector3f(y).mul(front.dot(y))).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    /** Bends an arm or a leg so the end of it gets to where it should be. */
    private static void reach(ModelPart part, Vector3f from, Vector3f to, float upper, float lower, Vector3f pole, int front, float stretch, float longer) {
        Vector3f way = new Vector3f(to).sub(from);
        float most = (upper + lower) * 0.995F;
        if (way.length() > most) {
            // The shoulder comes along a little.
            from = new Vector3f(from).add(new Vector3f(way).normalize(Math.min(way.length() - most, stretch)));
            way = new Vector3f(to).sub(from);
        }
        float length = Math.clamp(way.length(), 0.5F, most);
        Vector3f ahead = way.normalize();
        float cos = Math.clamp((upper * upper + length * length - lower * lower) / (2 * upper * length), -1, 1);
        Vector3f out = new Vector3f(pole).sub(new Vector3f(ahead).mul(pole.dot(ahead))).normalize();
        Vector3f middle = new Vector3f(from).add(new Vector3f(ahead).mul(upper * cos)).add(new Vector3f(out).mul(upper * Mth.sqrt(1 - cos * cos)));
        Vector3f end = new Vector3f(from).add(new Vector3f(ahead).mul(length));
        Vector3f hinge = new Vector3f(ahead).cross(out);
        Vector3f above = new Vector3f(middle).sub(from).normalize();
        Vector3f below = new Vector3f(end).sub(middle).normalize();
        Quaternionf first = along(above, new Vector3f(hinge).cross(above).mul(front));
        Quaternionf second = along(below, new Vector3f(hinge).cross(below).mul(front));
        place(part, from, first);
        // Minecraft draws the whole limb with the upper half, so this is the lower half as seen from there.
        Quaternionf between = flip(first).conjugate().mul(flip(second));
        float joint = upper / 16;
        Bend.set(part, new Bend(joint, new Matrix4f().translate(0, joint, 0).rotate(between).scale(1, longer, 1).translate(0, -joint, 0)));
    }

    /** Which way the elbow points, when the arm points in this direction. */
    private static Vector3f elbow(int side, Vector3f shoulder, Vector3f hand, Quaternionf chest) {
        Vector3f rest = chest.transform(new Vector3f(side * 0.15F, -0.25F, 1).normalize());
        Vector3f out = chest.transform(new Vector3f(side * 0.75F, -1, -0.1F));
        return new Quaternionf().rotationTo(rest, new Vector3f(hand).sub(shoulder).normalize()).transform(out);
    }

    /** Where this hand should be. */
    private static Vector3f hand(Moves.Pose pose, int side) {
        boolean holds = side < 0 != pose.mirrored;
        return !holds && pose.leftHand != null ? new Vector3f(pose.leftHand) : new Vector3f(pose.grip).sub(new Vector3f(pose.blade).mul(holds ? 0.3F : pose.left));
    }

    private static Quaternionf sword(Moves.Pose pose) {
        return sword(pose, pose.blade);
    }

    private static Quaternionf sword(Moves.Pose pose, Vector3f blade) {
        Vector3f y = new Vector3f(blade).normalize();
        Vector3f edge = new Vector3f(pose.plane).normalize().cross(y);
        Vector3f z = edge.sub(new Vector3f(y).mul(edge.dot(y))).normalize();
        return new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(y).cross(z), y, z));
    }

    /** Digging, and anything else where Minecraft swings your arm. */
    private static void nod(Moves.Pose pose, LivingEntity entity, Fighter fighter, float partialTick) {
        float swing = fighter.move() == Move.GUARD ? Mth.sin(entity.getAttackAnim(partialTick) * Mth.PI) : 0;
        if (swing > 0) {
            pose.blade = new Quaternionf().rotationX(65 * RAD * swing).transform(pose.blade);
            pose.grip.add((pose.mirrored ? -1.5F : 1.5F) * swing, 0, 4 * swing);
        }
    }

    private static Moves.Pose pose(Fighter fighter, boolean firstPerson, float partialTick, float pitch) {
        Moves.Pose pose = fighter.pose(firstPerson, partialTick);
        if (!firstPerson && fighter.move().isSwing()) {
            // Aim high or low and the sword goes there too.
            float time = fighter.time(partialTick);
            Moves.Timing timing = fighter.timing();
            float how = Math.min(Math.min(time / timing.wind(), (timing.end() - time) / 0.4F), 1) * (timing.tilts() ? 1 : 0.45F);
            Quaternionf tilt = new Quaternionf().rotationX(pitch * RAD * Math.max(how, 0));
            tilt.transform(pose.grip.sub(0, 20, 0)).add(0, 20, 0);
            tilt.transform(pose.blade);
            if (pose.bladeL != null && pose.leftHand != null) {
                tilt.transform(pose.leftHand.sub(0, 20, 0)).add(0, 20, 0);
                tilt.transform(pose.bladeL);
            }
            tilt.transform(pose.plane);
        }
        return fighter.mirrored ? pose.mirror() : pose;
    }

    // Seen from outside

    /** @return false when this body isn't in a fight, and looks like it always does */
    public static boolean apply(HumanoidModel<?> model, LivingEntity entity) {
        Fighter fighter = posing(entity);
        if (fighter == null) {
            return false;
        }
        float partialTick = partialTick(entity);
        Moves.Pose pose = pose(fighter, false, partialTick, Mth.lerp(partialTick, entity.xRotO, entity.getXRot()));
        nod(pose, entity, fighter, partialTick);
        float age = entity.tickCount + partialTick;
        float breath = Mth.sin(age * 0.105F);
        pose.grip.y += breath * 0.22F;
        pose.hip.y += breath * 0.12F;
        // Between moves you walk with your own legs.
        boolean fighting = fighter.move() != Move.GUARD;
        float walking = fighting ? 1 - Math.min((fighter.since + partialTick) / 3, 1) : Math.min(entity.walkAnimation.speed(partialTick) * 3, Math.min((fighter.since + partialTick) / 4, 1));
        if (fighter.move() == Move.BLOCK || fighter.move() == Move.PARRY) {
            walking = Math.min(entity.walkAnimation.speed(partialTick) * 3, 1);
        }
        walking = entity.isPassenger() ? 1 : Math.clamp(walking, 0, 1);
        pose.hip.lerp(new Vector3f(0, entity.isCrouching() ? 10.5F : 12, 0), walking);

        if (entity.isPassenger()) {
            // You sit facing forwards.
            pose.chest.y *= 0.55F;
        }
        Quaternionf hips = new Quaternionf().rotationY(pose.yaw * RAD * (1 - walking));
        Quaternionf chest = new Quaternionf().rotationYXZ(pose.chest.y * RAD, (pose.chest.x + breath * 0.7F) * RAD, -pose.chest.z * RAD);
        Vector3f waist = pose.hip;
        Vector3f neck = chest.transform(new Vector3f(0, 12, 0)).add(waist);
        place(model.body, neck, chest);
        model.head.setPos(neck.x, 24 - neck.y, -neck.z);
        // The eyes stay on the enemy for as long as the neck can. In a whole turn the head has to come along.
        float around = -pose.chest.y * RAD;
        float neckTurn = Mth.wrapDegrees((model.head.yRot - around) * Mth.RAD_TO_DEG);
        if (Math.abs(neckTurn) > 75 && fighter.move() == Move.HEAVY) {
            model.head.yRot = around + 75 * RAD * Mth.sin(neckTurn * RAD) / Mth.sin(75 * RAD);
        }
        float turned = Mth.wrapDegrees(pose.yaw);
        Quaternionf knees = new Quaternionf().rotationY(turned * Math.clamp((Math.abs(turned) - 60) / 40, 0, 1) * RAD);

        // The hands stay out in front of the shoulder instead of going through it.
        Vector3f front = chest.transform(new Vector3f(-0.12F, 0.1F, 1).normalize());
        Vector3f off = new Vector3f(pose.grip).sub(new Vector3f(pose.blade).mul(0.3F)).sub(chest.transform(new Vector3f(-5.2F, 10.2F, 0)).add(waist));
        float beside = off.dot(front);
        float inside = beside * beside + 6.2F * 6.2F - off.lengthSquared();
        float push = inside > 0 ? -beside + Mth.sqrt(inside) : 0;
        // A spear is held back at the hip, and a normal sword beside you.
        if (push > 0 && (fighter.style() == Style.SWORD || fighter.style() == Style.AXE)) {
            pose.grip.add(front.mul(Mth.sqrt(push * push + 0.16F) - 0.4F));
        }
        for (int side : new int[]{-1, 1}) {
            Vector3f shoulder = chest.transform(new Vector3f(side * 5.2F, 10.2F, 0)).add(waist);
            Vector3f hand = hand(pose, side);
            reach(side < 0 ? model.rightArm : model.leftArm, shoulder, hand, UPPER_ARM, LOWER_ARM, elbow(side, shoulder, hand, chest), -1, 2.6F, LONGER_ARM);
            ModelPart leg = side < 0 ? model.rightLeg : model.leftLeg;
            if (walking < 1) {
                float[] walk = {leg.xRot, leg.yRot, leg.zRot};
                Vector3f foot = new Vector3f(side < 0 ? pose.footR : pose.footL).add(0, 0.95F + (entity.isCrouching() ? 2 : 0), 0);
                Vector3f from = hips.transform(new Vector3f(side * 2, 0, 0)).add(waist);
                if (walking > 0) {
                    // Halfway between the two, so the feet don't jump.
                    Vector3f own = new Quaternionf().rotationZYX(walk[2], walk[1], walk[0]).transform(new Vector3f(0, 11, 0));
                    foot.lerp(new Vector3f(from.x + own.x, from.y - own.y, from.z - own.z), walking);
                }
                reach(leg, from, foot, UPPER_LEG, LOWER_LEG, knees.transform(new Vector3f(side < 0 != pose.mirrored ? side * 0.35F : side * 0.18F, 0, 1)), 1, 1.2F, 1.1F);
            } else {
                leg.setPos(waist.x + side * 2, 24 - waist.y, -waist.z);
            }
        }
        model.hat.copyFrom(model.head);
        return true;
    }

    /** Back to how Minecraft has it, because the same body is used for everyone. */
    public static void reset(HumanoidModel<?> model) {
        for (ModelPart part : new ModelPart[]{model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) {
            part.resetPose();
            Bend.set(part, null);
        }
    }

    /** The sword in both hands, where the pose has just put them. */
    public static void drawSword(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, HumanoidModel<?> model, int light) {
        Fighter fighter = Fighter.of(entity);
        ModelPart arm = fighter.mirrored ? model.leftArm : model.rightArm;
        Bend bend = Bend.of(arm);
        if (bend == null) {
            return;
        }
        float partialTick = partialTick(entity);
        Moves.Pose pose = pose(fighter, false, partialTick, Mth.lerp(partialTick, entity.xRotO, entity.getXRot()));
        nod(pose, entity, fighter, partialTick);
        // The end of the arm is where the hand is.
        stack.pushPose();
        PoseStack hand = new PoseStack();
        arm.translateAndRotate(hand);
        Vector3f at = bend.lower().transformPosition(new Vector3f(0, (UPPER_ARM + LOWER_ARM / LONGER_ARM) / 16, 0));
        hand.last().pose().transformPosition(at);
        Vector3f grip = new Vector3f(at.x * 16, 24 - at.y * 16, -at.z * 16).add(new Vector3f(pose.blade).mul(0.3F));
        sword(stack, buffers, entity, Weapons.held(entity), fighter, grip, sword(pose), partialTick, light);
        if (pose.bladeL != null && Bend.of(model.leftArm) != null) {
            sword(stack, buffers, entity, entity.getOffhandItem(), fighter, end(model.leftArm), sword(pose, pose.bladeL), partialTick, light);
        }
        stack.popPose();
        swoosh(stack, buffers, fighter, false, partialTick, Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), new Vector3f(grip).sub(pose.grip));
    }

    private static void sword(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, ItemStack stackHeld, Fighter fighter, Vector3f grip, Quaternionf turned, float partialTick, int light) {
        // A heavy hit can't be parried, so the blade warns you.
        boolean warns = fighter.move() == Move.HEAVY && fighter.time(partialTick) < fighter.timing().hit();
        float flash = warns ? 0.5F + 0.5F * Mth.sin(fighter.time(partialTick) * 26) : 0;
        ArmourMetal metal = stackHeld.getItem() instanceof TwoHanded weapon ? weapon.metal() : stackHeld.getItem() instanceof Dagger dagger ? dagger.metal() : null;
        if (metal == null) {
            plainSword(stack, buffers, entity, stackHeld, grip, turned, flash > 0.5F ? LightTexture.FULL_BRIGHT : light);
            return;
        }
        ArmourShapes.Shape shape = ArmourShapes.get("sword", stackHeld.getItem() instanceof TwoHanded weapon ? weapon.style().model : "dagger");
        if (shape == null) {
            return;
        }
        int colour = warns ? mix(metal.colour, 0xFFFFD070, flash) : metal.colour;
        stack.pushPose();
        stack.translate(grip.x / 16, (24 - grip.y) / 16, -grip.z / 16);
        stack.mulPose(flip(turned));
        shape.draw(true, stack.last(), ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(shape.texture()), stackHeld.hasFoil() || warns), warns ? LightTexture.FULL_BRIGHT : light, new ArmourShapes.Colours(colour, -1, 0));
        stack.popPose();
    }

    /** A normal sword is the picture of the item, so swords from other mods look like themselves. */
    private static void plainSword(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, ItemStack sword, Vector3f grip, Quaternionf turned, int light) {
        stack.pushPose();
        stack.translate(grip.x / 16, (24 - grip.y) / 16, -grip.z / 16);
        stack.mulPose(flip(turned));
        stack.mulPose(new Quaternionf().rotationX(Mth.PI));
        // The picture lies on its side, with the handle in the corner.
        stack.scale(0.9F, 0.9F, 0.9F);
        stack.translate(0, 6.2F / 16, 0);
        stack.mulPose(new Quaternionf().rotationY(-Mth.HALF_PI).rotateZ(Mth.PI / 4));
        item(stack, buffers, entity, sword, light);
        stack.popPose();
    }

    /** In front of the left hand, and turned the way the move says. */
    private static void shield(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, Moves.Pose pose, Vector3f hand, int light) {
        if (pose.face == null || hand == null) {
            return;
        }
        Vector3f z = new Vector3f(pose.face).normalize();
        Vector3f x = new Vector3f(0, 1, 0).cross(z).normalize();
        Quaternionf turned = new Quaternionf().setFromNormalized(new Matrix3f(x, new Vector3f(z).cross(x), z));
        stack.pushPose();
        stack.translate(hand.x / 16, (24 - hand.y) / 16, -hand.z / 16);
        stack.mulPose(flip(turned));
        stack.mulPose(new Quaternionf().rotationX(Mth.PI));
        // Minecraft draws it from the corner of a block, and this is the handle. A bit further out, so the fist doesn't go through it.
        stack.translate(0.5F, 0.5F, 0.5F + 2.2F / 16);
        item(stack, buffers, entity, entity.getOffhandItem(), light);
        stack.popPose();
    }

    private static void item(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, ItemStack item, int light) {
        var renderer = Minecraft.getInstance().getItemRenderer();
        renderer.render(item, ItemDisplayContext.NONE, false, stack, buffers, light, OverlayTexture.NO_OVERLAY, renderer.getModel(item, entity.level(), entity, 0));
    }

    /** Where the hand at the end of a bent arm is. */
    private static Vector3f end(ModelPart arm) {
        PoseStack hand = new PoseStack();
        arm.translateAndRotate(hand);
        Vector3f at = Bend.of(arm).lower().transformPosition(new Vector3f(0, (UPPER_ARM + LOWER_ARM / LONGER_ARM) / 16, 0));
        hand.last().pose().transformPosition(at);
        return new Vector3f(at.x * 16, 24 - at.y * 16, -at.z * 16);
    }

    /** The shield on the left arm, where the pose has just put it. */
    public static void drawShield(PoseStack stack, MultiBufferSource buffers, LivingEntity entity, HumanoidModel<?> model, int light) {
        Bend bend = Bend.of(model.leftArm);
        if (bend == null) {
            return;
        }
        float partialTick = partialTick(entity);
        Moves.Pose pose = pose(Fighter.of(entity), false, partialTick, 0);
        shield(stack, buffers, entity, pose, end(model.leftArm), light);
    }

    private static int mix(int a, int b, float u) {
        return net.minecraft.util.FastColor.ARGB32.lerp(u, a, b);
    }

    /** The white trail behind a blade that moves fast. */
    private static void swoosh(PoseStack stack, MultiBufferSource buffers, Fighter fighter, boolean firstPerson, float partialTick, float pitch, Vector3f moved) {
        float time = fighter.time(partialTick);
        if (!fighter.move().isSwing() || fighter.style().isPunch(fighter.move()) || time < fighter.timing().wind() || time > fighter.timing().follow() + 0.1F) {
            return;
        }
        if (fighter.style().usesRight(fighter.move())) {
            trail(stack, buffers, fighter, firstPerson, partialTick, pitch, moved, false);
        }
        if (fighter.style().usesLeft(fighter.move())) {
            trail(stack, buffers, fighter, firstPerson, partialTick, pitch, moved, true);
        }
    }

    private static void trail(PoseStack stack, MultiBufferSource buffers, Fighter fighter, boolean firstPerson, float partialTick, float pitch, Vector3f moved, boolean left) {
        int steps = 14;
        int from = fighter.isShort ? Style.DAGGERS.trailFrom : fighter.style().trailFrom;
        int to = fighter.isShort ? Style.DAGGERS.trailTo : fighter.style().trailTo;
        float span = 0.085F;
        Vector3f[] tips = new Vector3f[steps + 1];
        Vector3f[] lows = new Vector3f[steps + 1];
        float[] strength = new float[steps + 1];
        for (int i = 0; i <= steps; i++) {
            // Backwards in time, in parts of a tick.
            float back = partialTick - span * i / steps * 20 / fighter.speed();
            Moves.Pose pose = pose(fighter, firstPerson, back, pitch);
            Moves.Pose before = pose(fighter, firstPerson, back - 0.08F, pitch);
            Vector3f blade = left ? pose.bladeL : pose.blade;
            Vector3f bladeBefore = left ? before.bladeL : before.blade;
            Vector3f grip = left ? pose.leftHand : pose.grip;
            Vector3f gripBefore = left ? before.leftHand : before.grip;
            tips[i] = new Vector3f(blade).mul(to).add(grip).add(moved);
            lows[i] = new Vector3f(blade).mul(from).add(grip).add(moved);
            float fast = tips[i].distance(new Vector3f(bladeBefore).mul(to).add(gripBefore).add(moved)) / (0.08F * fighter.speed() / 20);
            strength[i] = Math.clamp((fast - 8 * to) / (18 * to), 0, 1) * (1 - (float) i / steps);
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f at = stack.last().pose();
        for (int i = 0; i < steps; i++) {
            if (strength[i] > 0.01F || strength[i + 1] > 0.01F) {
                trail(buffer, at, tips[i], strength[i] * 0.7F);
                trail(buffer, at, lows[i], strength[i] * 0.12F);
                trail(buffer, at, lows[i + 1], strength[i + 1] * 0.12F);
                trail(buffer, at, tips[i + 1], strength[i + 1] * 0.7F);
            }
        }
    }

    private static void trail(VertexConsumer buffer, Matrix4f at, Vector3f point, float strength) {
        buffer.addVertex(at, point.x / 16, (24 - point.y) / 16, -point.z / 16).setColor(1, 1, 1, strength);
    }

    // Seen through your own eyes

    /** Draws your hands and the sword in front of the camera. */
    static void drawHands(PoseStack stack, MultiBufferSource buffers, net.minecraft.client.player.AbstractClientPlayer player, net.minecraft.client.model.PlayerModel<?> model, Fighter fighter, float partialTick, int light) {
        Moves.Pose pose = pose(fighter, true, partialTick, 0);
        pose.grip.y += Mth.sin((player.tickCount + partialTick) * 0.105F) * 0.22F;
        stack.pushPose();
        // From the eyes, looking a bit down at the hands, to the ground between the feet.
        stack.mulPose(new Quaternionf().rotationX((9 + pose.look.x * 0.5F) * RAD));
        stack.mulPose(new Quaternionf().rotationY(180 * RAD));
        stack.translate(0, -25.9F / 16, 0);
        // And from there to the way Minecraft draws bodies.
        stack.translate(0, 24 / 16F, 0);
        stack.mulPose(new Quaternionf().rotationX(180 * RAD));
        nod(pose, player, fighter, partialTick);
        sword(stack, buffers, player, Weapons.held(player), fighter, pose.grip, sword(pose), partialTick, light);
        if (pose.bladeL != null) {
            sword(stack, buffers, player, player.getOffhandItem(), fighter, pose.leftHand, sword(pose, pose.bladeL), partialTick, light);
        }
        if (fighter.style() == Style.SHIELD) {
            // The big one would be in the way of what you look at.
            Vector3f held = CombatShield.held(player) == ShieldKind.TOWER ? new Vector3f(pose.leftHand).add(2.5F, -3.5F, 0) : pose.leftHand;
            shield(stack, buffers, player, pose, held, light);
        }
        // With a normal sword the other hand is down by your side, until it punches.
        boolean oneHand = fighter.style() == Style.ONE_HANDED && fighter.move() != Move.CUT3;
        for (int side : oneHand ? new int[]{pose.mirrored ? 1 : -1} : new int[]{-1, 1}) {
            ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
            ModelPart sleeve = side < 0 ? model.rightSleeve : model.leftSleeve;
            arm.resetPose();
            Vector3f shoulder = new Vector3f(side * 8.5F, 9.5F, 5);
            Vector3f hand = hand(pose, side);
            reach(arm, shoulder, hand, UPPER_ARM, LOWER_ARM, elbow(side, shoulder, hand, new Quaternionf()), -1, 14, LONGER_ARM);
            arm.xScale = 0.82F;
            arm.zScale = 0.82F;
            sleeve.copyFrom(arm);
            sleeve.xScale = 0.82F;
            sleeve.zScale = 0.82F;
            arm.visible = true;
            var skin = player.getSkin().texture();
            arm.render(stack, buffers.getBuffer(RenderType.entitySolid(skin)), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            if (sleeve.visible && !WornArmour.hides(player, net.minecraft.world.entity.EquipmentSlot.CHEST, com.rhyslos.combat.armour.Piece.PAULDRONS, com.rhyslos.combat.armour.Piece.GAUNTLETS)) {
                sleeve.render(stack, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            }
            WornArmour.drawArm(stack, buffers, player, arm, side > 0, light);
            for (ModelPart part : new ModelPart[]{arm, sleeve}) {
                part.resetPose();
                Bend.set(part, null);
            }
        }
        swoosh(stack, buffers, fighter, true, partialTick, 0, new Vector3f());
        stack.popPose();
    }
}
