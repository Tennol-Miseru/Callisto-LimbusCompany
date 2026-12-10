package com.miseru.callisto.network;

import com.miseru.callisto.combat.CallistoCombat;
import com.miseru.callisto.combat.ActionTimelineManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import com.miseru.callisto.automaton.AutomanikinManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class MiseruNetworking {
    public static void register() {
        PayloadTypeRegistry.playC2S().register(SpotlightRequestPayload.ID, SpotlightRequestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SpotlightBeamPayload.ID, SpotlightBeamPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SpotlightRequestPayload.ID, (payload, context) ->
                com.miseru.callisto.combat.SpotlightSkill.request(context.player(), payload.self()));
        PayloadTypeRegistry.playC2S().register(ToggleAutomanikinPayload.ID, ToggleAutomanikinPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleAutomanikinPayload.ID, (payload, context) -> {
            if (payload.request()) AutomanikinManager.toggleAutoCreation(context.player());
        });
        PayloadTypeRegistry.playC2S().register(TibiaAttackPayload.ID, TibiaAttackPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(HumanTheatrePayload.ID, HumanTheatrePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(HumanTheatrePayload.ID, (payload, context) -> {
            var player = context.player();
            if (!player.isSneaking() || !CallistoCombat.isHoldingTibia(player)) return;
            var target = player.getWorld().getEntityById(payload.targetEntityId());
            if (target instanceof net.minecraft.entity.LivingEntity livingTarget) {
                CallistoCombat.tryHumanTheatre(player, livingTarget);
            }
        });
        PayloadTypeRegistry.playS2C().register(ActionSyncPayload.ID, ActionSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TearCooldownPayload.ID, TearCooldownPayload.CODEC);
        ServerPlayerEvents.JOIN.register(CallistoCombat::syncTearCooldown);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                CallistoCombat.syncTearCooldown(newPlayer));
        EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
            ActionTimelineManager.syncTo(entity, watcher);
            CallistoCombat.syncImpalementTo(entity, watcher);
        });
        PayloadTypeRegistry.playS2C().register(ImpalementLinkPayload.ID, ImpalementLinkPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TibiaAttackPayload.ID, (payload, context) -> {
            CallistoCombat.startMelee(context.player(), payload.thrust(), payload.expanded());
        });
        PayloadTypeRegistry.playC2S().register(CallistoTearPayload.ID, CallistoTearPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CallistoTearPayload.ID, (payload, context) -> {
            if (payload.active()) CallistoCombat.startPlayerTear(context.player());
            else CallistoCombat.stopTear(context.player());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CallistoCombat.clearActions(handler.getPlayer()));
    }
}
