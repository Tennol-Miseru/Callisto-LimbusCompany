package com.miseru.callisto.animation;

/** Model animation in normalized action time; independent of terrain, FPS and network entities. */
public final class RedThreadMotion {
    public static final int STRANDS = 9;
    public static final int SEGMENTS = 3;
    private RedThreadMotion() {}
    public static boolean isPull(ActionId id) { return id == ActionId.TIBIA_TEAR_PULL || id == ActionId.HUMAN_THEATRE; }
    public static float burst(ActionId id) {
        ActionProfile p = ActionProfiles.get(id);
        return p.eventTick(ActionEventType.BURST, p.durationTicks()) / (float)p.durationTicks();
    }
    // One continuous gesture: reach, load, committed pull, release. No oscillation.
    public static float load(float p, float burst) {
        float t = MotionCurves.clamp01(p / burst);
        return t < .75F ? .36F * MotionCurves.smoothStep(t / .75F)
                : .36F + .64F * MotionCurves.whipCurve((t - .75F) / .25F);
    }
    public static float reveal(float p, float burst) {
        return MotionCurves.smoothStep(p / (burst * .24F));
    }
    public static float retract(float p, float burst) {
        return MotionCurves.smoothStep((p - burst) / (1F - burst));
    }
    public static float radius(int strand) { return 2.0F + (strand % 3) * .35F; }
    public static double angle(int strand) { return Math.PI * 2.0 * strand / STRANDS + .18; }
    public static float width(int strand) { return .055F + (strand % 3) * .006F; }
    public static float armBlend(float p) { return MotionCurves.smoothStep(p/.09F) * (1F-MotionCurves.smoothStep((p-.91F)/.09F)); }
    /** Camera-space grip in blocks. Sign -1 is left, +1 right. */
    public static float[] firstPersonGrip(float p, float burst, float sign) {
        float reach = reveal(p,burst), pull = load(p,burst), end = retract(p,burst);
        float x = sign * MotionCurves.lerp(.64F, .34F, reach);
        float y = MotionCurves.lerp(-.77F,-.57F,reach) + .42F*pull;
        float z = MotionCurves.lerp(-.40F,-.98F,reach) + .43F*pull;
        return new float[]{MotionCurves.lerp(x,sign*.64F,end), MotionCurves.lerp(y,-.77F,end), MotionCurves.lerp(z,-.40F,end)};
    }
}
