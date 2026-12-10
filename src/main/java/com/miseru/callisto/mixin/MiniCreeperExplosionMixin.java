package com.miseru.callisto.mixin;

import com.miseru.callisto.entity.MiniCreeperEntity;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.explosion.EntityExplosionBehavior;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.explosion.ExplosionBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps vanilla CreeperEntity's fuse, sound, explosion particles, knockback,
 * block interaction and removal flow, but caps MiniCreeper damage at 6 points
 * at the explosion center with normal distance / cover falloff.
 */
@Mixin(targets = "net.minecraft.entity.mob.CreeperEntity")
public abstract class MiniCreeperExplosionMixin {
    @Redirect(
            method = "explode",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;createExplosion(Lnet/minecraft/entity/Entity;DDDFLnet/minecraft/world/World$ExplosionSourceType;)Lnet/minecraft/world/explosion/Explosion;"
            )
    )
    private Explosion callisto$useSixPointMiniCreeperDamage(
            World world,
            Entity entity,
            double x,
            double y,
            double z,
            float power,
            World.ExplosionSourceType sourceType
    ) {
        if (!(entity instanceof MiniCreeperEntity)) {
            return world.createExplosion(entity, x, y, z, power, sourceType);
        }

        ExplosionBehavior damageProfile = new EntityExplosionBehavior(entity) {
            @Override
            public float calculateDamage(Explosion explosion, Entity target) {
                float blastRadius = explosion.getPower() * 2.0F;
                if (blastRadius <= 0.0F) return 0.0F;

                double distanceRatio = Math.sqrt(target.squaredDistanceTo(explosion.getPosition())) / blastRadius;
                if (distanceRatio >= 1.0D) return 0.0F;

                double exposure = Explosion.getExposure(explosion.getPosition(), target);
                double impact = Math.max(0.0D, (1.0D - distanceRatio) * exposure);
                return (float) (6.0D * impact);
            }
        };

        return world.createExplosion(
                entity,
                Explosion.createDamageSource(world, entity),
                damageProfile,
                x,
                y,
                z,
                power,
                false,
                sourceType
        );
    }
}
