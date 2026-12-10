package com.miseru.callisto.animation;

public record BladePoint(float x, float y, float z) {
    public static BladePoint lerp(BladePoint a, BladePoint b, float t) {
        return new BladePoint(
                MotionCurves.lerp(a.x,b.x,t),
                MotionCurves.lerp(a.y,b.y,t),
                MotionCurves.lerp(a.z,b.z,t)
        );
    }
}
