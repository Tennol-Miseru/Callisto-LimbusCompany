package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ToggleAutomanikinPayload(boolean request) implements CustomPayload {
    public static final Id<ToggleAutomanikinPayload> ID = new Id<>(Identifier.of(MiseruMod.MOD_ID, "toggle_automanikin"));
    public static final PacketCodec<RegistryByteBuf, ToggleAutomanikinPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, ToggleAutomanikinPayload::request, ToggleAutomanikinPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
