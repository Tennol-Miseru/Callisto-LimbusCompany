package com.miseru.callisto.network;

import com.miseru.callisto.MiseruMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Session-local owner lookup and blade-axis offset for each rigidly impaled target. */
public record ImpalementLinkPayload(int ownerEntityId, int targetEntityId,
                                    double bladeOffset, boolean active) implements CustomPayload {
    public static final Id<ImpalementLinkPayload> ID =
            new Id<>(Identifier.of(MiseruMod.MOD_ID, "impalement_link"));

    public static final PacketCodec<RegistryByteBuf, ImpalementLinkPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ImpalementLinkPayload::ownerEntityId,
            PacketCodecs.VAR_INT, ImpalementLinkPayload::targetEntityId,
            PacketCodecs.DOUBLE, ImpalementLinkPayload::bladeOffset,
            PacketCodecs.BOOL, ImpalementLinkPayload::active,
            ImpalementLinkPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
