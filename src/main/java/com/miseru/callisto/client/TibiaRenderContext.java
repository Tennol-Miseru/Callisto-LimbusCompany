package com.miseru.callisto.client;

import com.miseru.callisto.animation.ActionId;
import software.bernie.geckolib.animation.RawAnimation;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Thread-local holder context for GeckoLib item rendering.
 * The stack is pushed by first-person and living-entity render entry points,
 * then consumed by TibiaItemRenderer while the Tibia blade bone is rendered.
 */
public final class TibiaRenderContext {
    private static final ThreadLocal<Deque<LivingEntity>> HOLDERS =
            ThreadLocal.withInitial(ArrayDeque::new);

    private TibiaRenderContext() { }

    public static void push(LivingEntity holder) {
        if (holder != null) HOLDERS.get().push(holder);
    }

    public static void pop() {
        Deque<LivingEntity> stack = HOLDERS.get();
        if (stack.isEmpty()) return;
        stack.pop();
        if (stack.isEmpty()) HOLDERS.remove();
    }

    public static LivingEntity current() {
        Deque<LivingEntity> stack = HOLDERS.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    private static final RawAnimation EXPAND = RawAnimation.begin().thenPlay("animation.tibia.grow")
            .thenLoop("animation.tibia.grown");
    private static final RawAnimation GROWN = RawAnimation.begin().thenLoop("animation.tibia.grown");
    private static final RawAnimation RETRACT = RawAnimation.begin().thenPlayAndHold("animation.tibia.shrink");

    /** The actor timeline also drives the native clip if the stack ID arrives after its trigger packet. */
    public static RawAnimation heldAnimation(RawAnimation idle) {
        LivingEntity holder = current();
        if (holder == null) return idle;
        ActionId action = ActionPoseTracker.action(holder);
        if (action == null) return idle;
        return switch (action) {
            case TIBIA_COMBO_GROW -> EXPAND;
            case TIBIA_COMBO_HOLD_GROWN -> GROWN;
            case TIBIA_COMBO_SHRINK -> RETRACT;
            case TIBIA_JUMP_SLAM -> ActionPoseTracker.progress(holder, action, 0) < .78F ? EXPAND : RETRACT;
            default -> idle;
        };
    }
}