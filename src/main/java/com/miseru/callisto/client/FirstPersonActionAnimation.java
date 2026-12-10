package com.miseru.callisto.client;

import com.miseru.callisto.animation.ActionId;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Compatibility bridge retained for existing client call sites.
 * First-person Tibia motion is now rendered natively from ActionPoseTracker by
 * HeldItemRendererRedThreadMixin, so a second FPPAL animation must not run in parallel.
 */
public final class FirstPersonActionAnimation {
    private FirstPersonActionAnimation() { }

    /** Returns false: the shared native ActionPose renderer owns first-person motion. */
    public static boolean playAction(ClientPlayerEntity player, ActionId actionId) {
        return false;
    }

    public static void stop() { }
    public static boolean ownsAnimation() { return false; }
    public static boolean isAvailable() { return false; }
}
