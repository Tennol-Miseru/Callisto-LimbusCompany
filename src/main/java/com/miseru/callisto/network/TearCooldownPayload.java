package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server-authoritative remaining cooldown for the player's V-key Red Thread skill. */
public record TearCooldownPayload(int ticksRemaining) implements CustomPayload {
    public static final Id<TearCooldownPayload> ID =
            new Id<>(Identifier.of(MiseruMod.MOD_ID, "tear_cooldown"));
    public static final PacketCodec<RegistryByteBuf, TearCooldownPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, TearCooldownPayload::ticksRemaining,
                    TearCooldownPayload::new);

    public TearCooldownPayload {
        ticksRemaining = Math.max(0, ticksRemaining);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
