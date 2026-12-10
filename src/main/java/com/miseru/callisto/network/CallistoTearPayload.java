package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CallistoTearPayload(boolean active) implements CustomPayload {
    public static final Id<CallistoTearPayload> ID = new Id<>(Identifier.of(MiseruMod.MOD_ID, "tear_state"));
    public static final PacketCodec<RegistryByteBuf, CallistoTearPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, CallistoTearPayload::active, CallistoTearPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
