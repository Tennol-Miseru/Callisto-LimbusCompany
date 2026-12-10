package com.miseru.callisto.client;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.ActionPose;
import com.miseru.callisto.animation.RedThreadMotion;
import com.miseru.callisto.animation.TibiaComboMotion;
import com.miseru.callisto.item.MiseruItems;
import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;

/** Applies actor-local action poses after vanilla model posing. */
public final class BipedActionPoseAdapter {
    private BipedActionPoseAdapter() { }

    public static void apply(LivingEntity entity, float partialTick, ModelPart body, ModelPart head,
                             ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        if (RedThreadFirstPersonRenderer.renderingArm()) return;
        if (!entity.getMainHandStack().isOf(MiseruItems.TIBIA)) return;

        ActionPose pose = ActionPoseTracker.sample(entity, partialTick);
        if (pose == null) return;

        boolean rightMain = entity.getMainArm() == Arm.RIGHT;
        ModelPart off = rightMain ? leftArm : rightArm;
        ModelPart main = rightMain ? rightArm : leftArm;
        float baseMainPitch = main.pitch;
        float baseMainYaw = main.yaw;
        float baseMainRoll = main.roll;
        float baseOffPitch = off.pitch;
        float baseOffYaw = off.yaw;
        float baseOffRoll = off.roll;

        ActionId id = ActionPoseTracker.action(entity);
        applyPose(entity, pose, body, head, rightArm, leftArm, rightLeg, leftLeg);

        if (TibiaComboMotion.isCombo(id)) {
            float side = rightMain ? 1.0F : -1.0F;
            float progress = ActionPoseTracker.progress(entity, id, partialTick);
            float weight = TibiaComboMotion.mainArmBlendWeight(id, progress);
            // Preserve the same vanilla limb swing that the server-side blade socket
            // reads from LivingEntity.limbAnimator. This keeps the captive on the blade
            // when the player walks or strafes during the carry pose.
            float walkPitch = TibiaComboMotion.walkArmPitch(entity.limbAnimator.getPos(partialTick),
                    entity.limbAnimator.getSpeed(partialTick), rightMain);
            main.pitch = MathHelper.lerp(weight, baseMainPitch, pose.mainArmPitch() + walkPitch);
            main.yaw = MathHelper.lerp(weight, baseMainYaw, pose.mainArmYaw() * side);
            main.roll = MathHelper.lerp(weight, baseMainRoll, pose.mainArmRoll() * side);
        }

        if (RedThreadMotion.isPull(id)) {
            float weight = RedThreadMotion.armBlend(ActionPoseTracker.progress(entity, id, partialTick));
            float side = rightMain ? 1.0F : -1.0F;
            off.pitch = MathHelper.lerp(weight, baseOffPitch, pose.offArmPitch());
            off.yaw = MathHelper.lerp(weight, baseOffYaw, pose.offArmYaw() * side);
            off.roll = MathHelper.lerp(weight, baseOffRoll, pose.offArmRoll() * side);
        }
    }

    private static void applyPose(LivingEntity entity, ActionPose pose, ModelPart body, ModelPart head,
                                  ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        body.pitch += pose.bodyPitch();
        body.yaw += pose.bodyYaw();
        body.roll += pose.bodyRoll();
        head.pitch += pose.headPitch();
        head.yaw += pose.headYaw();

        boolean rightMain = entity.getMainArm() == Arm.RIGHT;
        ModelPart main = rightMain ? rightArm : leftArm;
        ModelPart off = rightMain ? leftArm : rightArm;
        main.pitch += pose.mainArmPitch();
        main.yaw += pose.mainArmYaw() * (rightMain ? 1.0F : -1.0F);
        main.roll += pose.mainArmRoll() * (rightMain ? 1.0F : -1.0F);
        off.pitch += pose.offArmPitch();
        off.yaw += pose.offArmYaw() * (rightMain ? 1.0F : -1.0F);
        off.roll += pose.offArmRoll() * (rightMain ? 1.0F : -1.0F);

        ModelPart lead = rightMain ? rightLeg : leftLeg;
        ModelPart trail = rightMain ? leftLeg : rightLeg;
        lead.pitch += pose.leadLegPitch();
        trail.pitch += pose.trailLegPitch();
    }
}
