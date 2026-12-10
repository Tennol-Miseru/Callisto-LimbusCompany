package com.miseru.callisto.animation;

public record ActionPhaseWindow(ActionPhaseType type, float start, float end, MotionCurve curve) {
    public ActionPhaseWindow {
        start = MotionCurves.clamp01(start);
        end = MotionCurves.clamp01(end);
        if (end < start) throw new IllegalArgumentException("phase end before start");
        if (type == null || curve == null) throw new IllegalArgumentException("phase type/curve required");
    }
    public boolean contains(float progress) {
        return progress >= start && (progress < end || (end >= 1.0F && progress <= 1.0F));
    }
}
