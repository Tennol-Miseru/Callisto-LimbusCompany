package com.miseru.callisto.mixin.client;

import com.miseru.callisto.MiseruClient;
import net.minecraft.client.Keyboard;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class SpotlightKeyMixin {
    @Unique private int callisto$consumedKey = Integer.MIN_VALUE;

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void callisto$spotlight(long window, int key, int scan, int action, int mods, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS && MiseruClient.handleSpotlightKey(key, scan, mods)) {
            callisto$consumedKey = key;
            ci.cancel();
        } else if (callisto$consumedKey == key) {
            if (action == GLFW.GLFW_RELEASE) callisto$consumedKey = Integer.MIN_VALUE;
            ci.cancel();
        }
    }
}
