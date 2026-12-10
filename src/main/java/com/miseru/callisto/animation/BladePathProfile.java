package com.miseru.callisto.animation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Blade base/tip path in actor-local right/up/forward coordinates. */
public final class BladePathProfile {
    private final List<BladePathKeyframe> keyframes;
    private final float activeStart;
    private final float activeEnd;

    public BladePathProfile(List<BladePathKeyframe> keyframes, float activeStart, float activeEnd) {
        if (keyframes == null || keyframes.size() < 2) throw new IllegalArgumentException("blade path needs two keyframes");
        List<BladePathKeyframe> sorted = new ArrayList<>(keyframes);
        sorted.sort(Comparator.comparingDouble(BladePathKeyframe::progress));
        if (sorted.get(0).progress() > 0.001F || sorted.get(sorted.size()-1).progress() < 0.999F) {
            throw new IllegalArgumentException("blade path must cover 0..1");
        }
        this.keyframes = List.copyOf(sorted);
        this.activeStart = MotionCurves.clamp01(activeStart);
        this.activeEnd = MotionCurves.clamp01(activeEnd);
        if (this.activeEnd <= this.activeStart) throw new IllegalArgumentException("invalid active blade window");
    }

    public float activeStart() { return activeStart; }
    public float activeEnd() { return activeEnd; }
    public List<BladePathKeyframe> keyframes() { return keyframes; }

    public BladePathSample sample(float progress) {
        float t = MotionCurves.clamp01(progress);
        BladePathKeyframe previous = keyframes.get(0);
        for (int i = 1; i < keyframes.size(); i++) {
            BladePathKeyframe next = keyframes.get(i);
            if (t <= next.progress()) {
                float span = Math.max(1.0E-5F, next.progress() - previous.progress());
                float local = MotionCurves.apply(next.curve(), (t - previous.progress()) / span);
                return new BladePathSample(
                        BladePoint.lerp(previous.base(), next.base(), local),
                        BladePoint.lerp(previous.tip(), next.tip(), local)
                );
            }
            previous = next;
        }
        BladePathKeyframe last = keyframes.get(keyframes.size()-1);
        return new BladePathSample(last.base(), last.tip());
    }

    public List<BladePathSample> sampleSweep(int segments) {
        return sampleSweep(activeStart, activeEnd, segments);
    }

    public List<BladePathSample> sampleSweep(float fromProgress, float toProgress, int segments) {
        float start = Math.max(activeStart, Math.min(activeEnd, fromProgress));
        float end = Math.max(start, Math.min(activeEnd, toProgress));
        int count = Math.max(2, Math.min(48, segments));
        List<BladePathSample> samples = new ArrayList<>(count + 1);
        for (int i = 0; i <= count; i++) {
            float t = start + (end - start) * (i / (float)count);
            samples.add(sample(t));
        }
        return List.copyOf(samples);
    }
}
