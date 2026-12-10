package com.miseru.callisto.mixin.client;

import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.ActionPose;
import com.miseru.callisto.animation.FirstPersonArmPose;
import com.miseru.callisto.animation.RedThreadMotion;
import com.miseru.callisto.client.ActionPoseTracker;
import com.miseru.callisto.client.FirstPersonActionAnimation;
import com.miseru.callisto.client.TibiaRenderContext;
import com.miseru.callisto.client.RedThreadFirstPersonRenderer;
import com.miseru.callisto.item.MiseruItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the first-person hand and Tibia in one shared action transform. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererRedThreadMixin {
    @Unique private boolean callisto$actionHandMatrix;

    @Inject(method="renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",at=@At("TAIL"))
    private void callisto$renderThreadModel(float tickDelta, MatrixStack matrices, VertexConsumerProvider.Immediate consumers, net.minecraft.client.network.ClientPlayerEntity player,int light,CallbackInfo ci) {
        RedThreadFirstPersonRenderer.render(tickDelta,matrices,consumers,player,light);
    }

    @Inject(method="renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at=@At("HEAD"))
    private void callisto$beginSharedActionPose(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                                Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                                MatrixStack matrices, VertexConsumerProvider consumers, int light,
                                                CallbackInfo ci) {
        if (player != null) TibiaRenderContext.push(player);
        callisto$actionHandMatrix = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (player == null || player != client.player
                || !player.getMainHandStack().isOf(MiseruItems.TIBIA)
                || FirstPersonActionAnimation.ownsAnimation()) return;

        ActionId id = ActionPoseTracker.action(player);
        if (id == null) return;
        // The red-thread renderer supplies its own first-person off-hand grip/arm.
        if (hand == Hand.OFF_HAND && RedThreadMotion.isPull(id)) return;

        ActionPose pose = ActionPoseTracker.sample(player, tickDelta);
        if (pose == null) return;
        boolean rightMain = player.getMainArm() == Arm.RIGHT;
        boolean mainHand = hand == Hand.MAIN_HAND;
        FirstPersonArmPose armPose = FirstPersonArmPose.sample(
                id, pose, mainHand, rightMain,
                ActionPoseTracker.progress(player, id, tickDelta),
                player.limbAnimator.getPos(tickDelta), player.limbAnimator.getSpeed(tickDelta));

        if (Math.abs(armPose.pitch()) + Math.abs(armPose.yaw()) + Math.abs(armPose.roll()) < 1.0E-4F) return;

        // renderFirstPersonItem renders the arm and held item under this same matrix.
        // Rotate around the first-person shoulder using ModelPart's Z -> Y -> X order,
        // with no perspective-only .58/.62 scaling of the third-person action angles.
        boolean physicalRightArm = mainHand ? rightMain : !rightMain;
        float side = physicalRightArm ? 1.0F : -1.0F;
        matrices.push();
        callisto$actionHandMatrix = true;
        matrices.translate(side * .56F, -.52F, -.72F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(armPose.roll()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(armPose.yaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(armPose.pitch()));
        matrices.translate(-side * .56F, .52F, .72F);
    }

    @Inject(method="renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at=@At("RETURN"))
    private void callisto$endSharedActionPose(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                              Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                              MatrixStack matrices, VertexConsumerProvider consumers, int light,
                                              CallbackInfo ci) {
        if (callisto$actionHandMatrix) {
            matrices.pop();
            callisto$actionHandMatrix = false;
        }
        if (player != null) TibiaRenderContext.pop();
    }
}
