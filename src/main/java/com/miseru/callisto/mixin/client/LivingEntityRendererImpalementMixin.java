package com.miseru.callisto.mixin.client;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.TibiaComboMotion;
import com.miseru.callisto.client.ActionPoseTracker;
import com.miseru.callisto.client.ImpalementLinkTracker;
import com.miseru.callisto.client.TibiaRenderContext;
import com.miseru.callisto.combat.BladeImpalementRig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Removes entity interpolation lag by drawing an impaled target at the live rendered hand socket. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererImpalementMixin {
    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"))
    private void callisto$renderCaptiveOnLiveBlade(LivingEntity target, float yaw, float tickDelta,
                                                   MatrixStack matrices, VertexConsumerProvider consumers,
                                                   int light, CallbackInfo ci) {
        TibiaRenderContext.push(target);
        int ownerEntityId = ImpalementLinkTracker.ownerEntityIdOf(target.getId());
        if (ownerEntityId < 0 || target.isRemoved()) return;

        if (!(target.getWorld() instanceof ClientWorld clientWorld)) return;
        Entity ownerEntity = clientWorld.getEntityById(ownerEntityId);
        if (!(ownerEntity instanceof LivingEntity owner) || owner.isRemoved() || !owner.isAlive()) return;

        ActionId action = ActionPoseTracker.action(owner);
        if (!TibiaComboMotion.isImpalementAction(action)) return;
        float progress = ActionPoseTracker.progress(owner, action, tickDelta);
        if (progress < 0.0F) return;

        boolean grown = action == ActionId.TIBIA_COMBO_GROW
                || action == ActionId.TIBIA_COMBO_THROW
                || action == ActionId.TIBIA_COMBO_HOLD_GROWN;
        float walkPitchScale = 1.0F;
        MinecraftClient client = MinecraftClient.getInstance();
        if (owner == client.player && client.options.getPerspective().isFirstPerson()) {
            // HeldItemRenderer applies the first-person arm pivot at 58% scale.
            walkPitchScale = 0.58F;
        }

        Vec3d desiredFeet = BladeImpalementRig.renderFeetWorld(
                owner, target, action, progress, grown, tickDelta, walkPitchScale,
                ImpalementLinkTracker.bladeOffsetOf(target.getId()));
        Vec3d interpolatedFeet = target.getLerpedPos(tickDelta);
        Vec3d correction = desiredFeet.subtract(interpolatedFeet);
        matrices.translate(correction.x, correction.y, correction.z);

        // Correct the victim's interpolated facing too, so its torso remains rigidly
        // oriented around the blade rather than lagging one network update behind.
        Vec3d bladeForward = BladeImpalementRig.weaponForwardWorld(
                owner, action, progress, grown, tickDelta, walkPitchScale);
        float desiredYaw = BladeImpalementRig.facingYaw(bladeForward, owner.getBodyYaw());
        float renderedYaw = MathHelper.lerpAngleDegrees(tickDelta, target.prevBodyYaw, target.bodyYaw);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(renderedYaw - desiredYaw));
    }

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("RETURN"))
    private void callisto$popTibiaRenderHolder(LivingEntity target, float yaw, float tickDelta,
                                               MatrixStack matrices, VertexConsumerProvider consumers,
                                               int light, CallbackInfo ci) {
        TibiaRenderContext.pop();
    }
}
