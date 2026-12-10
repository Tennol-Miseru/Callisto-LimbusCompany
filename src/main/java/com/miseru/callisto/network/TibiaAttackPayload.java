package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TibiaAttackPayload(boolean thrust, boolean expanded) implements CustomPayload {
    public static final Id<TibiaAttackPayload> ID = new Id<>(Identifier.of(MiseruMod.MOD_ID, "tibia_attack"));
    public static final PacketCodec<RegistryByteBuf, TibiaAttackPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, TibiaAttackPayload::thrust,
            PacketCodecs.BOOL, TibiaAttackPayload::expanded,
            TibiaAttackPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
