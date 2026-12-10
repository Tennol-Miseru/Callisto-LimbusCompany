package com.miseru.callisto.client;

import com.miseru.callisto.animation.RedThreadMotion;
import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/** Independent opaque cuboid model. Each strand consists of three connected solid model parts. */
public final class RedThreadModel {
    private static final Identifier TEXTURE=Identifier.of("callisto","textures/entity/red_thread_solid.png");
    private static ModelPart segment;
    private RedThreadModel() {}
    private static ModelPart segment() {
        if (segment == null) {
            ModelData data = new ModelData();
            data.getRoot().addChild("thread_segment",ModelPartBuilder.create().uv(0,0)
                    .cuboid(-.5F,0F,-.5F,1F,16F,1F),ModelTransform.NONE);
            segment=TexturedModelData.of(data,32,32).createModel().getChild("thread_segment");
        }
        return segment;
    }
    /** Endpoints live in the same model-space as the supplied matrices. All strands share grip. */
    public static void draw(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                            Vec3d[] feet, Vec3d grip, float progress, float burst, Vec3d sagAxis) {
        float reveal=RedThreadMotion.reveal(progress,burst), retract=RedThreadMotion.retract(progress,burst);
        if (reveal < .001F || retract > .999F) return;
        float load=RedThreadMotion.load(progress,burst);
        VertexConsumer buffer=consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        for(int i=0;i<feet.length;i++) {
            Vec3d base=feet[i].lerp(grip,retract);
            Vec3d tip=base.lerp(grip,reveal);
            double sag=.24*(1-load)*(1-retract)*reveal;
            double width=RedThreadMotion.width(i)*(1-.65*retract);
            Vec3d prev=base;
            for(int k=1;k<=RedThreadMotion.SEGMENTS;k++) {
                double t=k/(double)RedThreadMotion.SEGMENTS;
                Vec3d next=base.lerp(tip,t).add(sagAxis.multiply(Math.sin(Math.PI*t)*sag));
                drawSegment(matrices,buffer,light,prev,next,width);
                prev=next;
            }
        }
    }
    private static void drawSegment(MatrixStack m, VertexConsumer buffer, int light, Vec3d from, Vec3d to,double width) {
        Vec3d d=to.subtract(from); double length=d.length(); if(length<1e-5) return;
        Vec3d unit=d.multiply(1/length);
        m.push();
        try {
            m.translate(from.x,from.y,from.z);
            m.multiply(new Quaternionf().rotationTo(0,1,0,(float)unit.x,(float)unit.y,(float)unit.z));
            m.scale((float)(width*16),(float)(length+.012),(float)(width*16));
            segment().render(m,buffer,light,OverlayTexture.DEFAULT_UV);
        } finally { m.pop(); }
    }
}
