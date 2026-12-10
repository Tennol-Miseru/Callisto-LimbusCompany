package com.miseru.callisto.entity.client.renderer;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.entity.TearThreadEntity;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Renders a real four-sided cord mesh, not a particle trail. */
public final class TearThreadRenderer extends EntityRenderer<TearThreadEntity> {
    private static final Identifier TEXTURE = Identifier.of(MiseruMod.MOD_ID, "textures/entity/red_thread_cord.png");
    private static final Vec3d UP = new Vec3d(0.0D, 1.0D, 0.0D);
    private static final Vec3d RIGHT = new Vec3d(1.0D, 0.0D, 0.0D);

    public TearThreadRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(TearThreadEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        Vec3d end = entity.getEndOffset();
        if (end.lengthSquared() < 0.0001D) return;

        Vec3d direction = end.normalize();
        Vec3d sideAxis = direction.crossProduct(UP);
        if (sideAxis.lengthSquared() < 0.0001D) sideAxis = direction.crossProduct(RIGHT);
        sideAxis = sideAxis.normalize();
        Vec3d curveAxis = direction.crossProduct(sideAxis).normalize();

        float tension = entity.getTension();
        double slack = (1.0D - tension) * 0.22D;
        double radius = 0.017D + tension * 0.008D;
        int segments = 10;
        VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        MatrixStack.Entry entry = matrices.peek();
        int threadLight = 0x00F000F0; // keep the fine red cord legible in shadowed terrain
        Matrix4f positionMatrix = entry.getPositionMatrix();
        Matrix3f normalMatrix = entry.getNormalMatrix();

        for (int i = 0; i < segments; i++) {
            double t0 = i / (double) segments;
            double t1 = (i + 1) / (double) segments;
            Vec3d p0 = point(end, curveAxis, t0, slack);
            Vec3d p1 = point(end, curveAxis, t1, slack);
            drawTubeSegment(buffer, positionMatrix, normalMatrix, p0, p1, radius,
                    (float) t0, (float) t1, threadLight);
        }
    }

    private static Vec3d point(Vec3d end, Vec3d curveAxis, double t, double slack) {
        return end.multiply(t).add(curveAxis.multiply(Math.sin(Math.PI * t) * slack));
    }

    private static void drawTubeSegment(VertexConsumer buffer, Matrix4f positionMatrix, Matrix3f normalMatrix,
                                        Vec3d from, Vec3d to, double radius, float u0, float u1, int light) {
        Vec3d tangent = to.subtract(from).normalize();
        Vec3d axisA = tangent.crossProduct(UP);
        if (axisA.lengthSquared() < 0.0001D) axisA = tangent.crossProduct(RIGHT);
        axisA = axisA.normalize();
        Vec3d axisB = tangent.crossProduct(axisA).normalize();

        int[] colors = {0xFFE44A55, 0xFF9B1D2C, 0xFFCB3542, 0xFF721522};
        for (int face = 0; face < 4; face++) {
            double a0 = face * Math.PI / 2.0D;
            double a1 = (face + 1) * Math.PI / 2.0D;
            Vec3d radial0 = axisA.multiply(Math.cos(a0)).add(axisB.multiply(Math.sin(a0))).normalize();
            Vec3d radial1 = axisA.multiply(Math.cos(a1)).add(axisB.multiply(Math.sin(a1))).normalize();
            Vec3d normal = radial0.add(radial1).normalize();
            Vec3d p0a = from.add(radial0.multiply(radius));
            Vec3d p0b = from.add(radial1.multiply(radius));
            Vec3d p1a = to.add(radial0.multiply(radius));
            Vec3d p1b = to.add(radial1.multiply(radius));
            int color = colors[face];
            float v0 = face / 4.0F;
            float v1 = (face + 1) / 4.0F;
            emit(buffer, positionMatrix, normalMatrix, p0a, color, u0, v0, light, normal);
            emit(buffer, positionMatrix, normalMatrix, p1a, color, u1, v0, light, normal);
            emit(buffer, positionMatrix, normalMatrix, p1b, color, u1, v1, light, normal);
            emit(buffer, positionMatrix, normalMatrix, p0b, color, u0, v1, light, normal);
        }
    }

    private static void emit(VertexConsumer buffer, Matrix4f positionMatrix, Matrix3f normalMatrix,
                             Vec3d point, int color, float u, float v, int light, Vec3d normal) {
        Vector4f transformed = new Vector4f((float) point.x, (float) point.y, (float) point.z, 1.0F)
                .mul(positionMatrix);
        Vector3f transformedNormal = new Vector3f((float) normal.x, (float) normal.y, (float) normal.z)
                .mul(normalMatrix).normalize();
        buffer.vertex(transformed.x, transformed.y, transformed.z, color, u, v,
                OverlayTexture.DEFAULT_UV, light,
                transformedNormal.x, transformedNormal.y, transformedNormal.z);
    }

    @Override
    public boolean shouldRender(TearThreadEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getSegmentBounds());
    }

    @Override
    public Identifier getTexture(TearThreadEntity entity) {
        return TEXTURE;
    }
}
