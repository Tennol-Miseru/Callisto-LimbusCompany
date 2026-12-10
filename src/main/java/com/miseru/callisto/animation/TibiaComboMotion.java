package com.miseru.callisto.animation;

import java.util.List;
import java.util.Map;

/** Six input-driven attacks and the carry poses between inputs. Jump Slam remains a separate manual skill. */
public final class TibiaComboMotion {
    public static final int HOLD_TICKS = 60;
    private static final int CARRY_POSE_TICKS = Integer.MAX_VALUE;
    private static final ActionId[] STEPS = {ActionId.TIBIA_COMBO_LEFT, ActionId.TIBIA_COMBO_RIGHT,
            ActionId.TIBIA_COMBO_DOWN, ActionId.TIBIA_COMBO_IMPALE, ActionId.TIBIA_COMBO_GROW,
            ActionId.TIBIA_COMBO_THROW};
    private TibiaComboMotion() {}
    public static ActionId action(int step) { return STEPS[step - 1]; }
    public static boolean isCombo(ActionId id) {
        return id != null && id.networkId() >= 8 && id.networkId() <= 16;
    }
    public static boolean isImpalementAction(ActionId id) {
        return id == ActionId.TIBIA_COMBO_IMPALE || id == ActionId.TIBIA_COMBO_GROW
                || id == ActionId.TIBIA_COMBO_THROW || id == ActionId.TIBIA_COMBO_HOLD
                || id == ActionId.TIBIA_COMBO_HOLD_GROWN;
    }
    /**
     * Blend envelope shared by the third-person Biped pose and first-person hand rig.
     * Carry/impalement poses stay fully attached; the three opening combo swings blend
     * in and out around their authored peak to avoid snapping against the vanilla grip.
     */
    public static float mainArmBlendWeight(ActionId id, float progress) {
        if (!isCombo(id) || isImpalementAction(id)) return 1.0F;
        float t = Math.max(0.0F, Math.min(1.0F, progress));
        return Math.min(1.0F, Math.min(t, 1.0F - t) * 9.0F);
    }
    public static int next(int step) { return step >= 6 ? 1 : step + 1; }

    /**
     * Expected blade-size curve used by action invariants and TibiaItemRenderer.
     * The dedicated renderer applies this scale directly to GeckoLib's blade bone,
     * preserving the hand, haft and ribcage dimensions in both perspectives.
     */
    public static float weaponModelScale(ActionId id, float progress) {
        if (id == null || progress < 0.0F) return 1.0F;
        float t = Math.max(0.0F, Math.min(1.0F, progress));
        if (id == ActionId.TIBIA_COMBO_GROW) {
            // Fifth hit reaches full blade size in the first 4 of its 20 ticks.
            // Faster onset keeps the enlarged edge visible in first person before impact.
            float grow = MotionCurves.smoothStep(Math.min(1.0F, t / 0.20F));
            return 1.0F + 0.35F * grow;
        }
        if (id == ActionId.TIBIA_COMBO_HOLD_GROWN) return 1.35F;
        if (id == ActionId.TIBIA_COMBO_THROW) {
            if (t <= 0.55F) return 1.35F;
            float shrink = MotionCurves.smoothStep((t - 0.55F) / 0.45F);
            return 1.35F - 0.35F * shrink;
        }
        if (id == ActionId.TIBIA_COMBO_SHRINK) {
            return 1.35F - 0.35F * MotionCurves.smoothStep(t);
        }
        if (id == ActionId.TIBIA_JUMP_SLAM) {
            // Jump Slam: grow during wind-up, hold through the landing/impact window,
            // then shrink during the recovery part of the shared 48-tick timeline.
            // 48 ticks total: reach full size in 3 ticks instead of 9, so the
            // first-person blade is visibly enlarged during the early wind-up.
            if (t <= 0.0625F) {
                return 1.0F + 0.35F * MotionCurves.smoothStep(t / 0.0625F);
            }
            if (t <= 0.78F) return 1.35F;
            float shrink = MotionCurves.smoothStep((t - 0.78F) / 0.20F);
            return 1.35F - 0.35F * shrink;
        }
        return 1.0F;
    }

    /** Kept as a compatibility alias for existing tests/call sites. */
    public static float firstPersonModelScale(ActionId id, float progress) {
        return weaponModelScale(id, progress);
    }
    private static ActionPose p(float body, float pitch, float yaw, float roll, float lean) {
        // The weapon is now rigidly attached to the main hand. The off arm counterbalances
        // the swing instead of remaining a static, detached pose.
        float offPitch = -.18F + pitch * .09F;
        float offYaw = -.10F - yaw * .22F;
        float offRoll = .16F - roll * .18F;
        return new ActionPose(lean * .78F, body * .78F, -yaw * .06F, -lean*.25F, -body*.35F,
                pitch, yaw, roll, offPitch, offYaw, offRoll, -.18F - lean*.85F, .15F + lean*.70F);
    }
    private static PoseKeyframe k(float t, ActionPose pose, MotionCurve curve) { return new PoseKeyframe(t,pose,curve); }
    /** Raised, forward carry pose used while the fourth-hit victim remains impaled. */
    private static final ActionPose CARRY = p(0,-.95F,0,-.08F,-.08F);
    /** Blade extended through the target immediately before the upward lift. */
    private static final ActionPose IMPALE = p(-.05F,-.30F,0,.04F,.18F);
    private static ActionPhaseWindow w(ActionPhaseType type,float a,float b) {return new ActionPhaseWindow(type,a,b,MotionCurve.SMOOTH);}
    private static ActionProfile profile(ActionId id,int duration,int hit,String weapon, List<PoseKeyframe> keys,BladePathProfile path) {
        float h=hit/(float)duration;
        List<ActionPhaseWindow> phases=hit==0 ? List.of(w(ActionPhaseType.LOAD,0,1)) : List.of(
            w(ActionPhaseType.ANTICIPATION,0,h*.50F),w(ActionPhaseType.STRIKE,h*.50F,h-.05F),
            w(ActionPhaseType.CONTACT,h-.05F,h+.05F),w(ActionPhaseType.FOLLOW_THROUGH,h+.05F,.83F),w(ActionPhaseType.RECOVERY,.83F,1));
        List<ActionEventMarker> events=hit==0?List.of():List.of(new ActionEventMarker(ActionEventType.HIT,hit),new ActionEventMarker(ActionEventType.SOUND,hit));
        return new ActionProfile(id,duration,MovementPolicy.NONE,weapon,keys,phases,events,
                path==null?Map.of():Map.of(WeaponHand.MAIN,path));
    }
    public static void register(Map<ActionId,ActionProfile> map) {
        map.put(action(1), profile(action(1),12,5,"combo_left_slash",List.of(
            k(0,ActionPose.ZERO,MotionCurve.SMOOTH),k(.25F,p(.35F,-.92F,.98F,.38F,-.06F),MotionCurve.SMOOTH),
            k(.50F,p(-.38F,-.52F,-1.18F,-.38F,.10F),MotionCurve.WHIP),k(.72F,p(-.22F,-.24F,-.78F,-.22F,.05F),MotionCurve.SMOOTH),k(1,ActionPose.ZERO,MotionCurve.SMOOTH)),sweep(true)));
        map.put(action(2), profile(action(2),12,5,"combo_right_slash",List.of(
            k(0,ActionPose.ZERO,MotionCurve.SMOOTH),k(.25F,p(-.35F,-.92F,-.98F,-.38F,-.06F),MotionCurve.SMOOTH),
            k(.50F,p(.38F,-.52F,1.18F,.38F,.10F),MotionCurve.WHIP),k(.72F,p(.22F,-.24F,.78F,.22F,.05F),MotionCurve.SMOOTH),k(1,ActionPose.ZERO,MotionCurve.SMOOTH)),sweep(false)));
        map.put(action(3), profile(action(3),16,7,"combo_down",List.of(
            k(0,ActionPose.ZERO,MotionCurve.SMOOTH),k(.25F,p(.38F,-2.65F,.24F,-.40F,-.24F),MotionCurve.SMOOTH),
            k(.49F,p(-.45F,-.42F,-.48F,.38F,.56F),MotionCurve.WHIP),k(.72F,p(0,.28F,0,.08F,.13F),MotionCurve.SMOOTH),k(1,ActionPose.ZERO,MotionCurve.SMOOTH)),vertical()));
        // Fourth hit: drive the blade through the target, pause on the impact pose,
        // then raise the impaled target into a stable carry position.
        map.put(action(4), profile(action(4),20,7,"combo_impale",List.of(
            k(0,ActionPose.ZERO,MotionCurve.SMOOTH),
            k(.15F,p(.10F,.72F,-.10F,.12F,-.14F),MotionCurve.SMOOTH),
            k(.30F,p(-.08F,.18F,.04F,.12F,.20F),MotionCurve.SNAP_OUT),
            k(.35F,IMPALE,MotionCurve.WHIP),
            k(.66F,p(0,-.78F,0,-.06F,-.10F),MotionCurve.SNAP_OUT),
            k(.84F,CARRY,MotionCurve.SMOOTH),
            k(1,CARRY,MotionCurve.SMOOTH)),thrust()));
        map.put(action(5), profile(action(5),20,10,"combo_grow",List.of(
            k(0,CARRY,MotionCurve.SMOOTH),k(.28F,p(.26F,-2.18F,.18F,-.26F,-.22F),MotionCurve.SMOOTH),
            k(.50F,CARRY,MotionCurve.WHIP),k(1,CARRY,MotionCurve.SMOOTH)),null));
        map.put(action(6), profile(action(6),18,10,"combo_throw",List.of(
            k(0,CARRY,MotionCurve.SMOOTH),
            // Load: lift the weapon above the shoulder line before the downward strike.
            k(.22F,p(-.10F,-1.52F,0F,-.12F,-.20F),MotionCurve.SMOOTH),
            k(.30F,p(-.08F,-1.28F,0F,-.10F,-.18F),MotionCurve.SMOOTH),
            // Start the descending arc before impact; keep the captive above the ground.
            k(.42F,p(-.04F,-.62F,0F,-.06F,.04F),MotionCurve.SMOOTH),
            // Release on the descending stroke at tick 10/18. The projectile itself
            // keeps its independent forward/upward velocity in CallistoCombat.
            k(10F/18F,p(.06F,0.0F,0F,.04F,.32F),MotionCurve.WHIP),
            // Follow-through continues downward after the captive has been released.
            k(.78F,p(.10F,.92F,0F,.10F,.38F),MotionCurve.SMOOTH),
            k(1,ActionPose.ZERO,MotionCurve.SMOOTH)),null));
        for (ActionId id: List.of(ActionId.TIBIA_COMBO_HOLD,ActionId.TIBIA_COMBO_HOLD_GROWN)) {
            map.put(id,profile(id,CARRY_POSE_TICKS,0,id==ActionId.TIBIA_COMBO_HOLD?"combo_hold":"combo_hold_grown",
                    List.of(k(0,CARRY,MotionCurve.SMOOTH),k(1,CARRY,MotionCurve.SMOOTH)),null));
        }
        map.put(ActionId.TIBIA_COMBO_SHRINK, profile(ActionId.TIBIA_COMBO_SHRINK,8,0,"shrink",
                List.of(k(0,ActionPose.ZERO,MotionCurve.SMOOTH),k(1,ActionPose.ZERO,MotionCurve.SMOOTH)),null));
    }
    private static BladePathKeyframe b(float t,float x,float y,float z,float tx,float ty,float tz) {
        return new BladePathKeyframe(t,new BladePoint(x,y,z),new BladePoint(tx,ty,tz),MotionCurve.LINEAR);
    }
    private static BladePathProfile sweep(boolean reverse) {
        float s=reverse?-1:1;
        return new BladePathProfile(List.of(b(0,.3F,.65F,.3F,3*s,.65F,1),b(.25F,.3F,.65F,.4F,5*s,.65F,1.4F),
            b(.35F,.2F,.65F,.5F,4*s,.7F,4.7F),b(.42F,.1F,.65F,.6F,0,.7F,6.2F),b(.50F,-.2F,.65F,.5F,-4*s,.7F,4.7F),
            b(.65F,-.3F,.65F,.4F,-5*s,.65F,1.4F),b(1,.3F,.65F,.3F,0,.65F,1)),.25F,.65F);
    }
    private static BladePathProfile vertical() { return new BladePathProfile(List.of(
        b(0,.15F,.8F,.2F,.1F,4.5F,.5F),b(.25F,.15F,.8F,.3F,.1F,5.1F,1.4F),b(.35F,.12F,.8F,.4F,.1F,3.7F,4.5F),
        b(.44F,.1F,.65F,.5F,.1F,.8F,6.2F),b(.52F,.1F,.5F,.6F,.1F,-.25F,4.8F),b(1,.3F,.65F,.3F,.1F,.6F,1)),.30F,.55F); }
    private static BladePathProfile thrust() { return new BladePathProfile(List.of(
        b(0,.3F,.65F,.1F,.3F,.65F,1),b(.25F,.3F,.65F,.2F,.3F,.65F,2),b(.44F,.3F,.65F,.6F,.3F,.65F,8.6F),
        b(.65F,.3F,.65F,.6F,.3F,.65F,8.6F),b(1,.3F,.65F,.6F,.3F,.65F,8.6F)),.25F,.65F); }
    /**
     * Weapon socket in actor-local coordinates: x lateral, y above the feet, z forward.
     * The arm pivot is the actual Biped shoulder pivot; the socket is measured along the
     * held blade axis and uses the same Euler order as the third-person arm pose adapter.
     */
    public static BladePoint attachment(ActionId id,float progress,boolean grown) {
        return attachment(id,progress,grown,true);
    }

    public static BladePoint attachment(ActionId id,float progress,boolean grown,boolean rightMain) {
        return attachment(id, progress, grown, rightMain, 0.0F);
    }

    /**
     * Main-hand socket including the exact vanilla limb swing used by BipedEntityModel.
     * The same limb phase is read by the server rig and the client render correction, so
     * strafing/walking cannot move the rendered hand away from the impaled target.
     */
    public static BladePoint attachment(ActionId id,float progress,boolean grown,boolean rightMain,float walkPitch) {
        ActionPose pose=withWalkPitch(ActionProfiles.get(id).samplePose(progress), walkPitch);
        float grow=id==ActionId.TIBIA_COMBO_GROW?MotionCurves.smoothStep(progress/.50F):(grown?1F:0F);
        double[] rotated=rotateArm(0,.625,-(2.05+.55*grow),pose,rightMain);
        double pivotX=rightMain?-.3125:.3125;
        return new BladePoint((float)(pivotX+rotated[0]),(float)(1.375-rotated[1]),(float)-rotated[2]);
    }

    /** Unit direction of the blade axis in the same actor-local basis as {@link #attachment}. */
    public static BladePoint weaponForward(ActionId id,float progress,boolean grown) {
        return weaponForward(id,progress,grown,true);
    }

    public static BladePoint weaponForward(ActionId id,float progress,boolean grown,boolean rightMain) {
        return weaponForward(id, progress, grown, rightMain, 0.0F);
    }

    public static BladePoint weaponForward(ActionId id,float progress,boolean grown,boolean rightMain,float walkPitch) {
        ActionPose pose=withWalkPitch(ActionProfiles.get(id).samplePose(progress), walkPitch);
        double[] rotated=rotateArm(0,0,-1,pose,rightMain);
        return new BladePoint((float)rotated[0],(float)-rotated[1],(float)-rotated[2]);
    }

    /** Vanilla BipedEntityModel's dominant-arm walk swing from its limb animator inputs. */
    public static float walkArmPitch(float limbAngle, float limbDistance, boolean rightMain) {
        double phase = limbAngle * 0.6662F + (rightMain ? Math.PI : 0.0D);
        return (float)Math.cos(phase) * limbDistance;
    }

    private static ActionPose withWalkPitch(ActionPose pose, float walkPitch) {
        if (Math.abs(walkPitch) < 1.0E-6F) return pose;
        return new ActionPose(pose.bodyPitch(), pose.bodyYaw(), pose.bodyRoll(),
                pose.headPitch(), pose.headYaw(),
                pose.mainArmPitch() + walkPitch, pose.mainArmYaw(), pose.mainArmRoll(),
                pose.offArmPitch(), pose.offArmYaw(), pose.offArmRoll(),
                pose.leadLegPitch(), pose.trailLegPitch());
    }

    private static double[] rotateArm(double x,double y,double z,ActionPose pose,boolean rightMain) {
        // BipedActionPoseAdapter mirrors yaw and roll for a left dominant arm.
        double armYaw=pose.mainArmYaw()*(rightMain?1.0D:-1.0D);
        double armRoll=pose.mainArmRoll()*(rightMain?1.0D:-1.0D);
        double cx=Math.cos(pose.mainArmPitch()),sx=Math.sin(pose.mainArmPitch());
        double cy=Math.cos(armYaw),sy=Math.sin(armYaw);
        double cz=Math.cos(armRoll),sz=Math.sin(armRoll);
        double y1=y*cx-z*sx,z1=y*sx+z*cx;
        double x2=x*cy+z1*sy,z2=-x*sy+z1*cy;
        double x3=x2*cz-y1*sz,y3=x2*sz+y1*cz;
        return new double[]{x3,y3,z2};
    }
}
