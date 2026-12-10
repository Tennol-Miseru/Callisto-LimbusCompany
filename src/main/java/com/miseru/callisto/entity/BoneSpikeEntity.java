package com.miseru.callisto.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BoneSpikeEntity extends Entity implements GeoEntity {
    public static final int VARIANT_COUNT = 5;
    private static final TrackedData<Integer> VARIANT =
            DataTracker.registerData(BoneSpikeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> IMPALEMENT =
            DataTracker.registerData(BoneSpikeEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    /**
     * Both clips must HOLD their last frame. With thenPlay() GeckoLib returns STOP once the
     * clip ends and resets the bones to the rest pose, which silently drops the 58 degree
     * impale tilt: the spike stands upright while the victim stays locked where the tilted
     * shaft was supposed to pass through it.
     */
    private static final RawAnimation EMERGE =
            RawAnimation.begin().thenPlayAndHold("animation.callisto_bone_spike.emerge");
    private static final RawAnimation IMPALE =
            RawAnimation.begin().thenPlayAndHold("animation.callisto_bone_spike.impale");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int lifeTicks;

    public BoneSpikeEntity(EntityType<? extends BoneSpikeEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(VARIANT, 0);
        builder.add(IMPALEMENT, false);
    }

    public int getVariant() { return this.dataTracker.get(VARIANT); }
    public boolean isImpalement() { return this.dataTracker.get(IMPALEMENT); }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, Math.floorMod(variant, VARIANT_COUNT));
    }

    public void setImpalement(boolean impalement) {
        this.dataTracker.set(IMPALEMENT, impalement);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.lifeTicks = nbt.getInt("Age");
        this.setVariant(nbt.getInt("Variant"));
        this.setImpalement(nbt.getBoolean("Impalement"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", this.lifeTicks);
        nbt.putInt("Variant", this.getVariant());
        nbt.putBoolean("Impalement", this.isImpalement());
    }

    @Override
    public void tick() {
        super.tick();
        this.lifeTicks++;

        if (this.getWorld().isClient) return;
        if (this.isImpalement()) {
            // Human Theatre spikes remain as a visible impalement prop for six seconds.
            // Victim immobilization and the one-time Human Theatre damage are managed
            // by CallistoCombat.
            if (this.lifeTicks >= 122) this.discard();
            return;
        }

        // Red-thread field spikes are visual geometry. CallistoCombat applies exactly one
        // 35-point server-authoritative pulse at burst time, so the visual lifetime can be
        // long: the spikes and their skyline filaments stay up for eight seconds.
        if (this.lifeTicks >= 160) this.discard();
    }

    @Override public boolean collidesWith(Entity other) { return false; }
    @Override public boolean isCollidable() { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "emerge", 0,
                state -> state.setAndContinue(state.getAnimatable().isImpalement() ? IMPALE : EMERGE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
