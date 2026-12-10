package com.miseru.callisto.animation;

public final class MotionCurves {
    private MotionCurves() { }
    public static float clamp01(float x) { return Math.max(0.0F, Math.min(1.0F, x)); }
    public static float smoothStep(float x) {
        float t = clamp01(x);
        return t * t * (3.0F - 2.0F * t);
    }
    public static float snapOut(float x) {
        float t = clamp01(x);
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }
    public static float whipCurve(float x) { return snapOut(smoothStep(x)); }
    public static float easeIn(float x) { float t = clamp01(x); return t * t; }
    public static float apply(MotionCurve curve, float x) {
        return switch (curve) {
            case LINEAR -> clamp01(x);
            case SMOOTH -> smoothStep(x);
            case SNAP_OUT -> snapOut(x);
            case WHIP -> whipCurve(x);
            case EASE_IN -> easeIn(x);
        };
    }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    public static float lerpUnwrapped(float a, float b, float t) { return lerp(a, b, clamp01(t)); }
}
