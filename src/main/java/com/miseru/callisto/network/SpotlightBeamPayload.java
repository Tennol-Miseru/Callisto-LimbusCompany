package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SpotlightBeamPayload(int targetEntityId) implements CustomPayload {
    public static final Id<SpotlightBeamPayload> ID =
            new Id<>(Identifier.of(MiseruMod.MOD_ID, "spotlight_beam"));
    public static final PacketCodec<RegistryByteBuf, SpotlightBeamPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, SpotlightBeamPayload::targetEntityId,
                    SpotlightBeamPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
