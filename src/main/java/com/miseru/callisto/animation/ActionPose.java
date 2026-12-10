package com.miseru.callisto.animation;

/** Actor-local humanoid pose. All rotations are radians; root motion is server-owned. */
public record ActionPose(
        float bodyPitch, float bodyYaw, float bodyRoll,
        float headPitch, float headYaw,
        float mainArmPitch, float mainArmYaw, float mainArmRoll,
        float offArmPitch, float offArmYaw, float offArmRoll,
        float leadLegPitch, float trailLegPitch
) {
    public static final ActionPose ZERO = new ActionPose(
            0,0,0, 0,0, 0,0,0, 0,0,0, 0,0
    );

    public static ActionPose lerp(ActionPose a, ActionPose b, float t) {
        return new ActionPose(
                MotionCurves.lerpUnwrapped(a.bodyPitch,b.bodyPitch,t),
                MotionCurves.lerpUnwrapped(a.bodyYaw,b.bodyYaw,t),
                MotionCurves.lerpUnwrapped(a.bodyRoll,b.bodyRoll,t),
                MotionCurves.lerpUnwrapped(a.headPitch,b.headPitch,t),
                MotionCurves.lerpUnwrapped(a.headYaw,b.headYaw,t),
                MotionCurves.lerpUnwrapped(a.mainArmPitch,b.mainArmPitch,t),
                MotionCurves.lerpUnwrapped(a.mainArmYaw,b.mainArmYaw,t),
                MotionCurves.lerpUnwrapped(a.mainArmRoll,b.mainArmRoll,t),
                MotionCurves.lerpUnwrapped(a.offArmPitch,b.offArmPitch,t),
                MotionCurves.lerpUnwrapped(a.offArmYaw,b.offArmYaw,t),
                MotionCurves.lerpUnwrapped(a.offArmRoll,b.offArmRoll,t),
                MotionCurves.lerpUnwrapped(a.leadLegPitch,b.leadLegPitch,t),
                MotionCurves.lerpUnwrapped(a.trailLegPitch,b.trailLegPitch,t)
        );
    }
}
