package com.miseru.callisto.item;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.block.MiseruBlocks;
import com.miseru.callisto.entity.MiseruEntities;
import net.minecraft.item.Item;
import net.minecraft.item.BlockItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class MiseruItems {
    public static final TibiaItem TIBIA = register("tibia", new TibiaItem(new Item.Settings().maxCount(1)));
    public static final CallistoHatItem CALLISTO_HAT = register("callisto_hat", new CallistoHatItem(new Item.Settings().maxCount(1)));
    public static final CallistoRobeItem CALLISTO_ROBE = register("callisto_robe", new CallistoRobeItem(new Item.Settings().maxCount(1)));
    public static final BlockItem RING_FINGER_BODY_PIE_ARTWORK = register("ring_finger_body_pie_artwork",
            new BlockItem(MiseruBlocks.RING_FINGER_BODY_PIE_ARTWORK, new Item.Settings().maxCount(16)));
    public static final SpawnEggItem CALLISTO_SPAWN_EGG = register("callisto_spawn_egg",
            new SpawnEggItem(MiseruEntities.CALLISTO, 0xEEE9D8, 0x7D2226, new Item.Settings()));

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, Identifier.of(MiseruMod.MOD_ID, name), item);
    }

    public static void register() {
        MiseruMod.LOGGER.info("Registering Callisto items");
    }
}
