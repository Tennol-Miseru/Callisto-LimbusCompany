package com.miseru.callisto.mixin.client;

import com.miseru.callisto.client.BipedActionPoseAdapter;
import com.miseru.callisto.client.ElbowJoint;
import com.miseru.callisto.client.ActionPoseTracker;
import com.miseru.callisto.item.MiseruItems;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the final action pose after PlayerEntityModel has finished its own arm setup. */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelTibiaMixin {
    @org.spongepowered.asm.mixin.Unique private float callisto$shoulderDx;
    @org.spongepowered.asm.mixin.Unique private float callisto$shoulderDz;
    @org.spongepowered.asm.mixin.Unique private float callisto$torsoRoll;

    @Inject(method = "setAngles", at = @At("HEAD"))
    private void callisto$restoreSockets(LivingEntity entity, float phase, float speed, float age,
                                         float yaw, float pitch, CallbackInfo ci) {
        var model = (PlayerEntityModel<?>)(Object)this;
        model.rightArm.pivotX -= callisto$shoulderDx;
        model.leftArm.pivotX += callisto$shoulderDx;
        model.rightArm.pivotZ -= callisto$shoulderDz;
        model.leftArm.pivotZ += callisto$shoulderDz;
        model.body.roll -= callisto$torsoRoll;
        callisto$shoulderDx = callisto$shoulderDz = callisto$torsoRoll = 0;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void callisto$addElbows(ModelPart root, boolean slim, CallbackInfo ci) {
        var model = (PlayerEntityModel<?>)(Object)this;
        ((ElbowJoint)(Object)model.leftArm).callisto$configureElbow(false, slim, false);
        ((ElbowJoint)(Object)model.leftSleeve).callisto$configureElbow(false, slim, true);
        ((ElbowJoint)(Object)model.rightArm).callisto$configureElbow(true, slim, false);
        ((ElbowJoint)(Object)model.rightSleeve).callisto$configureElbow(true, slim, true);
    }

    @Inject(method = "setArmAngle", at = @At("TAIL"))
    private void callisto$followForearm(Arm side, MatrixStack matrices, CallbackInfo ci) {
        var model = (PlayerEntityModel<?>)(Object)this;
        float bend = ((ElbowJoint)(Object)(side == Arm.RIGHT ? model.rightArm : model.leftArm)).callisto$bendAngle();
        if (bend == 0) return;
        matrices.translate(0, .25, 0);
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(bend));
        matrices.translate(0, -.25, 0);
    }

    @Inject(method = "setAngles", at = @At("TAIL"))
    private void callisto$applyFinalPlayerActionPose(LivingEntity entity, float limbAngle, float limbDistance,
                                                     float animationProgress, float headYaw, float headPitch,
                                                     CallbackInfo ci) {
        float partialTick = MathHelper.clamp(animationProgress - entity.age, 0.0F, 1.0F);
        PlayerEntityModel<?> biped = (PlayerEntityModel<?>) (Object) this;
        float initialRoll = biped.body.roll;
        BipedActionPoseAdapter.apply(entity, partialTick, biped.body, biped.head,
                biped.rightArm, biped.leftArm, biped.rightLeg, biped.leftLeg);
        var pose = entity.getMainHandStack().isOf(MiseruItems.TIBIA) ? ActionPoseTracker.sample(entity, partialTick) : null;
        float bend = 0;
        if (pose != null) {
            float twist = pose.bodyYaw() * (entity.getMainArm() == Arm.RIGHT ? 1 : -1);
            // The shoulders travel with the rib cage as the torso turns.
            float dx = (1 - MathHelper.cos(twist)) * 5;
            float dz = MathHelper.sin(twist) * 5;
            callisto$shoulderDx = dx;
            callisto$shoulderDz = dz;
            callisto$torsoRoll = biped.body.roll - initialRoll;
            biped.rightArm.pivotX += dx;
            biped.leftArm.pivotX -= dx;
            biped.rightArm.pivotZ += dz;
            biped.leftArm.pivotZ -= dz;
            bend = -Math.min(.95F, Math.abs(pose.mainArmPitch()) * .34F + Math.abs(twist) * .48F);
        }
        float leftBend = entity.getMainArm() == Arm.RIGHT ? bend : 0;
        float rightBend = entity.getMainArm() == Arm.LEFT ? bend : 0;
        ((ElbowJoint)(Object)biped.leftArm).callisto$bend(leftBend);
        ((ElbowJoint)(Object)biped.leftSleeve).callisto$bend(leftBend);
        ((ElbowJoint)(Object)biped.rightArm).callisto$bend(rightBend);
        ((ElbowJoint)(Object)biped.rightSleeve).callisto$bend(rightBend);
        biped.jacket.copyTransform(biped.body);
        biped.rightSleeve.copyTransform(biped.rightArm);
        biped.leftSleeve.copyTransform(biped.leftArm);
        biped.rightPants.copyTransform(biped.rightLeg);
        biped.leftPants.copyTransform(biped.leftLeg);
        biped.hat.copyTransform(biped.head);
    }
}
