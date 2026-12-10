package com.miseru.callisto.block;

import com.miseru.callisto.MiseruMod;
import net.minecraft.block.Block;
import net.minecraft.block.AbstractBlock;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class MiseruBlocks {
    public static final RingFingerBodyPieArtworkBlock RING_FINGER_BODY_PIE_ARTWORK =
            Registry.register(Registries.BLOCK,
                    Identifier.of(MiseruMod.MOD_ID, "ring_finger_body_pie_artwork"),
                    new RingFingerBodyPieArtworkBlock(AbstractBlock.Settings.create()
                            .strength(1.5F)
                            .nonOpaque()
                            .noCollision()));

    private MiseruBlocks() {}

    public static void register() {
        MiseruMod.LOGGER.info("Registering Callisto blocks");
    }
}
