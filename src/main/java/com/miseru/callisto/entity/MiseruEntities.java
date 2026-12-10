package com.miseru.callisto.entity;

import com.miseru.callisto.MiseruMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class MiseruEntities {
    public static final EntityType<CallistoEntity> CALLISTO = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(MiseruMod.MOD_ID, "callisto"),
            EntityType.Builder.create(CallistoEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.72F, 2.05F).maxTrackingRange(12).build("callisto"));

    public static final EntityType<BoneSpikeEntity> BONE_SPIKE = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(MiseruMod.MOD_ID, "bone_spike"),
            EntityType.Builder.create(BoneSpikeEntity::new, SpawnGroup.MISC)
                    .dimensions(0.05F, 0.05F).maxTrackingRange(16).trackingTickInterval(2).build("bone_spike"));

    public static final EntityType<TearThreadEntity> TEAR_THREAD = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(MiseruMod.MOD_ID, "tear_thread"),
            EntityType.Builder.create(TearThreadEntity::new, SpawnGroup.MISC)
                    .dimensions(0.04F, 0.04F).maxTrackingRange(48).trackingTickInterval(1).build("tear_thread"));

    public static final EntityType<MiniCreeperEntity> MINI_CREEPER = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(MiseruMod.MOD_ID, "mini_creeper"),
            EntityType.Builder.create(MiniCreeperEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.34F, 0.48F).maxTrackingRange(10).trackingTickInterval(2).build("mini_creeper"));

    public static void register() {
        MiseruMod.LOGGER.info("Registering Callisto entities");
    }
}
