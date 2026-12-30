package com.rhyslos.villagers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.villagers.people.Job;
import com.rhyslos.villagers.people.RhyVillager;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Stand-in with the shape of a pillager, which already has arms that can hold things. */
public class VillagerModel extends HierarchicalModel<RhyVillager> implements ArmedModel {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart arms;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public VillagerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.head.getChild("hat").visible = false;
        this.arms = root.getChild("arms");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RhyVillager villager, float walk, float speed, float age, float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        rightArm.setRotation(Mth.cos(walk * 0.6662F + Mth.PI) * speed, 0, 0);
        leftArm.setRotation(Mth.cos(walk * 0.6662F) * speed, 0, 0);
        rightLeg.setRotation(Mth.cos(walk * 0.6662F) * 1.4F * speed * 0.5F, 0, 0);
        leftLeg.setRotation(Mth.cos(walk * 0.6662F + Mth.PI) * 1.4F * speed * 0.5F, 0, 0);
        if (villager.isAggressive() && villager.job() == Job.ARCHER) {
            rightArm.yRot = -0.1F + head.yRot;
            rightArm.xRot = -Mth.HALF_PI + head.xRot;
            leftArm.xRot = -0.9424779F + head.xRot;
            leftArm.yRot = head.yRot - 0.4F;
            leftArm.zRot = Mth.HALF_PI;
        } else if (villager.isAggressive() || attackTime > 0) {
            AnimationUtils.swingWeaponDown(rightArm, leftArm, villager, attackTime, age);
        } else {
            AnimationUtils.bobArms(rightArm, leftArm, age);
        }
        boolean crossed = villager.getMainHandItem().isEmpty() && attackTime <= 0;
        arms.visible = crossed;
        leftArm.visible = !crossed;
        rightArm.visible = !crossed;
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        (side == HumanoidArm.LEFT ? leftArm : rightArm).translateAndRotate(pose);
    }
}
