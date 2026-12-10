package com.miseru.callisto.combat;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.BladePoint;
import com.miseru.callisto.animation.TibiaComboMotion;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

/**
 * Server-authoritative rigid attachment between a captive's torso and Tibia's blade socket.
 * The target is not pulled toward a moving point with collision-based offsets: its torso anchor
 * is placed directly on the weapon socket every server tick while gravity and collision are disabled.
 */
public final class BladeImpalementRig {
    private static final double OWNER_HEIGHT_REFERENCE = 1.8D;
    private static final double TARGET_TORSO_ANCHOR = 0.52D;
    private static final double PLAYER_TELEPORT_EPSILON_SQUARED = 1.0E-5D;

    private final LivingEntity owner;
    private final LivingEntity target;
    private final ServerWorld world;
    private final double bladeOffset;
    private final boolean originalNoGravity;
    private final boolean originalNoClip;
    private final float originalYaw;
    private final float originalPitch;
    private final float originalBodyYaw;
    private final float originalHeadYaw;
    private final double targetAnchorHeight;
    private boolean released;

    public BladeImpalementRig(LivingEntity owner, LivingEntity target, ServerWorld world, double bladeOffset) {
        this.owner = owner;
        this.target = target;
        this.world = world;
        this.bladeOffset = bladeOffset;
        this.originalNoGravity = target.hasNoGravity();
        this.originalNoClip = target.noClip;
        this.originalYaw = target.getYaw();
        this.originalPitch = target.getPitch();
        this.originalBodyYaw = target.getBodyYaw();
        this.originalHeadYaw = target.getHeadYaw();
        this.targetAnchorHeight = target.getHeight() * TARGET_TORSO_ANCHOR;
    }

    public boolean isValid() {
        return !released && owner.isAlive() && !owner.isRemoved()
                && target.isAlive() && !target.isRemoved()
                && owner.getWorld() == world && target.getWorld() == world;
    }

    /** Update the torso-to-blade socket transform from the exact action pose used by the weapon hand. */
    public boolean update(ActionId action, float progress, boolean grown) {
        if (!isValid()) return false;

        Vec3d socket = socketWorld(owner, action, progress, grown).add(
                weaponForwardWorld(owner, action, progress, grown).multiply(bladeOffset));
        Vec3d desiredFeet = socket.add(0.0D, -targetAnchorHeight, 0.0D);
        Vec3d weaponForward = weaponForwardWorld(owner, action, progress, grown);
        float facingYaw = facingYaw(weaponForward, owner.getBodyYaw());

        target.setNoGravity(true);
        target.noClip = true;
        target.setVelocity(Vec3d.ZERO);
        target.velocityModified = true;
        target.fallDistance = 0.0F;
        target.setYaw(facingYaw);
        target.setPitch(0.0F);
        target.setBodyYaw(facingYaw);
        target.setHeadYaw(facingYaw);

        // No collision search or fallback offset: the torso insertion point remains exactly on the blade.
        Vec3d delta = desiredFeet.subtract(target.getPos());
        if (target instanceof ServerPlayerEntity player) {
            if (delta.lengthSquared() > PLAYER_TELEPORT_EPSILON_SQUARED) {
                player.requestTeleport(desiredFeet.x, desiredFeet.y, desiredFeet.z);
            } else {
                target.setPosition(desiredFeet.x, desiredFeet.y, desiredFeet.z);
            }
        } else {
            target.setPosition(desiredFeet.x, desiredFeet.y, desiredFeet.z);
        }

        if (target instanceof MobEntity mob) mob.getNavigation().stop();
        return true;
    }

    /** Release the target; ordinary cancellation restores its pre-impalement facing. */
    public void release(Vec3d velocity, boolean restoreFacing) {
        if (released) return;
        released = true;
        if (target.isRemoved()) return;

        target.setNoGravity(originalNoGravity);
        target.noClip = originalNoClip;
        if (restoreFacing) {
            target.setYaw(originalYaw);
            target.setPitch(originalPitch);
            target.setBodyYaw(originalBodyYaw);
            target.setHeadYaw(originalHeadYaw);
        }
        target.setVelocity(velocity);
        target.velocityModified = true;
        target.fallDistance = 0.0F;
        if (target instanceof MobEntity mob) mob.getNavigation().stop();
    }

    /** World position of the authored blade socket on the authoritative server tick. */
    public static Vec3d socketWorld(LivingEntity owner, ActionId action, float progress, boolean grown) {
        return socketWorld(owner, action, progress, grown, 1.0F);
    }

    /**
     * Render-time socket transform. Interpolates the owner and reads the same limb phase
     * as PlayerEntityModel so the victim can be drawn directly on the visible hand/blade,
     * without waiting for the next entity-position packet.
     */
    public static Vec3d socketWorld(LivingEntity owner, ActionId action, float progress,
                                    boolean grown, float tickDelta) {
        return socketWorld(owner, action, progress, grown, tickDelta, 1.0F);
    }

    public static Vec3d socketWorld(LivingEntity owner, ActionId action, float progress,
                                    boolean grown, float tickDelta, float walkPitchScale) {
        boolean rightMain = owner.getMainArm() == Arm.RIGHT;
        float walkPitch = TibiaComboMotion.walkArmPitch(owner.limbAnimator.getPos(tickDelta),
                owner.limbAnimator.getSpeed(tickDelta), rightMain) * walkPitchScale;
        BladePoint local = TibiaComboMotion.attachment(action, progress, grown, rightMain, walkPitch);
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, owner.prevBodyYaw, owner.bodyYaw);
        double yaw = Math.toRadians(bodyYaw);
        Vec3d forward = new Vec3d(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3d lateral = new Vec3d(forward.z, 0.0D, -forward.x);
        double heightScale = owner.getHeight() / OWNER_HEIGHT_REFERENCE;
        return owner.getLerpedPos(tickDelta)
                .add(lateral.multiply(local.x()))
                .add(0.0D, local.y() * heightScale, 0.0D)
                .add(forward.multiply(local.z()));
    }

    /** Desired feet position for a captive's client-side render correction. */
    public static Vec3d renderFeetWorld(LivingEntity owner, LivingEntity target, ActionId action,
                                        float progress, boolean grown, float tickDelta) {
        return renderFeetWorld(owner, target, action, progress, grown, tickDelta, 1.0F);
    }

    public static Vec3d renderFeetWorld(LivingEntity owner, LivingEntity target, ActionId action,
                                        float progress, boolean grown, float tickDelta, float walkPitchScale) {
        return renderFeetWorld(owner, target, action, progress, grown, tickDelta, walkPitchScale, 0.0D);
    }

    public static Vec3d renderFeetWorld(LivingEntity owner, LivingEntity target, ActionId action,
                                        float progress, boolean grown, float tickDelta, float walkPitchScale,
                                        double bladeOffset) {
        Vec3d socket = socketWorld(owner, action, progress, grown, tickDelta, walkPitchScale)
                .add(weaponForwardWorld(owner, action, progress, grown, tickDelta, walkPitchScale)
                        .multiply(bladeOffset));
        return socket.add(0.0D, -target.getHeight() * TARGET_TORSO_ANCHOR, 0.0D);
    }

    /** Direction of the blade axis after the same dominant-arm rotation used by the model. */
    public static Vec3d weaponForwardWorld(LivingEntity owner, ActionId action, float progress, boolean grown) {
        return weaponForwardWorld(owner, action, progress, grown, 1.0F, 1.0F);
    }

    public static Vec3d weaponForwardWorld(LivingEntity owner, ActionId action, float progress, boolean grown,
                                           float tickDelta, float walkPitchScale) {
        boolean rightMain = owner.getMainArm() == Arm.RIGHT;
        float walkPitch = TibiaComboMotion.walkArmPitch(owner.limbAnimator.getPos(tickDelta),
                owner.limbAnimator.getSpeed(tickDelta), rightMain) * walkPitchScale;
        BladePoint local = TibiaComboMotion.weaponForward(action, progress, grown, rightMain, walkPitch);
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, owner.prevBodyYaw, owner.bodyYaw);
        double yaw = Math.toRadians(bodyYaw);
        Vec3d forward = new Vec3d(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3d lateral = new Vec3d(forward.z, 0.0D, -forward.x);
        return lateral.multiply(local.x())
                .add(0.0D, local.y(), 0.0D)
                .add(forward.multiply(local.z()))
                .normalize();
    }

    public static float facingYaw(Vec3d weaponForward, float fallbackOwnerYaw) {
        double horizontalLengthSquared = weaponForward.x * weaponForward.x + weaponForward.z * weaponForward.z;
        if (horizontalLengthSquared < 1.0E-6D) return fallbackOwnerYaw + 180.0F;
        // The target faces back along the blade, toward the attacker.
        return (float) Math.toDegrees(Math.atan2(weaponForward.x, -weaponForward.z));
    }
}
