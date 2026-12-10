package com.miseru.callisto.animation;

public record ActionInstance(ActionId actionId, int serial, long startTick, int durationTicks) {
    public float progress(long worldTick, float partialTick) {
        if (durationTicks <= 0) return 1.0F;
        return MotionCurves.clamp01(((worldTick - startTick) + partialTick) / durationTicks);
    }
    public boolean expired(long worldTick) { return worldTick - startTick >= durationTicks; }
}
