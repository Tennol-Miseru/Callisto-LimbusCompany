package com.miseru.callisto.animation;

/**
 * First-person arm rotation offsets sampled from the exact shared ActionPose timeline.
 * Values are radians and use the same dominant-hand mirroring as BipedActionPoseAdapter.
 */
public record FirstPersonArmPose(float pitch, float yaw, float roll) {
    public static FirstPersonArmPose sample(ActionId id, ActionPose pose,
                                             boolean mainHand, boolean rightMain,
                                             float progress, float limbAngle, float limbDistance) {
        boolean physicalRightArm = mainHand ? rightMain : !rightMain;
        float walkPitch = TibiaComboMotion.walkArmPitch(limbAngle, limbDistance, physicalRightArm);
        float blend = mainHand && TibiaComboMotion.isCombo(id)
                ? TibiaComboMotion.mainArmBlendWeight(id, progress) : 1.0F;

        float authoredPitch = mainHand ? pose.mainArmPitch() : pose.offArmPitch();
        float authoredYaw = mainHand ? pose.mainArmYaw() : pose.offArmYaw();
        float authoredRoll = mainHand ? pose.mainArmRoll() : pose.offArmRoll();
        float side = rightMain ? 1.0F : -1.0F;

        // The first-person arm renderer has no Biped limb swing of its own. Add the
        // same vanilla walk phase explicitly; combo blend only affects the authored pose.
        return new FirstPersonArmPose(
                walkPitch + authoredPitch * blend,
                authoredYaw * side * blend,
                authoredRoll * side * blend
        );
    }
}
