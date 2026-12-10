package com.miseru.callisto.animation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ActionProfile {
    private final ActionId id;
    private final int durationTicks;
    private final MovementPolicy movementPolicy;
    private final String weaponAnimation;
    private final List<PoseKeyframe> poseKeyframes;
    private final List<ActionPhaseWindow> phases;
    private final List<ActionEventMarker> events;
    private final Map<WeaponHand, BladePathProfile> bladePaths;

    public ActionProfile(ActionId id, int durationTicks, MovementPolicy movementPolicy, String weaponAnimation,
                         List<PoseKeyframe> poseKeyframes, List<ActionPhaseWindow> phases,
                         List<ActionEventMarker> events, Map<WeaponHand, BladePathProfile> bladePaths) {
        if (id == null || durationTicks <= 0) throw new IllegalArgumentException("invalid action profile");
        this.id = id;
        this.durationTicks = durationTicks;
        this.movementPolicy = movementPolicy == null ? MovementPolicy.NONE : movementPolicy;
        this.weaponAnimation = weaponAnimation == null ? "" : weaponAnimation;
        this.poseKeyframes = poseKeyframes.stream().sorted(Comparator.comparingDouble(PoseKeyframe::progress)).toList();
        this.phases = phases.stream().sorted(Comparator.comparingDouble(ActionPhaseWindow::start)).toList();
        this.events = events.stream().sorted(Comparator.comparingInt(ActionEventMarker::tick)).toList();
        this.bladePaths = bladePaths == null ? Map.of() : Map.copyOf(bladePaths);
        if (this.poseKeyframes.size() < 2
                || this.poseKeyframes.get(0).progress() > 0.001F
                || this.poseKeyframes.get(this.poseKeyframes.size()-1).progress() < 0.999F) {
            throw new IllegalArgumentException(id + " pose keys must cover 0..1");
        }
        if (this.phases.isEmpty() || this.phases.get(0).start() > 0.001F
                || this.phases.get(this.phases.size()-1).end() < 0.999F) {
            throw new IllegalArgumentException(id + " phases must cover 0..1");
        }
        for (int i = 1; i < this.phases.size(); i++) {
            float gap = this.phases.get(i).start() - this.phases.get(i-1).end();
            if (Math.abs(gap) > 0.001F) {
                throw new IllegalArgumentException(id + " phase gap/overlap at " + i);
            }
        }
        for (ActionEventMarker marker : this.events) {
            if (marker.tick() > durationTicks) throw new IllegalArgumentException(id + " event after duration");
        }
    }

    public ActionId id() { return id; }
    public int durationTicks() { return durationTicks; }
    public MovementPolicy movementPolicy() { return movementPolicy; }
    public String weaponAnimation() { return weaponAnimation; }
    public List<PoseKeyframe> poseKeyframes() { return poseKeyframes; }
    public List<ActionPhaseWindow> phases() { return phases; }
    public List<ActionEventMarker> events() { return events; }
    /** Main-hand convenience accessor retained for the current single-weapon combat path. */
    public BladePathProfile bladePath() { return bladePath(WeaponHand.MAIN); }
    public BladePathProfile bladePath(WeaponHand hand) { return bladePaths.get(hand); }
    public Map<WeaponHand, BladePathProfile> bladePaths() { return bladePaths; }
    public BladePathSample sampleBladePath(WeaponHand hand, float progress) {
        BladePathProfile path = bladePath(hand);
        return path == null ? null : path.sample(progress);
    }

    public int eventTick(ActionEventType type, int fallback) {
        return events.stream().filter(event -> event.type() == type).mapToInt(ActionEventMarker::tick).findFirst().orElse(fallback);
    }

    /** Returns every occurrence, allowing future multi-hit and delayed-echo actions. */
    public List<Integer> eventTicks(ActionEventType type) {
        return events.stream().filter(event -> event.type() == type)
                .map(ActionEventMarker::tick).toList();
    }

    public ActionPhaseWindow phaseWindowAt(float progress) {
        float t = MotionCurves.clamp01(progress);
        for (ActionPhaseWindow phase : phases) if (phase.contains(t)) return phase;
        return null;
    }

    public ActionPhaseType phaseAt(float progress) {
        ActionPhaseWindow phase = phaseWindowAt(progress);
        return phase == null ? ActionPhaseType.IDLE : phase.type();
    }

    public ActionPose samplePose(float progress) {
        float t = MotionCurves.clamp01(progress);
        PoseKeyframe previous = poseKeyframes.get(0);
        for (int i = 1; i < poseKeyframes.size(); i++) {
            PoseKeyframe next = poseKeyframes.get(i);
            if (t <= next.progress()) {
                float span = Math.max(1.0E-5F, next.progress() - previous.progress());
                float local = MotionCurves.apply(next.curve(), (t - previous.progress()) / span);
                return ActionPose.lerp(previous.pose(), next.pose(), local);
            }
            previous = next;
        }
        return poseKeyframes.get(poseKeyframes.size()-1).pose();
    }
}
