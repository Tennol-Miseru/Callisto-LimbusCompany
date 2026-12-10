package com.miseru.callisto;

import com.miseru.callisto.animation.ActionPhaseType;
import com.miseru.callisto.animation.ActionPhaseWindow;
import com.miseru.callisto.animation.ActionPose;
import com.miseru.callisto.entity.MiseruEntities;
import com.miseru.callisto.entity.client.renderer.TearThreadRenderer;
import com.miseru.callisto.entity.client.renderer.MiniCreeperRenderer;
import com.miseru.callisto.entity.client.renderer.BoneSpikeRenderer;
import com.miseru.callisto.entity.client.renderer.CallistoEntityRenderer;
import com.miseru.callisto.client.ActionPoseTracker;
import com.miseru.callisto.client.FirstPersonActionAnimation;
import com.miseru.callisto.client.ImpalementLinkTracker;
import com.miseru.callisto.network.ActionSyncPayload;
import com.miseru.callisto.network.HumanTheatrePayload;
import com.miseru.callisto.network.ImpalementLinkPayload;
import com.miseru.callisto.network.CallistoTearPayload;
import com.miseru.callisto.network.TearCooldownPayload;
import com.miseru.callisto.network.TibiaAttackPayload;
import com.miseru.callisto.network.ToggleAutomanikinPayload;
import com.miseru.callisto.item.MiseruItems;
import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.RedThreadMotion;
import com.miseru.callisto.client.RedThreadFeatureRenderer;
import com.miseru.callisto.client.TearReadyHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class MiseruClient implements ClientModInitializer {
    private static KeyBinding spotlightKey;
    private static KeyBinding tearKey;
    private static KeyBinding autoCreationKey;
    private static boolean autoCreationKeyWasDown;
    private static boolean tearPacketActive;
    private static int tearPulseTicks;
    private static int tearCooldownTicks;
    private static net.minecraft.client.world.ClientWorld lastClientWorld;

    @Override
    public void onInitializeClient() {
        com.miseru.callisto.item.client.TibiaModel.registerAnimations();
        // Expand the centered source around the base block at bake time.
        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(loader ->
                loader.modifyModelOnLoad().register((model, context) -> {
                    if (net.minecraft.util.Identifier.of("callisto", "block/ring_finger_body_pie_artwork").equals(context.resourceId())
                            && model instanceof net.minecraft.client.render.model.json.JsonUnbakedModel artwork) {
                        for (var element : artwork.getElements()) {
                            for (var point : java.util.List.of(element.from, element.to)) {
                                point.x = 8 + (point.x - 8) * 5 / 3;
                                point.y = (point.y + 16) * 5 / 3;
                            }
                            if (element.rotation != null) {
                                var pivot = element.rotation.origin();
                                pivot.x = .5F + (pivot.x - .5F) * 5 / 3;
                                pivot.y = (pivot.y + 1) * 5 / 3;
                            }
                        }
                    }
                    return model;
                }));
        RedThreadFeatureRenderer.register();
        com.miseru.callisto.client.BoneSpikeSkylineRenderer.register();
        TearReadyHud.register();
        EntityRendererRegistry.register(MiseruEntities.CALLISTO, CallistoEntityRenderer::new);
        EntityRendererRegistry.register(MiseruEntities.BONE_SPIKE, BoneSpikeRenderer::new);
        EntityRendererRegistry.register(MiseruEntities.MINI_CREEPER, MiniCreeperRenderer::new);
        EntityRendererRegistry.register(MiseruEntities.TEAR_THREAD, TearThreadRenderer::new);

        // Route Shift + right-click directly to the server before vanilla entity
        // interaction can consume the click (trading, mounting, mob-specific use, etc.).
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (hand != Hand.MAIN_HAND || !player.isSneaking()
                    || !player.getMainHandStack().isOf(MiseruItems.TIBIA)
                    || !(entity instanceof LivingEntity)) {
                return ActionResult.PASS;
            }
            if (world.isClient && player == MinecraftClient.getInstance().player
                    && ClientPlayNetworking.canSend(HumanTheatrePayload.ID)) {
                ClientPlayNetworking.send(new HumanTheatrePayload(entity.getId()));
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        spotlightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.callisto.spotlight", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.callisto.controls"));
        com.miseru.callisto.client.SpotlightRenderer.register();
        tearKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.callisto.tear", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.callisto.controls"));
        autoCreationKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.callisto.auto_creation", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.callisto.controls"));

        ClientPlayNetworking.registerGlobalReceiver(ActionSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    ActionPoseTracker.accept(payload);
                    if (context.client().player == null
                            || !context.client().player.getUuid().equals(payload.entityId())) return;
                    if (payload.active()) {
                        ActionId id = ActionId.fromNetworkId(payload.actionId());
                        if (RedThreadMotion.isPull(id)) FirstPersonActionAnimation.stop();
                        else if (id != null) FirstPersonActionAnimation.playAction(context.client().player, id);
                    } else {
                        FirstPersonActionAnimation.stop();
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(ImpalementLinkPayload.ID, (payload, context) ->
                context.client().execute(() -> ImpalementLinkTracker.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(TearCooldownPayload.ID, (payload, context) ->
                context.client().execute(() -> tearCooldownTicks = Math.max(0, payload.ticksRemaining())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean autoKeyDown = physicalDown(client, autoCreationKey);
            if (autoKeyDown && !autoCreationKeyWasDown && client.currentScreen == null
                    && hasTibia(client) && ClientPlayNetworking.canSend(ToggleAutomanikinPayload.ID)) {
                ClientPlayNetworking.send(new ToggleAutomanikinPayload(true));
            }
            autoCreationKeyWasDown = autoKeyDown;

            if (client.player == null || client.world == null) {
                if (tearPacketActive && ClientPlayNetworking.canSend(CallistoTearPayload.ID)) {
                    ClientPlayNetworking.send(new CallistoTearPayload(false));
                }
                ActionPoseTracker.clear();
                ImpalementLinkTracker.clear();
                FirstPersonActionAnimation.stop();
                lastClientWorld = null;
                tearPacketActive = false;
                tearPulseTicks = 0;
                tearCooldownTicks = 0;
                return;
            }
            if (tearCooldownTicks > 0) tearCooldownTicks--;

            if (lastClientWorld != client.world) {
                if (tearPacketActive && ClientPlayNetworking.canSend(CallistoTearPayload.ID)) {
                    ClientPlayNetworking.send(new CallistoTearPayload(false));
                }
                tearPacketActive = false;
                tearPulseTicks = 0;
                ActionPoseTracker.clear();
                ImpalementLinkTracker.clear();
                FirstPersonActionAnimation.stop();
                lastClientWorld = client.world;
            }
            ActionPoseTracker.tick(client.world.getTime());
            ImpalementLinkTracker.tick(client.world);
            if (ActionPoseTracker.action(client.player)==null) FirstPersonActionAnimation.stop();

            boolean pressed = client.currentScreen == null && hasTibia(client) && physicalDown(client, tearKey);
            if (pressed) {
                if (ClientPlayNetworking.canSend(CallistoTearPayload.ID)) {
                    if (!tearPacketActive || ++tearPulseTicks >= 10) {
                        ClientPlayNetworking.send(new CallistoTearPayload(true));
                        tearPacketActive = true;
                        tearPulseTicks = 0;
                    }
                }
            } else {
                if (tearPacketActive && ClientPlayNetworking.canSend(CallistoTearPayload.ID)) {
                    ClientPlayNetworking.send(new CallistoTearPayload(false));
                    tearPacketActive = false;
                    tearPulseTicks = 0;
                }
            }
        });
    }

    public static boolean handleSpotlightKey(int key, int scan, int modifiers) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (spotlightKey == null || !spotlightKey.matchesKey(key, scan) || client.currentScreen != null
                || !hasTibia(client) || !ClientPlayNetworking.canSend(com.miseru.callisto.network.SpotlightRequestPayload.ID)) return false;
        ClientPlayNetworking.send(new com.miseru.callisto.network.SpotlightRequestPayload((modifiers & GLFW.GLFW_MOD_SHIFT) != 0));
        return true;
    }

    public static boolean hasTibia(MinecraftClient client) {
        return client.player != null && !client.player.isSpectator()
                && client.player.getMainHandStack().isOf(MiseruItems.TIBIA);
    }

    public static boolean isTearReady(MinecraftClient client) {
        return hasTibia(client) && !tearPacketActive && tearCooldownTicks <= 0;
    }

    /** True while the tear skill is on cooldown (or mid-cast) and therefore not usable. */
    public static boolean isTearCoolingDown(MinecraftClient client) {
        return hasTibia(client) && (tearPacketActive || tearCooldownTicks > 0);
    }

    public static boolean tryTibiaAttack(MinecraftClient client) {
        if (!hasTibia(client) || client.currentScreen != null) return false;
        if (ClientPlayNetworking.canSend(TibiaAttackPayload.ID)) {
            ClientPlayNetworking.send(new TibiaAttackPayload(
                    false, false));
        }
        return true;
    }

    public static ActionPose getActionPose(LivingEntity entity, float partialTick) {
        return ActionPoseTracker.sample(entity, partialTick);
    }

    public static ActionPhaseType getActionPhase(LivingEntity entity, float partialTick) {
        return ActionPoseTracker.phase(entity, partialTick);
    }

    public static ActionPhaseWindow getActionPhaseWindow(LivingEntity entity, float partialTick) {
        return ActionPoseTracker.phaseWindow(entity, partialTick);
    }

    private static boolean physicalDown(MinecraftClient client, KeyBinding binding) {
        if (binding == null || binding.isUnbound() || !client.isWindowFocused()) return false;
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
        long window = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return InputUtil.isKeyPressed(window, key.getCode());
    }
}
