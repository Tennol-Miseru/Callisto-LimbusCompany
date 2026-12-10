package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SpotlightRequestPayload(boolean self) implements CustomPayload {
    public static final Id<SpotlightRequestPayload> ID = new Id<>(Identifier.of(MiseruMod.MOD_ID, "spotlight_request"));
    public static final PacketCodec<RegistryByteBuf, SpotlightRequestPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, SpotlightRequestPayload::self, SpotlightRequestPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
