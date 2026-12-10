package com.miseru.callisto.client;

import com.miseru.callisto.entity.BoneSpikeEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/**
 * Renders the crossed red filaments that rise from every Red Thread field spike.
 *
 * <p>Human Theatre impalement spikes are deliberately excluded. Each spike emits one
 * crossed pair of filaments that starts on opposite sides of the spike tip and keeps
 * climbing into the sky. No frustum culling is applied per spike: the filaments reach far
 * above the spike, so any bounding-box test hides lines that are still clearly on screen.</p>
 */
public final class BoneSpikeSkylineRenderer {
    /** Spike reach used for the shared entity query. */
    private static final double SEARCH_RADIUS = 128.0D;
    /** One crossed pair per spike, as requested. */
    private static final int FILAMENTS = 2;
    private static final float MIN_HEIGHT = 92.0F;
    private static final float HEIGHT_VARIANCE = 58.0F;
    private static final float MIN_SPREAD = 17.0F;
    private static final float SPREAD_VARIANCE = 17.0F;

    /** Per-tick entity cache so the query runs 20 times per second, not per frame. */
    private static List<BoneSpikeEntity> cachedSpikes = List.of();
    private static ClientWorld cachedWorld;
    private static long cachedTick = Long.MIN_VALUE;

    private BoneSpikeSkylineRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var world = context.world();
            if (world == null) return;

            Vec3d cameraPos = context.camera().getPos();
            List<BoneSpikeEntity> spikes = spikesAround(world, cameraPos);
            if (spikes.isEmpty()) return;

            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getLightning());
            var matrices = context.matrixStack();
            float delta = context.tickCounter().getTickDelta(false);
            float time = world.getTime() + delta;

            for (BoneSpikeEntity spike : spikes) {
                Vec3d pos = spike.getLerpedPos(delta).subtract(cameraPos);
                // Deterministic per-spike layout: the cross stays stable between frames.
                Random random = new Random(spike.getUuid().getMostSignificantBits());
                float baseAngle = random.nextFloat() * MathHelper.TAU;
                float heightScale = 0.88F + random.nextFloat() * 0.24F;

                matrices.push();
                matrices.translate(pos.x, pos.y + 0.04D, pos.z);
                Matrix4f matrix = matrices.peek().getPositionMatrix();

                for (int i = 0; i < FILAMENTS; i++) {
                    // The second filament mirrors the first, so the pair crosses once
                    // roughly a third of the way up and keeps separating into the sky.
                    boolean mirrored = (i & 1) == 1;
                    float angle = baseAngle + (mirrored ? -1.0F : 1.0F) * 0.46F
                            + (random.nextFloat() - 0.5F) * 0.08F;
                    float spread = MIN_SPREAD + random.nextFloat() * SPREAD_VARIANCE;
                    float height = (MIN_HEIGHT + random.nextFloat() * HEIGHT_VARIANCE) * heightScale;
                    float sway = MathHelper.sin(time * 0.045F + i * 1.7F + baseAngle) * 1.4F;

                    // Start on the opposite side of the reach so the two lines intersect
                    // above the spike instead of only at its base.
                    float startOffset = 1.8F + random.nextFloat() * 1.2F;
                    float startX = -MathHelper.cos(angle) * startOffset;
                    float startZ = -MathHelper.sin(angle) * startOffset;
                    float endX = MathHelper.cos(angle) * (spread + sway);
                    float endZ = MathHelper.sin(angle) * (spread + sway);

                    drawFilament(out, matrix, 0.0F, startX, startZ, height, endX, endZ);
                }

                matrices.pop();
            }
        });
    }

    /** Field spikes within range of the camera, refreshed at most once per client tick. */
    private static List<BoneSpikeEntity> spikesAround(ClientWorld world, Vec3d eye) {
        long tick = world.getTime();
        if (world != cachedWorld || tick != cachedTick) {
            cachedWorld = world;
            cachedTick = tick;
            Box search = new Box(
                    eye.x - SEARCH_RADIUS, eye.y - SEARCH_RADIUS, eye.z - SEARCH_RADIUS,
                    eye.x + SEARCH_RADIUS, eye.y + SEARCH_RADIUS, eye.z + SEARCH_RADIUS);
            cachedSpikes = world.getEntitiesByClass(BoneSpikeEntity.class, search,
                    spike -> !spike.isImpalement() && !spike.isRemoved());
        }
        return cachedSpikes;
    }

    /** One filament: a narrow bloom plus a saturated core. No wide halo, no soft fringe. */
    private static void drawFilament(VertexConsumer out, Matrix4f matrix,
                                     float startY, float sx, float sz,
                                     float height, float ex, float ez) {
        drawRibbon(out, matrix, sx, startY, sz, ex, height, ez,
                0.055F, 255, 22, 26, 70, 26);
        drawRibbon(out, matrix, sx, startY, sz, ex, height, ez,
                0.020F, 255, 46, 38, 225, 120);
    }

    private static void drawRibbon(VertexConsumer out, Matrix4f matrix,
                                   float sx, float sy, float sz,
                                   float ex, float ey, float ez,
                                   float width, int red, int green, int blue,
                                   int baseAlpha, int topAlpha) {
        float dx = ex - sx;
        float dz = ez - sz;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4F) {
            dx = 1.0F;
            dz = 0.0F;
            length = 1.0F;
        }
        float px = -dz / length * width * 0.5F;
        float pz = dx / length * width * 0.5F;

        out.vertex(matrix, sx - px, sy, sz - pz).color(red, green, blue, baseAlpha);
        out.vertex(matrix, sx + px, sy, sz + pz).color(red, green, blue, baseAlpha);
        out.vertex(matrix, ex + px, ey, ez + pz).color(red, green, blue, topAlpha);
        out.vertex(matrix, ex - px, ey, ez - pz).color(red, green, blue, topAlpha);
    }
}
