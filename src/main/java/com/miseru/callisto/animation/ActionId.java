package com.miseru.callisto.animation;

/** Stable network identifiers. Never reorder or reuse an assigned ID. */
public enum ActionId {
    TIBIA_SLASH(1, "slash", "slash_left"),
    TIBIA_THRUST(2, "thrust", "thrust_left"),
    TIBIA_SLASH_EXPANDED(3, "slash_expand", "slash_expand_left"),
    TIBIA_THRUST_EXPANDED(4, "thrust_expand", "thrust_expand_left"),
    TIBIA_JUMP_SLAM(5, "jump_slam", "jump_slam_left"),
    TIBIA_TEAR_PULL(6, "tear", "tear_left"),
    HUMAN_THEATRE(7, "human_theatre", "human_theatre_left"),
    TIBIA_COMBO_LEFT(8, "combo_left_slash", "combo_left_slash_left"),
    TIBIA_COMBO_RIGHT(9, "combo_right_slash", "combo_right_slash_left"),
    TIBIA_COMBO_DOWN(10, "combo_down", "combo_down_left"),
    TIBIA_COMBO_IMPALE(11, "combo_impale", "combo_impale_left"),
    TIBIA_COMBO_GROW(12, "combo_grow", "combo_grow_left"),
    TIBIA_COMBO_THROW(13, "combo_throw", "combo_throw_left"),
    TIBIA_COMBO_HOLD(14, "combo_hold", "combo_hold_left"),
    TIBIA_COMBO_HOLD_GROWN(15, "combo_hold_grown", "combo_hold_grown_left"),
    TIBIA_COMBO_SHRINK(16, "combo_shrink", "combo_shrink_left"),
    TIBIA_COMBO_JUMP_FINISHER(17, "combo_jump_finisher", "combo_jump_finisher_left");

    private final int networkId;
    private final String rightMainHandAnimation;
    private final String leftMainHandAnimation;

    ActionId(int networkId, String rightMainHandAnimation, String leftMainHandAnimation) {
        this.networkId = networkId;
        this.rightMainHandAnimation = rightMainHandAnimation;
        this.leftMainHandAnimation = leftMainHandAnimation;
    }

    public int networkId() { return networkId; }

    public String firstPersonAnimation(boolean rightMainHand) {
        return "fp_" + (rightMainHand ? rightMainHandAnimation : leftMainHandAnimation);
    }

    public static ActionId fromNetworkId(int id) {
        for (ActionId value : values()) if (value.networkId == id) return value;
        return null;
    }
}
