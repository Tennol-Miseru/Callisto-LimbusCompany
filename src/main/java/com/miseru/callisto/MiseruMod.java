package com.miseru.callisto;

import com.miseru.callisto.automaton.AutomanikinManager;
import com.miseru.callisto.combat.CallistoCombat;
import com.miseru.callisto.block.MiseruBlocks;
import com.miseru.callisto.entity.MiseruEntities;
import com.miseru.callisto.entity.CallistoCritiqueSummon;
import com.miseru.callisto.item.MiseruItems;
import com.miseru.callisto.network.MiseruNetworking;
import com.miseru.callisto.sound.CallistoSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;
import net.minecraft.entity.mob.CreeperEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MiseruMod implements ModInitializer {
    public static final String MOD_ID = "callisto";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CallistoSounds.register();
        MiseruEntities.register();
        MiseruBlocks.register();
        MiseruItems.register();
        FabricDefaultAttributeRegistry.register(MiseruEntities.CALLISTO, com.miseru.callisto.entity.CallistoEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(MiseruEntities.MINI_CREEPER, CreeperEntity.createCreeperAttributes());
        AutomanikinManager.register();
        MiseruNetworking.register();
        CallistoCombat.registerTicking();
        CallistoCritiqueSummon.register();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries ->
                entries.add(MiseruItems.RING_FINGER_BODY_PIE_ARTWORK));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(MiseruItems.TIBIA);
            entries.add(MiseruItems.CALLISTO_HAT);
            entries.add(MiseruItems.CALLISTO_ROBE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries ->
                entries.add(MiseruItems.CALLISTO_SPAWN_EGG));
        LOGGER.info("Callisto initialized");
    }
}
