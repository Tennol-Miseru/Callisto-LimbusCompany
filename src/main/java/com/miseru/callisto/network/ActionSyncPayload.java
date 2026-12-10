package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Server-authoritative action clock. Clients only render; they never resolve hits. */
public record ActionSyncPayload(UUID entityId, int actionId, int serial, long startTick,
                                int durationTicks, boolean active) implements CustomPayload {
    public static final Id<ActionSyncPayload> ID =
            new Id<>(Identifier.of(MiseruMod.MOD_ID, "action_sync"));

    private static final PacketCodec<RegistryByteBuf, UUID> UUID_CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_LONG, UUID::getMostSignificantBits,
            PacketCodecs.VAR_LONG, UUID::getLeastSignificantBits,
            UUID::new
    );

    public static final PacketCodec<RegistryByteBuf, ActionSyncPayload> CODEC = PacketCodec.tuple(
            UUID_CODEC, ActionSyncPayload::entityId,
            PacketCodecs.VAR_INT, ActionSyncPayload::actionId,
            PacketCodecs.VAR_INT, ActionSyncPayload::serial,
            PacketCodecs.VAR_LONG, ActionSyncPayload::startTick,
            PacketCodecs.VAR_INT, ActionSyncPayload::durationTicks,
            PacketCodecs.BOOL, ActionSyncPayload::active,
            ActionSyncPayload::new
    );

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
