package com.miseru.callisto.client;

import com.miseru.callisto.animation.*;
import com.miseru.callisto.item.MiseruItems;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** The third-person model is rendered in the actor's actual model space and uses the rendered offhand. */
public final class RedThreadFeatureRenderer<T extends LivingEntity,M extends BipedEntityModel<T>> extends FeatureRenderer<T,M> {
    private RedThreadFeatureRenderer(FeatureRendererContext<T,M> context) { super(context); }
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,context)-> {
            if(renderer.getModel() instanceof BipedEntityModel<?>) helper.register(new RedThreadFeatureRenderer((FeatureRendererContext)renderer));
        });
    }
    @Override public void render(MatrixStack matrices, VertexConsumerProvider consumers,int light,T actor,
            float limbAngle,float limbDistance,float tickDelta,float animationProgress,float headYaw,float headPitch) {
        if (!actor.isAlive() || actor.isInvisible() || !actor.getMainHandStack().isOf(MiseruItems.TIBIA)) return;
        MinecraftClient client=MinecraftClient.getInstance();
        if(actor==client.player && client.options.getPerspective().isFirstPerson()) return;
        ActionId id=ActionPoseTracker.action(actor);
        if(!RedThreadMotion.isPull(id)) return;
        float p=ActionPoseTracker.progress(actor,id,tickDelta);
        if(p<0) return;
        M model=getContextModel();
        ModelPart arm=actor.getMainArm()==Arm.RIGHT?model.leftArm:model.rightArm;
        MatrixStack socket=new MatrixStack(); arm.rotate(socket);
        Vector3f h=socket.peek().getPositionMatrix().transformPosition(new Vector3f(0,.55F,0));
        Vec3d grip=new Vec3d(h.x,h.y,h.z);
        Vec3d[] feet=new Vec3d[RedThreadMotion.STRANDS];
        for(int i=0;i<feet.length;i++) {
            double angle=RedThreadMotion.angle(i), radius=RedThreadMotion.radius(i);
            feet[i]=new Vec3d(Math.cos(angle)*radius,1.48,Math.sin(angle)*radius);
        }
        RedThreadModel.draw(matrices,consumers,light,feet,grip,p,RedThreadMotion.burst(id),new Vec3d(0,1,0));
    }
}
