package com.miseru.callisto.client;

import com.miseru.callisto.network.ImpalementLinkPayload;
import net.minecraft.client.world.ClientWorld;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client-side owner and along-blade offset for each impaled target. */
public final class ImpalementLinkTracker {
    private record Link(int ownerEntityId, double bladeOffset) { }
    private static final Map<Integer, Link> LINKS = new HashMap<>();
    private static final Map<Integer, Integer> MISSING_TICKS = new HashMap<>();

    private ImpalementLinkTracker() { }

    public static void accept(ImpalementLinkPayload payload) {
        if (payload.active()) {
            LINKS.put(payload.targetEntityId(), new Link(payload.ownerEntityId(), payload.bladeOffset()));
            MISSING_TICKS.remove(payload.targetEntityId());
        } else {
            LINKS.remove(payload.targetEntityId());
            MISSING_TICKS.remove(payload.targetEntityId());
        }
    }

    public static int ownerEntityIdOf(int targetEntityId) {
        Link link = LINKS.get(targetEntityId);
        return link == null ? -1 : link.ownerEntityId();
    }

    public static double bladeOffsetOf(int targetEntityId) {
        Link link = LINKS.get(targetEntityId);
        return link == null ? 0.0D : link.bladeOffset();
    }

    /** Drop stale links after either participant has left the client's tracking range. */
    public static void tick(ClientWorld world) {
        Iterator<Map.Entry<Integer, Link>> iterator = LINKS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Link> entry = iterator.next();
            boolean loaded = world.getEntityById(entry.getKey()) != null
                    && world.getEntityById(entry.getValue().ownerEntityId()) != null;
            if (loaded) {
                MISSING_TICKS.remove(entry.getKey());
            } else if (MISSING_TICKS.merge(entry.getKey(), 1, Integer::sum) > 40) {
                MISSING_TICKS.remove(entry.getKey());
                iterator.remove();
            }
        }
    }

    public static void clear() {
        LINKS.clear();
        MISSING_TICKS.clear();
    }
}
