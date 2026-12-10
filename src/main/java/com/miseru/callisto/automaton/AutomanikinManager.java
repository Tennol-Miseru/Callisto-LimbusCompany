package com.miseru.callisto.automaton;

import com.miseru.callisto.entity.CallistoEntity;
import com.miseru.callisto.entity.MiniCreeperEntity;
import com.miseru.callisto.entity.MiseruEntities;
import com.miseru.callisto.item.MiseruItems;
import com.miseru.callisto.mixin.MobEntityAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.util.Hand;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Converts humanoid mobs in-place into Ring Corporist Automanikins.
 * Keeping the original entity type preserves its vanilla model, texture and movement;
 * the skull, allegiance and combat AI are layered onto that entity.
 */
public final class AutomanikinManager {
    public static final String AUTOMANIKIN_TAG = "callisto_automanikin";
    private static final String LEGACY_AUTOMANIKIN_TAG = "miseru_automanikin";
    public static final String MINI_CREEPER_TAG = "callisto_mini_creeper";
    private static final String LEGACY_MINI_CREEPER_TAG = "miseru_mini_creeper";
    public static final String OWNER_PREFIX = "callisto_owner_";
    public static final String LEGACY_OWNER_PREFIX = "miseru_owner_";
    /** Entity that killed the puppet's host; used by the mini creepers it leaves behind. */
    public static final String KILLER_PREFIX = "callisto_killer_";
    private static final Set<UUID> AI_INSTALLED = new HashSet<>();
    private static final DustParticleEffect THREAD_DUST =
            new DustParticleEffect(new Vector3f(0.58F, 0.018F, 0.045F), 1.15F);
    private static final Random RANDOM = new Random();
    private static final List<EntityType<? extends MobEntity>> RING_FINGER_SPECIES = List.of(
            EntityType.ZOMBIE,
            EntityType.HUSK,
            EntityType.DROWNED,
            EntityType.ZOMBIE_VILLAGER,
            EntityType.SKELETON,
            EntityType.STRAY,
            EntityType.WITHER_SKELETON,
            EntityType.PILLAGER,
            EntityType.VINDICATOR,
            EntityType.WITCH,
            EntityType.WANDERING_TRADER
    );

    // Opt-out rather than opt-in: unmarked players always start enabled.
    private static final String AUTO_DISABLED_TAG = "callisto_automanikin_disabled";
    private record TibiaDamage(PlayerEntity player, LivingEntity target, DamageSource source) { }
    private static final ThreadLocal<TibiaDamage> CURRENT_TIBIA_DAMAGE = new ThreadLocal<>();

    private AutomanikinManager() { }

    public static boolean isAutoCreationEnabled(PlayerEntity player) {
        return !player.getCommandTags().contains(AUTO_DISABLED_TAG);
    }

    public static void toggleAutoCreation(PlayerEntity player) {
        if (!(player.getWorld() instanceof ServerWorld) || !player.isAlive()
                || player.isSpectator() || !player.getMainHandStack().isOf(MiseruItems.TIBIA)) return;
        boolean enable = !isAutoCreationEnabled(player);
        if (enable) player.removeCommandTag(AUTO_DISABLED_TAG);
        else player.addCommandTag(AUTO_DISABLED_TAG);
        player.sendMessage(Text.translatable(enable ? "message.callisto.auto_creation.on"
                : "message.callisto.auto_creation.off"), true);
    }

    /** Mark only the actual synchronous damage call, not every hit by a player holding Tibia.
     * The boolean permits ordinary post-hit effects only on victims that remain enemies. */
    public static boolean damageWithTibia(LivingEntity owner, LivingEntity target, DamageSource source, float amount) {
        TibiaDamage previous = CURRENT_TIBIA_DAMAGE.get();
        if (owner instanceof PlayerEntity player && source.getAttacker() == player) {
            CURRENT_TIBIA_DAMAGE.set(new TibiaDamage(player, target, source));
        } else {
            CURRENT_TIBIA_DAMAGE.remove();
        }
        try {
            boolean landed = target.damage(source, amount);
            return landed && !(target instanceof MobEntity mob && isAutomanikin(mob));
        } finally {
            if (previous == null) CURRENT_TIBIA_DAMAGE.remove();
            else CURRENT_TIBIA_DAMAGE.set(previous);
        }
    }

    public static void register() {
        // Route combat interactions before vanilla trading. Neither branch converts directly.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player.isSpectator() || hand != Hand.MAIN_HAND
                    || !player.getMainHandStack().isOf(MiseruItems.TIBIA)
                    || !(entity instanceof LivingEntity living)) return ActionResult.PASS;
            // The client registers a later callback that sends HumanTheatrePayload.
            // Do not consume sneak-use here, or that callback is never reached.
            if (player.isSneaking()) return ActionResult.PASS;
            return MiseruItems.TIBIA.useOnEntity(player.getMainHandStack(), player, living, hand);
        });
        // Entity tags are saved with the player. Explicitly preserve the opt-out on respawn.
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (isAutoCreationEnabled(oldPlayer)) newPlayer.removeCommandTag(AUTO_DISABLED_TAG);
            else newPlayer.addCommandTag(AUTO_DISABLED_TAG);
        });

        // Prevent converted allies from damaging one another or their owner. This avoids
        // accidental projectiles/melee splashes causing revenge-target swaps.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Entity attacker = source.getAttacker();
            if (attacker != null && sharesFaction(entity, attacker)) {
                if (entity instanceof MobEntity mob) mob.setTarget(null);
                if (attacker instanceof MobEntity mob) mob.setTarget(null);
                return false;
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damageAmount) -> {
            if (!(entity instanceof MobEntity mob) || !isEligibleTarget(mob)) return true;
            if (source.getAttacker() instanceof CallistoEntity callisto) {
                if (convert(mob, callisto)) {
                    callisto.setTarget(null);
                    return false;
                }
            } else if (source.getAttacker() instanceof PlayerEntity player) {
                TibiaDamage hit = CURRENT_TIBIA_DAMAGE.get();
                if (hit != null && hit.player() == player && hit.target() == mob
                        && hit.source() == source && isAutoCreationEnabled(player)
                        && convert(mob, player)) return false;
            }
            return true;
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if ((entity.getCommandTags().contains(AUTOMANIKIN_TAG)
                    || entity.getCommandTags().contains(LEGACY_AUTOMANIKIN_TAG))
                    && entity.getWorld() instanceof ServerWorld world) {
                spawnDeathCreeper(world, entity, source.getAttacker());
            }
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof MobEntity mob && isAutomanikin(mob)) {
                installAutomanikinAI(mob);
            }
        });

        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            AI_INSTALLED.remove(entity.getUuid());
        });
    }

    public static boolean isEligibleTarget(LivingEntity entity) {
        if (!(entity instanceof MobEntity mob) || isAutomanikin(mob)
                || mob instanceof CallistoEntity || mob instanceof MiniCreeperEntity) {
            return false;
        }

        if (mob instanceof ZombifiedPiglinEntity) return false;

        return mob instanceof ZombieEntity
                || mob instanceof AbstractSkeletonEntity
                || mob instanceof MerchantEntity
                || mob instanceof IllagerEntity
                || mob instanceof WitchEntity;
    }

    public static boolean isAutomanikin(MobEntity mob) {
        return mob.getCommandTags().contains(AUTOMANIKIN_TAG)
                || mob.getCommandTags().contains(LEGACY_AUTOMANIKIN_TAG);
    }

    /**
     * A puppet is hostile to everything its owner is fighting, and to everything that is
     * fighting its owner. That makes puppets true faction members: they follow the
     * summoner into combat and retaliate against anyone who hurts the summoner, including
     * players. Vanilla hostiles stay valid targets as a fallback.
     */
    public static boolean isEnemy(MobEntity puppet, LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate == puppet) return false;
        if (candidate instanceof MiniCreeperEntity
                || candidate.getCommandTags().contains(AUTOMANIKIN_TAG)
                || candidate.getCommandTags().contains(LEGACY_AUTOMANIKIN_TAG)
                || candidate.getCommandTags().contains(MINI_CREEPER_TAG)
                || candidate.getCommandTags().contains(LEGACY_MINI_CREEPER_TAG)
                || sharesFaction(puppet, candidate)) {
            return false;
        }

        LivingEntity owner = findOwner(puppet);
        if (owner != null && !sharesFaction(candidate, owner)) {
            // Retaliate against whoever is currently damaging the summoner. getAttacker()
            // expires on its own, so this never turns into a permanent grudge.
            if (candidate == owner.getAttacker()) {
                return true;
            }
            // Once the host is dead, fall back to the last recorded attacker so the puppets
            // still avenge it.
            if (!owner.isAlive() && candidate == owner.getLastAttacker()) {
                return true;
            }
            // ...and join in on whatever the summoner is currently attacking.
            if (candidate == owner.getAttacking()) {
                return true;
            }
        }
        // Late revenge: the host is already gone, but the killer is recorded on the puppet.
        UUID recordedKiller = taggedUuid(puppet, KILLER_PREFIX);
        if (recordedKiller != null && recordedKiller.equals(candidate.getUuid())) {
            return true;
        }

        if (owner instanceof CallistoEntity callisto) {
            LivingEntity masterTarget = callisto.getTarget();
            if (masterTarget != null && masterTarget.isAlive()) {
                return candidate == masterTarget && !sharesFaction(candidate, owner);
            }
        }

        return candidate instanceof HostileEntity;
    }

    /** Reads a UUID stored in a command tag with the given prefix. */
    private static UUID taggedUuid(Entity entity, String prefix) {
        for (String tag : entity.getCommandTags()) {
            if (!tag.startsWith(prefix)) continue;
            try {
                return UUID.fromString(tag.substring(prefix.length()));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private static boolean sharesFaction(Entity a, Entity b) {
        UUID left = allegianceId(a);
        UUID right = allegianceId(b);
        return left != null && left.equals(right);
    }

    private static UUID allegianceId(Entity entity) {
        if (entity == null) return null;
        if (entity instanceof CallistoEntity || entity instanceof PlayerEntity) {
            return entity.getUuid();
        }
        if (!(entity instanceof LivingEntity living)) return null;
        for (String tag : living.getCommandTags()) {
            String prefix = tag.startsWith(OWNER_PREFIX) ? OWNER_PREFIX
                    : tag.startsWith(LEGACY_OWNER_PREFIX) ? LEGACY_OWNER_PREFIX : null;
            if (prefix == null) continue;
            try {
                return UUID.fromString(tag.substring(prefix.length()));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }


    private static LivingEntity findOwner(MobEntity mob) {
        if (!(mob.getWorld() instanceof ServerWorld world)) return null;
        for (String tag : mob.getCommandTags()) {
            String prefix = tag.startsWith(OWNER_PREFIX) ? OWNER_PREFIX
                    : tag.startsWith(LEGACY_OWNER_PREFIX) ? LEGACY_OWNER_PREFIX : null;
            if (prefix == null) continue;
            try {
                UUID ownerId = UUID.fromString(tag.substring(prefix.length()));
                Entity entity = world.getEntity(ownerId);
                if (entity instanceof LivingEntity living) return living;
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * Summons converted vanilla mobs around Callisto. Each minion keeps its vanilla
     * species/model and receives the standard Ring Corporist skull, allegiance and AI.
     */
    public static int summonRingFingerBodyguards(CallistoEntity owner, int count) {
        if (owner == null || !owner.isAlive() || count <= 0
                || !(owner.getWorld() instanceof ServerWorld world)) {
            return 0;
        }

        int summoned = 0;
        List<EntityType<? extends MobEntity>> shuffledSpecies = new ArrayList<>(RING_FINGER_SPECIES);
        Collections.shuffle(shuffledSpecies, RANDOM);
        for (int i = 0; i < count; i++) {
            EntityType<? extends MobEntity> species =
                    shuffledSpecies.get(i % shuffledSpecies.size());
            MobEntity minion = spawnOneBodyguard(world, owner, species);
            if (minion != null) summoned++;
        }

        if (summoned > 0) {
            world.spawnParticles(THREAD_DUST, owner.getX(), owner.getY() + owner.getHeight() * 0.6D,
                    owner.getZ(), 34, 0.75D, 0.65D, 0.75D, 0.025D);
            world.spawnParticles(ParticleTypes.CRIT, owner.getX(), owner.getY() + 0.8D,
                    owner.getZ(), 18, 0.55D, 0.45D, 0.55D, 0.16D);
        }
        return summoned;
    }

    private static MobEntity spawnOneBodyguard(ServerWorld world, CallistoEntity owner,
                                               EntityType<? extends MobEntity> species) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double radius = 2.25D + RANDOM.nextDouble() * 2.25D;
            double x = owner.getX() + Math.cos(angle) * radius;
            double z = owner.getZ() + Math.sin(angle) * radius;
            BlockPos ground = findSummonGround(world, x, owner.getY(), z);
            BlockPos spawnPos = ground == null ? BlockPos.ofFloored(x, owner.getY(), z) : ground.up();
            if (!hasSummonHeadroom(world, spawnPos)) continue;

            Entity spawned = species.spawn(world, spawnPos, SpawnReason.TRIGGERED);
            if (!(spawned instanceof MobEntity minion)) continue;

            if (convert(minion, owner)) {
                LivingEntity target = owner.getTarget();
                if (target != null && target.isAlive() && isEnemy(minion, target)) {
                    minion.setTarget(target);
                }
                return minion;
            }

            minion.discard();
        }
        return null;
    }

    private static BlockPos findSummonGround(ServerWorld world, double x, double y, double z) {
        BlockPos cursor = BlockPos.ofFloored(x, y, z);
        int minY = Math.max(world.getBottomY(), cursor.getY() - 4);
        while (cursor.getY() > minY && world.getBlockState(cursor).isAir()) {
            cursor = cursor.down();
        }
        if (world.getBlockState(cursor).isAir()
                || !world.getBlockState(cursor).isSolidBlock(world, cursor)) {
            return null;
        }
        return cursor;
    }

    private static boolean hasSummonHeadroom(ServerWorld world, BlockPos feet) {
        for (int dy = 0; dy < 3; dy++) {
            if (!world.getBlockState(feet.up(dy)).isAir()) return false;
        }
        return true;
    }

    public static boolean convert(MobEntity mob, LivingEntity owner) {
        if (!(mob.getWorld() instanceof ServerWorld world) || !isEligibleTarget(mob)) {
            return false;
        }

        mob.addCommandTag(AUTOMANIKIN_TAG);
        if (owner != null) mob.addCommandTag(OWNER_PREFIX + owner.getUuidAsString());
        mob.setPersistent();
        mob.setTarget(null);
        mob.getNavigation().stop();

        // The skull is the visible sign of conversion; original mob model/skin remains intact.
        mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.SKELETON_SKULL));
        mob.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0F);

        // Give unarmed villagers/traders a bone implement so the converted body can fight.
        if (mob.getMainHandStack().isEmpty() && !(mob instanceof HostileEntity)) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BONE));
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }

        float restoredHealth = Math.min(mob.getMaxHealth(), Math.max(1.0F, mob.getMaxHealth() * 0.62F));
        mob.setHealth(restoredHealth);
        mob.setCustomName(Text.translatable("entity.callisto.automanikin"));
        mob.setCustomNameVisible(false);

        installAutomanikinAI(mob);

        Vec3d pos = mob.getPos().add(0.0D, mob.getHeight() * 0.55D, 0.0D);
        world.spawnParticles(THREAD_DUST, pos.x, pos.y, pos.z, 28, 0.34D, 0.45D, 0.34D, 0.015D);
        world.spawnParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 10, 0.25D, 0.35D, 0.25D, 0.12D);
        if (!(owner instanceof CallistoEntity)) {
            world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_ZOMBIE_VILLAGER_CURE,
                    SoundCategory.HOSTILE, 0.65F, 0.72F);
        }
        return true;
    }

    private static void installAutomanikinAI(MobEntity mob) {
        if (!AI_INSTALLED.add(mob.getUuid())) return;

        // Remove vanilla target rules that could turn the puppet against players or its creator.
        MobEntityAccessor access = (MobEntityAccessor) mob;
        GoalSelector targetGoals = access.miseru$getTargetSelector();
        targetGoals.clear(goal -> true);
        targetGoals.add(1, new ActiveTargetGoal<>(
                mob, LivingEntity.class, true, target -> isEnemy(mob, target)));

        GoalSelector goals = access.miseru$getGoalSelector();

        // Converted evokers and witches must not keep their spell-casting combat logic,
        // otherwise they summon Vexes / use splash magic that can disturb friendly AI.
        if (mob instanceof EvokerEntity || mob instanceof WitchEntity) {
            goals.clear(goal -> true);
            goals.add(0, new SwimGoal(mob));
            goals.add(2, new AutomanikinMeleeGoal(mob));
            goals.add(6, new WanderAroundFarGoal((PathAwareEntity) mob, 0.85D));
            goals.add(7, new LookAtEntityGoal(mob, PlayerEntity.class, 8.0F));
            goals.add(8, new LookAroundGoal(mob));
            goals.add(9, new AutomanikinFollowOwnerGoal(mob));
            return;
        }

        // Villagers, traders and any other non-hostile puppets receive a direct-damage melee controller.
        if (!(mob instanceof HostileEntity)) {
            goals.add(2, new AutomanikinMeleeGoal(mob));
        }
        goals.add(5, new AutomanikinFollowOwnerGoal(mob));
    }

    private static void spawnDeathCreeper(ServerWorld world, LivingEntity dead, Entity attacker) {
        MiniCreeperEntity creeper = new MiniCreeperEntity(MiseruEntities.MINI_CREEPER, world);
        creeper.refreshPositionAndAngles(dead.getX(), dead.getY(), dead.getZ(), dead.getYaw(), 0.0F);
        creeper.addCommandTag(MINI_CREEPER_TAG);
        creeper.setPersistent();

        // The creeper inherits the dead puppet's allegiance, otherwise it has no owner and
        // cannot tell friend from foe.
        UUID ownerId = allegianceId(dead);
        if (ownerId != null) {
            creeper.addCommandTag(OWNER_PREFIX + ownerId);
        }
        // Remember who killed the host so the creeper can hunt them even after the body
        // has been removed from the world.
        if (attacker != null) {
            creeper.addCommandTag(KILLER_PREFIX + attacker.getUuid());
        }

        if (attacker instanceof HostileEntity hostile
                && !(attacker instanceof MiniCreeperEntity)
                && !attacker.getCommandTags().contains(AUTOMANIKIN_TAG)
                && !attacker.getCommandTags().contains(LEGACY_AUTOMANIKIN_TAG)) {
            creeper.setTarget(hostile);
        } else {
            Box search = dead.getBoundingBox().expand(14.0D);
            List<HostileEntity> enemies = world.getEntitiesByClass(
                    HostileEntity.class, search,
                    candidate -> candidate.isAlive()
                            && !(candidate instanceof MiniCreeperEntity)
                            && !candidate.getCommandTags().contains(AUTOMANIKIN_TAG)
                            && !candidate.getCommandTags().contains(LEGACY_AUTOMANIKIN_TAG));
            enemies.stream()
                    .min((a, b) -> Double.compare(dead.squaredDistanceTo(a), dead.squaredDistanceTo(b)))
                    .ifPresent(creeper::setTarget);
        }

        world.spawnEntity(creeper);
        world.spawnParticles(ParticleTypes.EXPLOSION, dead.getX(), dead.getY() + 0.45D, dead.getZ(),
                1, 0.12D, 0.12D, 0.12D, 0.0D);
        world.spawnParticles(ParticleTypes.SMOKE, dead.getX(), dead.getY() + 0.35D, dead.getZ(),
                12, 0.28D, 0.22D, 0.28D, 0.025D);
    }
}
