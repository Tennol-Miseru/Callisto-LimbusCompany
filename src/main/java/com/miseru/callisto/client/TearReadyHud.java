package com.miseru.callisto.client;

import com.miseru.callisto.MiseruClient;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/**
 * Cooldown icon beside the left edge of the hotbar.
 *
 * <p>The icon is shown <em>while the tear skill is cooling down</em> and disappears once
 * it is ready again, so the slot is clean when the skill can be used.</p>
 */
public final class TearReadyHud {
    private static final Identifier ICON = Identifier.of("callisto", "textures/gui/tear_ready.png");
    private static final int ICON_SIZE = 24;
    /** The artwork is a 128x128 canvas that must be sampled whole, not cropped. */
    private static final int ICON_TEXTURE_SIZE = 128;

    private TearReadyHud() {}

    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null || client.currentScreen != null
                    || client.options.hudHidden
                    || !MiseruClient.isTearCoolingDown(client)) {
                return;
            }

            int x = drawContext.getScaledWindowWidth() / 2 - 150;
            int y = drawContext.getScaledWindowHeight() - ICON_SIZE - 1;

            // No backing plate: the artwork carries its own dark outline, and the previous
            // translucent fill read as a black square whenever the icon was faint.
            drawContext.drawTexture(ICON, x, y, ICON_SIZE, ICON_SIZE, 0.0F, 0.0F,
                    ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        });
    }
}
