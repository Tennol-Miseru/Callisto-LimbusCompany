package com.miseru.callisto.entity;

import com.miseru.callisto.automaton.AutomanikinManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.world.World;

public class MiniCreeperEntity extends CreeperEntity {
    private int lifeTicks;

    public MiniCreeperEntity(EntityType<? extends MiniCreeperEntity> type, World world) {
        super(type, world);
        this.setCustomName(Text.translatable("entity.callisto.mini_creeper"));
        this.setCustomNameVisible(false);
        this.setHealth(6.0F);
        this.applyBoostedMovementSpeed();

        // CreeperEntity reads this vanilla NBT field to set the explosion radius.
        NbtCompound data = new NbtCompound();
        data.putByte("ExplosionRadius", (byte) 1);
        this.readCustomDataFromNbt(data);
    }

    /**
     * Vanilla creepers use 0.25 movement speed. Keep the mini creeper at exactly
     * twice that base value, including when an old saved entity is loaded.
     */
    private void applyBoostedMovementSpeed() {
        EntityAttributeInstance movementSpeed = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            movementSpeed.setBaseValue(0.50D);
        }
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        this.targetSelector.clear(goal -> true);
        // LivingEntity, not HostileEntity: the creeper must be able to retaliate against a
        // player (or any mob) that attacked its host. AutomanikinManager.isEnemy applies
        // the faction rules and keeps owner/puppets out of the target list.
        this.targetSelector.add(1, new ActiveTargetGoal<>(
                this, LivingEntity.class, true, target -> AutomanikinManager.isEnemy(this, target)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient) {
            this.lifeTicks++;
            if (this.lifeTicks >= 20 * 30) this.discard();
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.applyBoostedMovementSpeed();
        this.lifeTicks = nbt.getInt("MiseruLife");
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("MiseruLife", this.lifeTicks);
        nbt.putByte("ExplosionRadius", (byte) 1);
    }
}
