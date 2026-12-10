package com.miseru.callisto.animation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Map;

public final class ActionProfiles {
    private static final Map<ActionId, ActionProfile> PROFILES = createProfiles();
    private ActionProfiles() { }
    public static ActionProfile get(ActionId id) {
        ActionProfile profile = PROFILES.get(id);
        if (profile == null) throw new IllegalArgumentException("No ActionProfile for " + id);
        return profile;
    }

    private static Map<ActionId, ActionProfile> createProfiles() {
        Map<ActionId, ActionProfile> map = new EnumMap<>(ActionId.class);

        map.put(ActionId.TIBIA_SLASH, profile(ActionId.TIBIA_SLASH, 12, MovementPolicy.NONE, "slash",
                poses(
                        key(0.00F, ActionPose.ZERO, MotionCurve.SMOOTH),
                        key(0.12F, pose(-0.05F, -0.08F, -0.05F, -0.04F, 0.05F, -0.42F, 0.18F, -0.30F, 0.10F, -0.12F, 0.16F, 0.05F, -0.08F), MotionCurve.SNAP_OUT),
                        key(0.30F, pose(-0.12F, 0.04F, 0.06F, 0.02F, -0.04F, -0.72F, 0.08F, -0.52F, 0.08F, 0.10F, 0.10F, -0.08F, 0.10F), MotionCurve.WHIP),
                        key(0.48F, pose(0.08F, 0.10F, 0.10F, 0.00F, -0.05F, 0.70F, -0.26F, 0.36F, -0.08F, 0.12F, -0.12F, 0.12F, -0.12F), MotionCurve.SNAP_OUT),
                        key(0.72F, pose(0.04F, 0.04F, 0.02F, 0.00F, 0.00F, 0.24F, -0.08F, 0.12F, 0.00F, 0.00F, 0.00F, 0.02F, -0.02F), MotionCurve.SMOOTH),
                        key(1.00F, ActionPose.ZERO, MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.12F),phase(ActionPhaseType.LOAD,.12F,.30F),
                        phase(ActionPhaseType.STRIKE,.30F,.38F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.38F,.48F,MotionCurve.SNAP_OUT),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.48F,.78F),phase(ActionPhaseType.RECOVERY,.78F,1)),
                events(event(ActionEventType.HIT,5),event(ActionEventType.SOUND,5),event(ActionEventType.RECOVERY_END,12)),
                slashPath(1.0F, 0.30F, 0.48F)));

        map.put(ActionId.TIBIA_THRUST, profile(ActionId.TIBIA_THRUST, 14, MovementPolicy.FORWARD_LUNGE, "thrust",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.16F,pose(-.12F,0,.02F,-.04F,0,-.42F,0,-.06F,.24F,0,.08F,-.10F,.12F),MotionCurve.SNAP_OUT),
                        key(.36F,pose(-.30F,0,.01F,0,0,-.88F,0,-.02F,.38F,0,.06F,-.18F,.20F),MotionCurve.WHIP),
                        key(.55F,pose(-.16F,0,0,0,0,-.18F,0,0,.14F,0,0,-.08F,.10F),MotionCurve.SNAP_OUT),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.16F),phase(ActionPhaseType.LOAD,.16F,.34F),
                        phase(ActionPhaseType.STRIKE,.34F,.45F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.45F,.55F),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.55F,.78F),phase(ActionPhaseType.RECOVERY,.78F,1)),
                events(event(ActionEventType.HIT,7),event(ActionEventType.SOUND,7),event(ActionEventType.RECOVERY_END,14)),
                thrustPath(1.0F,8.6F,.42F)));

        map.put(ActionId.TIBIA_SLASH_EXPANDED, profile(ActionId.TIBIA_SLASH_EXPANDED, 22, MovementPolicy.NONE, "slash_expand",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.18F,pose(-.12F,-.12F,-.10F,-.05F,.05F,-.62F,.20F,-.42F,.20F,-.18F,.22F,.10F,-.12F),MotionCurve.SNAP_OUT),
                        key(.38F,pose(-.20F,.04F,.08F,0,0,-1.02F,.10F,-.72F,.18F,.10F,.12F,-.14F,.16F),MotionCurve.WHIP),
                        key(.48F,pose(.18F,.16F,.18F,0,-.06F,.92F,-.32F,.54F,-.16F,.16F,-.18F,.18F,-.18F),MotionCurve.SNAP_OUT),
                        key(.72F,pose(.10F,.08F,.06F,0,0,.34F,-.10F,.18F,-.04F,.04F,-.04F,.06F,-.06F),MotionCurve.SMOOTH),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.18F),phase(ActionPhaseType.LOAD,.18F,.34F),
                        phase(ActionPhaseType.STRIKE,.34F,.38F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.38F,.48F),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.48F,.82F),phase(ActionPhaseType.RECOVERY,.82F,1)),
                events(event(ActionEventType.HIT,9),event(ActionEventType.SOUND,9),event(ActionEventType.RECOVERY_END,22)),
                slashPath(1.45F,.34F,.48F)));

        map.put(ActionId.TIBIA_THRUST_EXPANDED, profile(ActionId.TIBIA_THRUST_EXPANDED, 22, MovementPolicy.FORWARD_LUNGE, "thrust_expand",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.20F,pose(-.16F,0,.02F,0,0,-.52F,0,-.08F,.28F,0,.08F,-.14F,.18F),MotionCurve.SNAP_OUT),
                        key(.41F,pose(-.38F,0,0,0,0,-1.05F,0,-.02F,.46F,0,.06F,-.22F,.24F),MotionCurve.WHIP),
                        key(.51F,pose(-.20F,0,0,0,0,-.24F,0,0,.18F,0,0,-.10F,.12F),MotionCurve.SNAP_OUT),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.20F),phase(ActionPhaseType.LOAD,.20F,.36F),
                        phase(ActionPhaseType.STRIKE,.36F,.41F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.41F,.51F),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.51F,.82F),phase(ActionPhaseType.RECOVERY,.82F,1)),
                events(event(ActionEventType.HIT,10),event(ActionEventType.SOUND,10),event(ActionEventType.RECOVERY_END,22)),
                thrustPath(1.35F,11.2F,.82F)));

        map.put(ActionId.TIBIA_JUMP_SLAM, profile(ActionId.TIBIA_JUMP_SLAM, 48, MovementPolicy.JUMP_ARC, "grow",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.12F,pose(-.12F,-.06F,.02F,-.08F,0,-1.85F,.32F,-.54F,-.88F,-.18F,.68F,-.58F,.42F),MotionCurve.SNAP_OUT),
                        key(.26F,pose(-.08F,.02F,0,-.04F,0,-2.78F,.26F,-.38F,-1.45F,.18F,.48F,-.90F,.65F),MotionCurve.SMOOTH),
                        key(.40F,pose(.52F,-.42F,-.16F,-.18F,.16F,-.58F,-.48F,.32F,.52F,-.30F,.75F,-.58F,.48F),MotionCurve.SNAP_OUT),
                        key(.56F,pose(.18F,.02F,0,0,0,.60F,-.04F,-.26F,.26F,-.12F,-.22F,.10F,.10F),MotionCurve.SMOOTH),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.16F),phase(ActionPhaseType.LOAD,.16F,.26F),
                        phase(ActionPhaseType.STRIKE,.26F,.40F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.40F,.48F),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.48F,.62F),phase(ActionPhaseType.RECOVERY,.62F,1)),
                events(event(ActionEventType.DESCENT,9),event(ActionEventType.LANDING,10),event(ActionEventType.RECOVERY_END,48)),null));

        map.put(ActionId.TIBIA_TEAR_PULL, profile(ActionId.TIBIA_TEAR_PULL, 40, MovementPolicy.NONE, "tear_start",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.22F,pose(.16F,-.04F,.02F,.04F,0,-.12F,0,.05F,-.62F,.04F,-.20F,.08F,-.08F),MotionCurve.SNAP_OUT),
                        key(.64F,pose(.06F,.08F,0,0,0,-.18F,0,.06F,-.82F,.12F,-.30F,-.08F,.10F),MotionCurve.SMOOTH),
                        key(.76F,pose(-.04F,.10F,0,0,0,-.18F,0,.06F,-.92F,.12F,-.34F,-.08F,.10F),MotionCurve.SMOOTH),
                        key(.85F,pose(-.18F,.16F,.03F,0,0,-.25F,0,.08F,-2.02F,.12F,-.42F,-.14F,.12F),MotionCurve.WHIP),
                        key(.90F,pose(-.12F,.10F,0,0,0,-.18F,0,.05F,-1.85F,.10F,-.30F,-.08F,.08F),MotionCurve.SMOOTH),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.22F),phase(ActionPhaseType.LOAD,.22F,.70F),
                        phase(ActionPhaseType.STRIKE,.70F,.80F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.80F,.90F),
                        phase(ActionPhaseType.RECOVERY,.90F,1)),
                events(event(ActionEventType.BURST,34),event(ActionEventType.RECOVERY_END,40)),null));

        map.put(ActionId.HUMAN_THEATRE, profile(ActionId.HUMAN_THEATRE, 24, MovementPolicy.NONE, "human_theatre",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.25F,pose(.14F,-.04F,.02F,.03F,0,-.12F,0,.05F,-.62F,.04F,-.20F,.04F,-.04F),MotionCurve.SNAP_OUT),
                        key(.68F,pose(.02F,.08F,0,0,0,-.18F,0,.06F,-.85F,.12F,-.30F,-.10F,.10F),MotionCurve.SMOOTH),
                        key(.84F,pose(-.18F,.16F,.03F,0,0,-.25F,0,.08F,-2.02F,.12F,-.42F,-.14F,.12F),MotionCurve.WHIP),
                        key(.91F,pose(-.12F,.10F,0,0,0,-.18F,0,.05F,-1.85F,.10F,-.30F,-.08F,.08F),MotionCurve.SMOOTH),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.25F),phase(ActionPhaseType.LOAD,.25F,.68F),
                        phase(ActionPhaseType.STRIKE,.68F,.78F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.78F,.88F),
                        phase(ActionPhaseType.RECOVERY,.88F,1)),
                events(event(ActionEventType.BURST,20),event(ActionEventType.RECOVERY_END,24)),null));

        TibiaComboMotion.register(map);
        // Reserved legacy network action ID 17. The active six-hit combo no longer starts this action.
        map.put(ActionId.TIBIA_COMBO_JUMP_FINISHER, profile(ActionId.TIBIA_COMBO_JUMP_FINISHER, 64,
                MovementPolicy.JUMP_ARC, "grow",
                poses(
                        key(0,ActionPose.ZERO,MotionCurve.SMOOTH),
                        key(.10F,pose(-.10F,-.10F,.02F,-.06F,0,-.96F,.12F,-.34F,-.24F,-.08F,.18F,.22F,-.18F),MotionCurve.SNAP_OUT),
                        key(.24F,pose(-.06F,.02F,0,-.04F,0,-.72F,.02F,-.42F,-.18F,.08F,-.10F,-.22F,.26F),MotionCurve.SMOOTH),
                        key(.38F,pose(.30F,.08F,-.04F,.02F,0,1.02F,-.12F,-.52F,.46F,-.22F,-.44F,.20F,.20F),MotionCurve.SNAP_OUT),
                        key(.54F,pose(.18F,.02F,0,0,0,.62F,-.04F,-.28F,.26F,-.12F,-.22F,.10F,.10F),MotionCurve.SMOOTH),
                        key(1,ActionPose.ZERO,MotionCurve.SMOOTH)),
                phases(phase(ActionPhaseType.ANTICIPATION,0,.14F),phase(ActionPhaseType.LOAD,.14F,.28F),
                        phase(ActionPhaseType.STRIKE,.28F,.42F,MotionCurve.WHIP),phase(ActionPhaseType.CONTACT,.42F,.50F),
                        phase(ActionPhaseType.FOLLOW_THROUGH,.50F,.64F),phase(ActionPhaseType.RECOVERY,.64F,1)),
                events(event(ActionEventType.DESCENT,12),event(ActionEventType.LANDING,13),
                        event(ActionEventType.RECOVERY_END,64)),null));
        return Map.copyOf(map);
    }

    private static ActionProfile profile(ActionId id,int duration,MovementPolicy movement,String weapon,
            List<PoseKeyframe> poses,List<ActionPhaseWindow> phases,List<ActionEventMarker> events,BladePathProfile path) {
        Map<WeaponHand, BladePathProfile> paths = path == null
                ? Map.of() : Map.of(WeaponHand.MAIN, path);
        return new ActionProfile(id,duration,movement,weapon,poses,phases,events,paths);
    }
    private static ActionPose pose(float bp,float by,float br,float hp,float hy,
            float mp,float my,float mr,float op,float oy,float or,float lp,float tp) {
        return new ActionPose(bp,by,br,hp,hy,mp,my,mr,op,oy,or,lp,tp);
    }
    private static PoseKeyframe key(float t,ActionPose p,MotionCurve c) { return new PoseKeyframe(t,p,c); }
    private static List<PoseKeyframe> poses(PoseKeyframe... keys) { return List.of(keys); }
    private static ActionPhaseWindow phase(ActionPhaseType t,float a,float b) { return phase(t,a,b,MotionCurve.SMOOTH); }
    private static ActionPhaseWindow phase(ActionPhaseType t,float a,float b,MotionCurve c) { return new ActionPhaseWindow(t,a,b,c); }
    private static List<ActionPhaseWindow> phases(ActionPhaseWindow... phases) { return List.of(phases); }
    private static ActionEventMarker event(ActionEventType t,int tick) { return new ActionEventMarker(t,tick); }
    private static List<ActionEventMarker> events(ActionEventMarker... events) { return List.of(events); }

    private static BladePathProfile slashPath(float scale,float activeStart,float activeEnd) {
        return new BladePathProfile(List.of(
                blade(0,.62F,1.02F,.42F,1.45F,1.12F,1.15F,MotionCurve.SMOOTH),
                blade(.22F,.55F,1.00F,1.65F,3.00F,.92F,2.55F,MotionCurve.SNAP_OUT),
                blade(.52F,-.15F,.92F,2.55F,-3.45F,.82F,5.80F,MotionCurve.WHIP),
                blade(.78F,-.62F,.82F,1.60F,-2.00F,.76F,3.80F,MotionCurve.SMOOTH),
                blade(1,-.15F,.98F,.35F,.70F,1.08F,.75F,MotionCurve.SMOOTH)
        ).stream().map(k -> new BladePathKeyframe(k.progress(),
                new BladePoint(k.base().x()*scale,k.base().y(),k.base().z()*scale),
                new BladePoint(k.tip().x()*scale,k.tip().y(),k.tip().z()*scale),k.curve())).toList(),
                activeStart,activeEnd);
    }
    private static BladePathKeyframe blade(float t,float bx,float by,float bz,float tx,float ty,float tz,MotionCurve c) {
        return new BladePathKeyframe(t,new BladePoint(bx,by,bz),new BladePoint(tx,ty,tz),c);
    }
    private static BladePathProfile thrustPath(float scale,float reach,float width) {
        return new BladePathProfile(List.of(
                blade(0,.38F,1.05F,.35F,.48F,1.02F,1.05F,MotionCurve.SMOOTH),
                blade(.25F,.30F,1.02F,1.45F,.34F,1.00F,reach*.58F,MotionCurve.SNAP_OUT),
                blade(.52F,.26F,1.00F,2.00F,.28F,.98F,reach,MotionCurve.WHIP),
                blade(.72F,.30F,1.02F,1.30F,.32F,1.00F,reach*.72F,MotionCurve.SNAP_OUT),
                blade(1,.38F,1.05F,.35F,.48F,1.02F,1.05F,MotionCurve.SMOOTH)
        ).stream().map(k -> new BladePathKeyframe(k.progress(),
                new BladePoint(k.base().x()*scale,k.base().y(),k.base().z()*scale),
                new BladePoint(k.tip().x()*scale,k.tip().y(),k.tip().z()*scale),k.curve())).toList(),
                .34F,.62F);
    }
}
