package com.miseru.callisto.mixin.client;

import com.miseru.callisto.client.ElbowJoint;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumSet;

@Mixin(ModelPart.class)
public abstract class ModelPartElbowMixin implements ElbowJoint {
    @Unique private ModelPart.Cuboid callisto$upper;
    @Unique private ModelPart.Cuboid callisto$lower;
    @Unique private float callisto$angle;

    public void callisto$configureElbow(boolean right, boolean slim, boolean sleeve) {
        int u = right ? 40 : sleeve ? 48 : 32;
        int v = right ? sleeve ? 32 : 16 : 48;
        int width = slim ? 3 : 4;
        int x = right ? 1 - width : -1;
        float pad = sleeve ? .25F : 0;
        var faces = EnumSet.allOf(Direction.class);
        callisto$upper = new ModelPart.Cuboid(u, v, x, -2, -2, width, 6, 4,
                pad, pad, pad, false, 64, 64, faces);
        callisto$lower = new ModelPart.Cuboid(u, v + 6, x, 4, -2, width, 6, 4,
                pad, pad, pad, false, 64, 64, faces);
    }

    public void callisto$bend(float angle) { callisto$angle = angle; }
    public float callisto$bendAngle() { return callisto$angle; }

    @Inject(method = "renderCuboids", at = @At("HEAD"), cancellable = true)
    private void callisto$renderBentArm(MatrixStack.Entry entry, VertexConsumer buffer, int light,
                                        int overlay, int colour, CallbackInfo ci) {
        if (callisto$upper == null || Math.abs(callisto$angle) < .001F) return;
        callisto$upper.renderCuboid(entry, buffer, light, overlay, colour);
        var forearm = entry.copy();
        forearm.getPositionMatrix().translate(0, .25F, 0).rotateX(callisto$angle).translate(0, -.25F, 0);
        forearm.getNormalMatrix().rotateX(callisto$angle);
        callisto$lower.renderCuboid(forearm, buffer, light, overlay, colour);
        ci.cancel();
    }
}
