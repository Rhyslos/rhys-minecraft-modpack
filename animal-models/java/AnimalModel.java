package com.rhyslos.animals.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Walks and looks around, for every animal in this folder. Works with two legs and with four. */
public class AnimalModel<T extends Entity> extends HierarchicalModel<T> {
    private final ModelPart root;

    public AnimalModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T animal, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        getAnyDescendantWithName("head").ifPresent(head -> {
            head.yRot += headYaw * Mth.DEG_TO_RAD;
            head.xRot += headPitch * Mth.DEG_TO_RAD;
        });
        float swing = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;
        swing("right_hind_leg", swing);
        swing("left_hind_leg", -swing);
        swing("right_front_leg", -swing);
        swing("left_front_leg", swing);
        swing("right_leg", swing);
        swing("left_leg", -swing);
    }

    private void swing(String leg, float angle) {
        getAnyDescendantWithName(leg).ifPresent(part -> part.xRot += angle);
    }
}
