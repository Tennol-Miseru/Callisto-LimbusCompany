package com.miseru.callisto.entity;

import com.miseru.callisto.automaton.AutomanikinManager;
import com.miseru.callisto.combat.CallistoCombat;
import com.miseru.callisto.item.MiseruItems;
import com.miseru.callisto.sound.CallistoSounds;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Hand;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.text.Text;
import java.util.UUID;

public class CallistoEntity extends PathAwareEntity {
    private int jumpSkillCooldown = 50;
    private int tearSkillCooldown = 100;
    /** Number of 20%-health reinforcement thresholds already triggered (0..4). */
    private int reinforcementThresholdsTriggered;
    private boolean critiqueSummoned;
    private UUID critiqueOwner;
    private ActiveTargetGoal<MobEntity> mobTargetGoal;
    private ActiveTargetGoal<PlayerEntity> playerTargetGoal;
    private WanderAroundFarGoal wanderGoal;

    public CallistoEntity(EntityType<? extends CallistoEntity> type, World world) {
        super(type, world);
        this.setPersistent();
        this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(MiseruItems.TIBIA));
        this.equipStack(EquipmentSlot.HEAD, new ItemStack(MiseruItems.CALLISTO_HAT));
        this.equipStack(EquipmentSlot.CHEST, new ItemStack(MiseruItems.CALLISTO_ROBE));
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setEquipmentDropChance(EquipmentSlot.CHEST, 0.0F);
    }

    private boolean wearingCallistoHat() {
        return getEquippedStack(EquipmentSlot.HEAD).isOf(MiseruItems.CALLISTO_HAT);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (this.getWorld().isClient) return;
        // All three equipment slots use a zero drop chance (so vanilla never rolls them),
        // which is why the master used to leave nothing behind. Hand the full kit over here.
        this.dropStack(new ItemStack(MiseruItems.TIBIA));
        this.dropStack(new ItemStack(MiseruItems.CALLISTO_HAT));
        this.dropStack(new ItemStack(MiseruItems.CALLISTO_ROBE));
    }

    public void setCritiqueSummoned(PlayerEntity owner) {
        this.critiqueSummoned = true;
        this.critiqueOwner = owner.getUuid();
        this.setCustomName(Text.literal("卡利斯托大师"));
        this.setCustomNameVisible(true);
        // Deliberately keeps the full Callisto AI: skills, blade combo, Human Theatre and the
        // health-threshold puppet reinforcements all stay active. The only difference from a
        // wild master is that the player who summoned it is excluded from proactive targeting
        // (see initGoals); hitting it still provokes it through the revenge goal.
        this.setTarget(null);
    }

    public boolean isCritiqueSummonedBy(UUID ownerId) {
        return this.critiqueSummoned && this.critiqueOwner != null
                && this.critiqueOwner.equals(ownerId);
    }

    private void dropHat() {
        ItemStack hat = getEquippedStack(EquipmentSlot.HEAD);
        if (!hat.isOf(MiseruItems.CALLISTO_HAT)) return;
        equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        dropStack(hat, getHeight() * .8F);
        playSound(CallistoSounds.VOICE_HAT_STARTLED, 1.0F, 1.0F);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (player.getStackInHand(hand).isOf(Items.SHEARS) && wearingCallistoHat()) {
            if (!getWorld().isClient) dropHat();
            return ActionResult.success(getWorld().isClient);
        }
        return super.interactMob(player, hand);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean maceHit = wearingCallistoHat()
                && (source.isOf(DamageTypes.PLAYER_ATTACK) || source.isOf(DamageTypes.MOB_ATTACK)
                    || source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO))
                && source.getSource() instanceof LivingEntity attacker
                && attacker.getMainHandStack().isOf(Items.MACE);
        boolean hurt = super.damage(source, amount);
        if (hurt && maceHit && !getWorld().isClient) dropHat();
        return hurt;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 350.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.31D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0D)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0D)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 36.0D)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.65D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.08D, true));
        this.wanderGoal = new WanderAroundFarGoal(this, 0.72D);
        this.goalSelector.add(7, this.wanderGoal);
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(9, new LookAroundGoal(this));
        this.mobTargetGoal = new ActiveTargetGoal<>(this, MobEntity.class, 10, true, false,
                AutomanikinManager::isEligibleTarget);
        // The summoner of a critique master is not a proactive target; everyone else is.
        this.playerTargetGoal = new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
                player -> !this.isCritiqueSummonedBy(player.getUuid()));
        this.targetSelector.add(0, new RevengeGoal(this));
        this.targetSelector.add(1, this.mobTargetGoal);
        this.targetSelector.add(2, this.playerTargetGoal);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (!this.getMainHandStack().isOf(MiseruItems.TIBIA)) return super.tryAttack(target);
        if (!(target instanceof LivingEntity living) || !living.isAlive()) return false;
        return CallistoCombat.startMelee(this, false, false);
    }

    @Override
    public void mobTick() {
        if (this.jumpSkillCooldown > 0) this.jumpSkillCooldown--;
        if (this.tearSkillCooldown > 0) this.tearSkillCooldown--;

        // Human Theatre is an autonomous close-range skill. Its cooldown is owned
        // by CallistoCombat so it shares the same server-authoritative policy as players.
        // The chat-summoned critique master runs this too: same skills, same puppet
        // reinforcements at each 20% health threshold.
        if (!this.getWorld().isClient) {
            tickHealthReinforcements();
            LivingEntity currentTarget = this.getTarget();
            if (currentTarget != null && currentTarget.isAlive()) com.miseru.callisto.combat.SpotlightSkill.cast(this, this);
            if (currentTarget != null && currentTarget.isAlive()
                    && this.squaredDistanceTo(currentTarget) <= 49.0D) {
                CallistoCombat.tryHumanTheatre(this, currentTarget);
            }
        }

        super.mobTick();
        if (this.getWorld().isClient) return;

        if (CallistoCombat.isHumanTheatreCasting(this)) {
            this.getNavigation().stop();
            return;
        }
        if (CallistoCombat.hasBladeCaptive(this)) {
            this.getNavigation().stop();
            CallistoCombat.startMelee(this, false, false);
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;
        double distanceSq = this.squaredDistanceTo(target);

        if (distanceSq >= 30.0D && distanceSq <= 400.0D && this.tearSkillCooldown <= 0) {
            CallistoCombat.startNpcTear(this, target, 54);
            this.tearSkillCooldown = 210;
        } else if (distanceSq <= 64.0D && this.jumpSkillCooldown <= 0) {
            CallistoCombat.startJumpSlam(this);
            this.jumpSkillCooldown = 100;
        }
    }

    private void tickHealthReinforcements() {
        float maxHealth = this.getMaxHealth();
        if (maxHealth <= 0.0F) return;

        // Thresholds are crossed at 80%, 60%, 40% and 20% of maximum health.
        // The while-loop also handles a single heavy hit crossing multiple thresholds.
        while (reinforcementThresholdsTriggered < 4) {
            double remainingPercent = 100.0D - (reinforcementThresholdsTriggered + 1) * 20.0D;
            double thresholdHealth = (double) maxHealth * remainingPercent / 100.0D;
            if ((double) this.getHealth() > thresholdHealth + 1.0E-4D) break;

            reinforcementThresholdsTriggered++;
            int summoned = AutomanikinManager.summonRingFingerBodyguards(this, 5);
            CallistoSounds.playSummonVoice(this, reinforcementThresholdsTriggered, summoned);
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("CallistoReinforcementThresholds", reinforcementThresholdsTriggered);
        nbt.putBoolean("CallistoCritiqueSummoned", critiqueSummoned);
        if (critiqueOwner != null) nbt.putUuid("CallistoCritiqueOwner", critiqueOwner);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        reinforcementThresholdsTriggered = Math.max(0,
                Math.min(4, nbt.getInt("CallistoReinforcementThresholds")));
        critiqueSummoned = nbt.getBoolean("CallistoCritiqueSummoned");
        critiqueOwner = nbt.containsUuid("CallistoCritiqueOwner")
                ? nbt.getUuid("CallistoCritiqueOwner") : null;
        // Old saves kept a stripped AI; the summoned master now always uses the full kit.
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, EntityData entityData) {
        EntityData result = super.initialize(world, difficulty, spawnReason, entityData);
        this.setHealth(this.getMaxHealth());
        this.reinforcementThresholdsTriggered = 0;
        return result;
    }
}
