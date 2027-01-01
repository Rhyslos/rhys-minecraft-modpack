package com.rhyslos.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * An elbow or a knee. Everything further out than the joint follows the lower half of the arm or the leg.
 *
 * @param joint how far down from the shoulder or the hip, in blocks
 * @param lower moves the lower half, measured from the shoulder or the hip
 */
public record Bend(float joint, Matrix4f lower, Matrix3f normals) {
    /** The halves overlap a little, so there's no gap when it bends. */
    private static final float OVERLAP = 0.7F / 16;

    /** Parts of a body that can have one. */
    public interface Bendable {
        Bend rhysBend();

        void rhysBend(Bend bend);
    }

    public Bend(float joint, Matrix4f lower) {
        this(joint, lower, lower.normal(new Matrix3f()).normalize3x3());
    }

    private Bend {
    }

    public static Bend of(ModelPart part) {
        return ((Bendable) (Object) part).rhysBend();
    }

    public static void set(ModelPart part, Bend bend) {
        ((Bendable) (Object) part).rhysBend(bend);
    }

    /** Draws the boxes of an arm or a leg in two halves. */
    public void draw(ModelPart part, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour) {
        float[] corners = new float[20];
        for (ModelPart.Cube cube : part.cubes) {
            for (ModelPart.Polygon polygon : cube.polygons) {
                for (int i = 0; i < 4; i++) {
                    ModelPart.Vertex vertex = polygon.vertices[i];
                    corners[i * 5] = vertex.pos.x() / 16;
                    corners[i * 5 + 1] = vertex.pos.y() / 16;
                    corners[i * 5 + 2] = vertex.pos.z() / 16;
                    corners[i * 5 + 3] = vertex.u;
                    corners[i * 5 + 4] = vertex.v;
                }
                face(corners, polygon.normal, 0, 0, pose, buffer, light, overlay, colour);
            }
        }
    }

    /**
     * Draws one face, cut in two if it goes past the joint.
     *
     * @param offsetX how far its own middle is from the shoulder or the hip
     */
    public void face(float[] corners, Vector3f normal, float offsetX, float offsetY, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour) {
        half(corners, normal, offsetX, offsetY, false, pose, buffer, light, overlay, colour);
        half(corners, normal, offsetX, offsetY, true, pose, buffer, light, overlay, colour);
    }

    private void half(float[] corners, Vector3f normal, float offsetX, float offsetY, boolean below, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int colour) {
        float edge = joint - offsetY + (below ? -OVERLAP : OVERLAP);
        float[] cut = new float[30];
        int count = 0;
        for (int i = 0; i < 4; i++) {
            int a = i * 5;
            int b = (i + 1) % 4 * 5;
            boolean inside = corners[a + 1] >= edge == below;
            if (inside) {
                System.arraycopy(corners, a, cut, count++ * 5, 5);
            }
            if (inside != (corners[b + 1] >= edge == below) && count < 6) {
                float u = (edge - corners[a + 1]) / (corners[b + 1] - corners[a + 1]);
                for (int j = 0; j < 5; j++) {
                    cut[count * 5 + j] = corners[a + j] + (corners[b + j] - corners[a + j]) * u;
                }
                count++;
            }
        }
        if (count < 3) {
            return;
        }
        Vector3f turned = below ? normals.transform(normal, new Vector3f()) : new Vector3f(normal);
        pose.transformNormal(turned.x, turned.y, turned.z, turned);
        for (int first = 1; first + 1 < count; first += 2) {
            for (int corner : new int[]{0, first, first + 1, Math.min(first + 2, count - 1)}) {
                Vector3f point = new Vector3f(cut[corner * 5] + offsetX, cut[corner * 5 + 1] + offsetY, cut[corner * 5 + 2]);
                if (below) {
                    lower.transformPosition(point);
                }
                pose.pose().transformPosition(point);
                buffer.addVertex(point.x, point.y, point.z, colour, cut[corner * 5 + 3], cut[corner * 5 + 4], overlay, light, turned.x, turned.y, turned.z);
            }
        }
    }
}
