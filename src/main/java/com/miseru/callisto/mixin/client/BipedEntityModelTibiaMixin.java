package com.miseru.callisto.mixin.client;

import com.miseru.callisto.client.BipedActionPoseAdapter;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies action poses to non-player biped entities; players use PlayerEntityModel's final pose hook. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelTibiaMixin {
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setAngles", at = @At("TAIL"))
    private void callisto$applyActionProfile(LivingEntity entity, float limbAngle, float limbDistance,
                                             float animationProgress, float headYaw, float headPitch,
                                             CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntityModel<?>) return;
        float partialTick = MathHelper.clamp(animationProgress - entity.age, 0.0F, 1.0F);
        BipedActionPoseAdapter.apply(entity, partialTick, this.body, this.head,
                this.rightArm, this.leftArm, this.rightLeg, this.leftLeg);
    }
}
