package com.miseru.callisto.combat;

import com.miseru.callisto.network.SpotlightBeamPayload;
import com.miseru.callisto.sound.CallistoSounds;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

public final class SpotlightSkill {
    private static final int DURATION = 600;
    private static final int RANGE = 24;
    private static final Map<UUID, Long> cooldowns = new HashMap<>();

    private SpotlightSkill() {}

    static void expire(long now) { cooldowns.values().removeIf(end -> end <= now); }

    public static void request(ServerPlayerEntity player, boolean self) {
        if (!player.isAlive() || player.isSpectator() || !CallistoCombat.isHoldingTibia(player)) return;
        if (self) {
            cast(player, player);
            return;
        }
        Vec3d start = player.getEyePos();
        Vec3d end = player.raycast(RANGE, 1, false).getPos();
        var hit = ProjectileUtil.raycast(player, start, end,
                player.getBoundingBox().stretch(end.subtract(start)).expand(1),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                start.squaredDistanceTo(end));
        if (hit != null && hit.getEntity() instanceof LivingEntity target) cast(player, target);
    }

    public static void cast(LivingEntity caster, LivingEntity target) {
        if (!(caster.getWorld() instanceof ServerWorld world) || !target.isAlive()) return;
        long now = world.getTime();
        if (cooldowns.getOrDefault(caster.getUuid(), 0L) > now) return;
        cooldowns.put(caster.getUuid(), now + DURATION);
        for (var effect : java.util.List.of(StatusEffects.STRENGTH, StatusEffects.SPEED, StatusEffects.RESISTANCE)) {
            target.addStatusEffect(new StatusEffectInstance(effect, DURATION, 0), caster);
        }
        world.playSound(null, target.getX(), target.getY(), target.getZ(), CallistoSounds.SPOTLIGHT,
                target.getSoundCategory(), 1F, 1F);
        var beam = new SpotlightBeamPayload(target.getId());
        for (var watcher : PlayerLookup.tracking(target)) ServerPlayNetworking.send(watcher, beam);
        if (target instanceof ServerPlayerEntity player) ServerPlayNetworking.send(player, beam);
    }
}
