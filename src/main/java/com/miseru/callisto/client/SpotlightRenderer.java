package com.miseru.callisto.client;

import com.miseru.callisto.network.SpotlightBeamPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

public final class SpotlightRenderer {
    private static final Map<Integer, Long> ends = new HashMap<>();
    private static ClientWorld beamWorld;

    private SpotlightRenderer() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SpotlightBeamPayload.ID, (packet, context) ->
                context.client().execute(() -> {
                    var world = context.client().world;
                    if (world == null) return;
                    if (world != beamWorld) ends.clear();
                    beamWorld = world;
                    ends.put(packet.targetEntityId(), world.getTime() + 60);
                }));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.world() != beamWorld) {
                ends.clear();
                beamWorld = null;
                return;
            }
            long now = beamWorld.getTime();
            ends.values().removeIf(end -> end <= now);
            if (ends.isEmpty()) return;
            var buffer = context.consumers().getBuffer(RenderLayer.getLightning());
            var matrices = context.matrixStack();
            float delta = context.tickCounter().getTickDelta(false);
            for (var entry : ends.entrySet()) {
                var entity = beamWorld.getEntityById(entry.getKey());
                if (entity == null) continue;
                var pos = entity.getLerpedPos(delta).subtract(context.camera().getPos());
                matrices.push();
                matrices.translate(pos.x, pos.y + .035, pos.z);
                float radius = Math.max(.85F, entity.getWidth() * .85F);
                float height = entity.getHeight() + 4F;
                float fade = Math.min(1F, (entry.getValue() - now - delta) / 6F);
                drawCone(buffer, matrices.peek().getPositionMatrix(), radius, height, fade);
                matrices.pop();
            }
        });
    }

    private static void drawCone(VertexConsumer out, Matrix4f matrix, float radius, float height, float fade) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * i / 20, b = Math.PI * (i + 1) / 20;
            float x = (float)Math.cos(a), z = (float)Math.sin(a);
            float u = (float)Math.cos(b), v = (float)Math.sin(b);
            int edge = (int)(45 * fade), top = (int)(130 * fade);
            out.vertex(matrix, x * radius, 0, z * radius).color(255, 213, 158, edge);
            out.vertex(matrix, u * radius, 0, v * radius).color(255, 213, 158, edge);
            out.vertex(matrix, u * .10F, height, v * .10F).color(255, 249, 231, top);
            out.vertex(matrix, x * .10F, height, z * .10F).color(255, 249, 231, top);
            out.vertex(matrix, 0, 0, 0).color(255, 239, 210, top);
            out.vertex(matrix, u * radius, 0, v * radius).color(255, 201, 130, edge);
            out.vertex(matrix, x * radius, 0, z * radius).color(255, 201, 130, edge);
            out.vertex(matrix, 0, 0, 0).color(255, 239, 210, top);
        }
    }
}
