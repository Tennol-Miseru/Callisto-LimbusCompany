package com.miseru.callisto.client;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.ActionInstance;
import com.miseru.callisto.animation.ActionPhaseType;
import com.miseru.callisto.animation.ActionPhaseWindow;
import com.miseru.callisto.animation.ActionPose;
import com.miseru.callisto.animation.ActionProfiles;
import com.miseru.callisto.network.ActionSyncPayload;
import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Client-only presentation cache. Server payloads remain authoritative for action time. */
public final class ActionPoseTracker {
    private static final Map<UUID, ActionInstance> ACTIVE = new HashMap<>();
    private ActionPoseTracker() { }

    public static void accept(ActionSyncPayload payload) {
        ActionInstance current = ACTIVE.get(payload.entityId());
        if (current != null && !isNewer(payload.serial(), current.serial())) return;
        if (!payload.active()) {
            ACTIVE.remove(payload.entityId());
            return;
        }
        ActionId id = ActionId.fromNetworkId(payload.actionId());
        if (id == null || payload.durationTicks() <= 0) {
            ACTIVE.remove(payload.entityId());
            return;
        }
        ACTIVE.put(payload.entityId(), new ActionInstance(id, payload.serial(),
                payload.startTick(), payload.durationTicks()));
    }

    public static ActionId action(LivingEntity entity) {
        ActionInstance i=getLive(entity); return i==null?null:i.actionId();
    }

    public static ActionPose sample(LivingEntity entity, float partialTick) {
        ActionInstance instance = getLive(entity);
        if (instance == null) return null;
        return ActionProfiles.get(instance.actionId()).samplePose(
                instance.progress(entity.getWorld().getTime(), partialTick));
    }

    public static ActionPhaseType phase(LivingEntity entity, float partialTick) {
        ActionInstance instance = getLive(entity);
        if (instance == null) return ActionPhaseType.IDLE;
        float progress = instance.progress(entity.getWorld().getTime(), partialTick);
        return ActionProfiles.get(instance.actionId()).phaseAt(progress);
    }

    public static ActionPhaseWindow phaseWindow(LivingEntity entity, float partialTick) {
        ActionInstance instance = getLive(entity);
        if (instance == null) return null;
        float progress = instance.progress(entity.getWorld().getTime(), partialTick);
        return ActionProfiles.get(instance.actionId()).phaseWindowAt(progress);
    }

    public static float progress(LivingEntity entity, ActionId expected, float partialTick) {
        ActionInstance instance = getLive(entity);
        if (instance == null || (expected != null && instance.actionId() != expected)) return -1.0F;
        return instance.progress(entity.getWorld().getTime(), partialTick);
    }

    public static void tick(long worldTick) {
        Iterator<Map.Entry<UUID, ActionInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expired(worldTick)) it.remove();
        }
    }

    public static void clear() { ACTIVE.clear(); }

    private static ActionInstance getLive(LivingEntity entity) {
        ActionInstance instance = ACTIVE.get(entity.getUuid());
        if (instance == null) return null;
        if (instance.expired(entity.getWorld().getTime())) {
            ACTIVE.remove(entity.getUuid());
            return null;
        }
        return instance;
    }

    private static boolean isNewer(int incoming, int current) {
        return incoming != current && (incoming - current) > 0;
    }
}
