package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client request to activate Human Theatre on the entity currently right-clicked. */
public record HumanTheatrePayload(int targetEntityId) implements CustomPayload {
    public static final Id<HumanTheatrePayload> ID =
            new Id<>(Identifier.of(MiseruMod.MOD_ID, "human_theatre"));
    public static final PacketCodec<RegistryByteBuf, HumanTheatrePayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, HumanTheatrePayload::targetEntityId,
                    HumanTheatrePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
