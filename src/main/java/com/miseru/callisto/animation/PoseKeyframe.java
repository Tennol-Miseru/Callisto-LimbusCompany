package com.miseru.callisto.animation;

public record PoseKeyframe(float progress, ActionPose pose, MotionCurve curve) {
    public PoseKeyframe {
        progress = MotionCurves.clamp01(progress);
        if (pose == null) pose = ActionPose.ZERO;
        if (curve == null) curve = MotionCurve.SMOOTH;
    }
}
