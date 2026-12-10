package com.miseru.callisto.animation;

public record BladePathKeyframe(float progress, BladePoint base, BladePoint tip, MotionCurve curve) {
    public BladePathKeyframe {
        progress = MotionCurves.clamp01(progress);
        if (base == null || tip == null || curve == null) throw new IllegalArgumentException("invalid blade keyframe");
    }
}
