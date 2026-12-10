package com.miseru.callisto.client;

import com.miseru.callisto.animation.*;
import com.miseru.callisto.item.MiseruItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Native first-person red-thread grip/model pass; ordinary attacks do not add a detached empty off-hand arm. */
public final class RedThreadFirstPersonRenderer {
    private static boolean renderingArm;
    private RedThreadFirstPersonRenderer() {}
    public static boolean renderingArm(){return renderingArm;}
    public static void render(float tickDelta, MatrixStack matrices,VertexConsumerProvider.Immediate consumers,ClientPlayerEntity player,int light) {
        if(!player.isAlive() || player.isInvisible() || player.isSpectator() || !player.getMainHandStack().isOf(MiseruItems.TIBIA)) return;
        ActionId id=ActionPoseTracker.action(player);
        if(id==null) return;
        float p=ActionPoseTracker.progress(player,id,tickDelta); if(p<0) return;
        // Ordinary attacks use the correctly animated main hand + Tibia only.
        // The previous manually-rendered empty off-hand arm used a second camera-space
        // shoulder transform and appeared detached / floating beside the weapon.
        // Red Thread retains its dedicated off-hand grip renderer below.
        if(!RedThreadMotion.isPull(id)) return;
        float burst=RedThreadMotion.burst(id);
        boolean left=player.getMainArm()==Arm.RIGHT;
        float sign=left?-1:1;
        float[] h=RedThreadMotion.firstPersonGrip(p,burst,sign);
        Vec3d grip=new Vec3d(h[0],h[1],h[2]);
        // Foot ring projected into the hand camera; no terrain raycasts or bone-spike anchors.
        Vec3d[] feet=new Vec3d[RedThreadMotion.STRANDS];
        float pitch=(float)Math.toRadians(player.getPitch());
        Quaternionf view=new Quaternionf().rotationX(pitch);
        for(int i=0;i<feet.length;i++) {
            double angle=RedThreadMotion.angle(i), radius=RedThreadMotion.radius(i);
            Vector3f f=view.transform(new Vector3f((float)(Math.cos(angle)*radius),-player.getEyeHeight(player.getPose())+.025F,(float)(Math.sin(angle)*radius)));
            feet[i]=new Vec3d(f.x,f.y,f.z);
        }
        RedThreadModel.draw(matrices,consumers,light,feet,grip,p,burst,new Vec3d(0,-1,0));
        // Never draw a duplicate empty arm over a real offhand item.
        if(player.getOffHandStack().isEmpty() && MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerEntityRenderer renderer) {
            Vec3d direction=grip.subtract(new Vec3d(sign*.67,-.83,-.12)).normalize();
            matrices.push(); renderingArm=true;
            try {
                matrices.translate(grip.x,grip.y,grip.z);
                matrices.multiply(new Quaternionf().rotationTo(0,1,0,(float)direction.x,(float)direction.y,(float)direction.z));
                // ModelPart hand end: x=+5px for left, -5px for right, y≈12px.
                matrices.translate(left?-.3125:.3125,-.75,0);
                if(left) renderer.renderLeftArm(matrices,consumers,light,player);
                else renderer.renderRightArm(matrices,consumers,light,player);
            } finally { renderingArm=false; matrices.pop(); }
        }
        consumers.draw();
    }


}
