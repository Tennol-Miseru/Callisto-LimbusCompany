package com.miseru.callisto.combat;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.ActionInstance;
import com.miseru.callisto.animation.ActionProfiles;
import com.miseru.callisto.network.ActionSyncPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Owns the shared action clock, serial ordering, cancellation and watcher synchronization. */
public final class ActionTimelineManager {
    private record ActiveAction(ServerWorld world, ActionInstance instance) { }
    private static final Map<UUID, ActiveAction> ACTIVE = new HashMap<>();
    private static final LinkedHashMap<UUID, Integer> SERIALS = new LinkedHashMap<>(16, 0.75F, true);
    private static final int MAX_SERIAL_HISTORY = 2048;

    private ActionTimelineManager() { }

    public static ActionInstance start(LivingEntity actor, ActionId actionId) {
        return start(actor, actionId,
                actionId == null ? 0 : ActionProfiles.get(actionId).durationTicks());
    }

    /** Starts an action with an actor-specific duration while preserving the shared network clock. */
    public static ActionInstance start(LivingEntity actor, ActionId actionId, int requestedDurationTicks) {
        if (!(actor.getWorld() instanceof ServerWorld world) || actionId == null
                || requestedDurationTicks <= 0) return null;
        cancel(actor, null);
        int serial = nextSerial(actor.getUuid());
        int duration = requestedDurationTicks;
        ActionInstance instance = new ActionInstance(actionId, serial, world.getTime(), duration);
        ACTIVE.put(actor.getUuid(), new ActiveAction(world, instance));
        broadcast(actor, new ActionSyncPayload(actor.getUuid(), actionId.networkId(),
                serial, world.getTime(), duration, true));
        return instance;
    }

    public static void cancel(LivingEntity actor, ActionId expectedAction) {
        ActiveAction active = ACTIVE.get(actor.getUuid());
        if (active == null) return;
        if (expectedAction != null && active.instance().actionId() != expectedAction) return;
        ACTIVE.remove(actor.getUuid());
        if (!(actor.getWorld() instanceof ServerWorld world)) return;
        int serial = nextSerial(actor.getUuid());
        broadcast(actor, new ActionSyncPayload(actor.getUuid(), active.instance().actionId().networkId(),
                serial, world.getTime(), 0, false));
    }

    public static void tick() {
        ACTIVE.entrySet().removeIf(entry -> {
            ActiveAction active = entry.getValue();
            return active.world().getEntity(entry.getKey()) == null
                    || active.instance().expired(active.world().getTime());
        });
    }

    /** Sends an in-progress action to a player who starts tracking the actor late. */
    public static void syncTo(Entity trackedEntity, ServerPlayerEntity watcher) {
        if (!(trackedEntity instanceof LivingEntity actor)) return;
        ActiveAction active = ACTIVE.get(actor.getUuid());
        if (active == null || active.world() != actor.getWorld()) return;
        if (active.instance().expired(active.world().getTime())) {
            ACTIVE.remove(actor.getUuid());
            return;
        }
        ActionInstance instance = active.instance();
        ServerPlayNetworking.send(watcher, new ActionSyncPayload(actor.getUuid(),
                instance.actionId().networkId(), instance.serial(), instance.startTick(),
                instance.durationTicks(), true));
    }

    public static void clear(LivingEntity actor) {
        cancel(actor, null);
        if (!(actor instanceof ServerPlayerEntity)) SERIALS.remove(actor.getUuid());
    }

    private static int nextSerial(UUID actorId) {
        int next = SERIALS.getOrDefault(actorId, 0) + 1;
        if (next <= 0) next = 1;
        SERIALS.put(actorId, next);
        while (SERIALS.size() > MAX_SERIAL_HISTORY) {
            UUID eldestInactive = SERIALS.keySet().stream()
                    .filter(id -> !id.equals(actorId) && !ACTIVE.containsKey(id)).findFirst().orElse(null);
            if (eldestInactive == null) break;
            SERIALS.remove(eldestInactive);
        }
        return next;
    }

    private static void broadcast(LivingEntity actor, ActionSyncPayload payload) {
        Set<ServerPlayerEntity> recipients = new HashSet<>(PlayerLookup.tracking(actor));
        if (actor instanceof ServerPlayerEntity performer) recipients.add(performer);
        for (ServerPlayerEntity recipient : recipients) ServerPlayNetworking.send(recipient, payload);
    }
}
