package com.miseru.callisto.combat;

import com.miseru.callisto.animation.BladePathProfile;
import com.miseru.callisto.animation.BladePathSample;
import com.miseru.callisto.animation.BladePoint;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Converts one authored local blade path into a reusable world-space swept volume. */
public final class BladePathCollision {
    public record WorldSample(Vec3d base, Vec3d tip) { }
    private BladePathCollision() { }

    public static List<WorldSample> sampleWorld(LivingEntity actor, BladePathProfile profile,
                                                float fromProgress, float toProgress, int segments) {
        if (profile == null) return List.of();
        Vec3d look = actor.getRotationVec(1.0F);
        Vec3d forward = new Vec3d(look.x, 0.0D, look.z);
        if (forward.lengthSquared() < 1.0E-6D) forward = new Vec3d(0.0D, 0.0D, 1.0D);
        else forward = forward.normalize();
        Vec3d right = new Vec3d(forward.z, 0.0D, -forward.x).normalize()
                .multiply(actor.getMainArm()==Arm.RIGHT?1D:-1D);
        Vec3d up = new Vec3d(0.0D, 1.0D, 0.0D);
        Vec3d origin = actor.getPos().add(0.0D, actor.getHeight() * 0.34D, 0.0D);
        List<BladePathSample> local = profile.sampleSweep(fromProgress, toProgress, segments);
        List<WorldSample> world = new ArrayList<>(local.size());
        for (BladePathSample sample : local) {
            world.add(new WorldSample(toWorld(origin,right,up,forward,sample.base()),
                    toWorld(origin,right,up,forward,sample.tip())));
        }
        return List.copyOf(world);
    }

    public static boolean intersects(Box targetBox, List<WorldSample> samples) {
        if (samples == null || samples.isEmpty()) return false;
        WorldSample previous = null;
        for (WorldSample sample : samples) {
            if (segmentHits(targetBox, sample.base(), sample.tip())) return true;
            if (previous != null) {
                for (int slice = 0; slice <= 4; slice++) {
                    double amount = slice / 4.0D;
                    Vec3d from = lerp(previous.base(), previous.tip(), amount);
                    Vec3d to = lerp(sample.base(), sample.tip(), amount);
                    if (segmentHits(targetBox, from, to)) return true;
                }
                if (segmentHits(targetBox, previous.tip(), sample.tip())) return true;
            }
            previous = sample;
        }
        return false;
    }

    private static Vec3d toWorld(Vec3d origin, Vec3d right, Vec3d up, Vec3d forward, BladePoint point) {
        return origin.add(right.multiply(point.x())).add(up.multiply(point.y())).add(forward.multiply(point.z()));
    }
    private static Vec3d lerp(Vec3d a, Vec3d b, double t) {
        return new Vec3d(a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t,a.z+(b.z-a.z)*t);
    }
    private static boolean segmentHits(Box box, Vec3d from, Vec3d to) {
        if (box.contains(from) || box.contains(to)) return true;
        if (from.squaredDistanceTo(to) < 1.0E-7D) return false;
        return box.raycast(from,to).isPresent();
    }
}
