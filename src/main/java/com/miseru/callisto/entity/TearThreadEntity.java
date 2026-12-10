package com.miseru.callisto.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A synchronized, model-rendered red thread segment. The server updates its ground
 * anchor and hand/victim endpoint; clients render the segment as a thin 3D cord.
 */
public final class TearThreadEntity extends Entity {
    private static final TrackedData<Float> END_X = DataTracker.registerData(TearThreadEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> END_Y = DataTracker.registerData(TearThreadEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> END_Z = DataTracker.registerData(TearThreadEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> TENSION = DataTracker.registerData(TearThreadEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private int lifeTicks;

    public TearThreadEntity(EntityType<? extends TearThreadEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(END_X, 0.0F);
        builder.add(END_Y, 1.0F);
        builder.add(END_Z, 0.0F);
        builder.add(TENSION, 0.0F);
    }

    public void setSegment(Vec3d start, Vec3d end, float tension) {
        this.setPosition(start.x, start.y, start.z);
        Vec3d relative = end.subtract(start);
        this.dataTracker.set(END_X, (float) relative.x);
        this.dataTracker.set(END_Y, (float) relative.y);
        this.dataTracker.set(END_Z, (float) relative.z);
        this.dataTracker.set(TENSION, Math.max(0.0F, Math.min(1.0F, tension)));
    }

    public Vec3d getEndOffset() {
        return new Vec3d(this.dataTracker.get(END_X), this.dataTracker.get(END_Y), this.dataTracker.get(END_Z));
    }

    public float getTension() {
        return this.dataTracker.get(TENSION);
    }

    public Box getSegmentBounds() {
        Vec3d start = this.getPos();
        Vec3d end = start.add(this.getEndOffset());
        return new Box(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)
        ).expand(0.18D);
    }

    @Override
    public void tick() {
        super.tick();
        this.lifeTicks++;
        if (!this.getWorld().isClient && this.lifeTicks > 48) this.discard();
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.lifeTicks = nbt.getInt("LifeTicks");
        this.dataTracker.set(END_X, nbt.getFloat("EndX"));
        this.dataTracker.set(END_Y, nbt.getFloat("EndY"));
        this.dataTracker.set(END_Z, nbt.getFloat("EndZ"));
        this.dataTracker.set(TENSION, nbt.getFloat("Tension"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("LifeTicks", this.lifeTicks);
        nbt.putFloat("EndX", this.dataTracker.get(END_X));
        nbt.putFloat("EndY", this.dataTracker.get(END_Y));
        nbt.putFloat("EndZ", this.dataTracker.get(END_Z));
        nbt.putFloat("Tension", this.dataTracker.get(TENSION));
    }

    @Override public boolean collidesWith(Entity other) { return false; }
    @Override public boolean isCollidable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canHit() { return false; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean isPushable() { return false; }
}
