package com.rhyslos.terrain.client.wild;

import com.rhyslos.terrain.wild.WildAnimal;
import com.rhyslos.terrain.wild.WildSpecies;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.Optional;

/** Walks, looks around, swims and flies, for every animal in this folder. Works with two legs and with four. */
public class WildModel extends HierarchicalModel<WildAnimal> {
    private final ModelPart root;
    private final Optional<ModelPart> head;
    private final Optional<ModelPart> tail;
    private final Optional<ModelPart> rightWing;
    private final Optional<ModelPart> leftWing;

    public WildModel(ModelPart root) {
        this.root = root;
        head = getAnyDescendantWithName("head");
        tail = getAnyDescendantWithName("tail");
        rightWing = getAnyDescendantWithName("right_wing");
        leftWing = getAnyDescendantWithName("left_wing");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WildAnimal animal, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean flying = animal.isFlying();
        head.ifPresent(part -> {
            part.yRot += Mth.clamp(headYaw, -60, 60) * Mth.DEG_TO_RAD;
            part.xRot += headPitch * Mth.DEG_TO_RAD;
        });
        // Not all of them wag at the same time.
        float own = age + animal.getId() * 17;
        tail.ifPresent(part -> part.yRot += Mth.sin(own * 0.09F) * (animal.species() == WildSpecies.SQUIRREL ? 0.04F : 0.1F));
        if (flying) {
            fly(animal, own);
            return;
        }
        // Small animals take quick steps.
        float pace = animal.species().tall < 1 ? 1.1F : 0.6662F;
        float swing = Mth.cos(limbSwing * pace) * Math.min(1, limbSwingAmount) * (animal.isInWater() ? 0.6F : 1);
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

    private void fly(WildAnimal animal, float age) {
        boolean rising = animal.getDeltaMovement().y > -0.02;
        // Quick wings on the way up, and nearly still when it glides.
        float beat = rising ? Mth.sin(age * (animal.species() == WildSpecies.CRANE ? 0.55F : 0.85F)) * 0.75F : Mth.sin(age * 0.2F) * 0.12F + 0.15F;
        if (animal.species() == WildSpecies.OWL) {
            // Its wings hang straight down when they're folded.
            rightWing.ifPresent(part -> part.zRot = Mth.HALF_PI + beat);
            leftWing.ifPresent(part -> part.zRot = -Mth.HALF_PI - beat);
        } else {
            // Folded along the body, so they're turned out to the sides and flat.
            rightWing.ifPresent(part -> part.setRotation(Mth.HALF_PI, 0, -Mth.HALF_PI + beat));
            leftWing.ifPresent(part -> part.setRotation(Mth.HALF_PI, 0, Mth.HALF_PI - beat));
        }
        swing("right_leg", 1.1F);
        swing("left_leg", 1.1F);
    }
}
