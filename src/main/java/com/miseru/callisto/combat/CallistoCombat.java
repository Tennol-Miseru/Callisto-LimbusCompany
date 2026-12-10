package com.miseru.callisto.combat;

import com.miseru.callisto.automaton.AutomanikinManager;
import com.miseru.callisto.entity.BoneSpikeEntity;
import com.miseru.callisto.entity.CallistoEntity;
import com.miseru.callisto.entity.MiniCreeperEntity;
import com.miseru.callisto.entity.MiseruEntities;
import com.miseru.callisto.item.MiseruItems;
import com.miseru.callisto.item.TibiaItem;
import com.miseru.callisto.sound.CallistoSounds;
import com.miseru.callisto.animation.ActionEventType;
import com.miseru.callisto.animation.ActionId;
import com.miseru.callisto.animation.ActionProfile;
import com.miseru.callisto.animation.ActionProfiles;
import com.miseru.callisto.animation.MovementPolicy;
import com.miseru.callisto.animation.TibiaComboMotion;
import com.miseru.callisto.network.ImpalementLinkPayload;
import com.miseru.callisto.network.TearCooldownPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class CallistoCombat {
    private static final Map<UUID, MeleeState> MELEE_STATES = new HashMap<>();
    private static final Map<UUID, ComboState> COMBOS = new HashMap<>();
    private static final Map<UUID, UUID> BLADE_CAPTIVES = new HashMap<>();
    private static final Map<UUID, JumpState> JUMP_STATES = new HashMap<>();
    private static final Map<UUID, TearState> TEAR_STATES = new HashMap<>();
    private static final Set<UUID> PLAYER_TEAR_INPUT_HELD = new HashSet<>();
    private static final Map<UUID, Long> HUMAN_THEATRE_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, ImpalementState> IMPALEMENTS = new HashMap<>();
    private static final Map<UUID, PendingHumanTheatre> PENDING_THEATRES = new HashMap<>();

    private static final DustParticleEffect BLOOD_DUST =
            new DustParticleEffect(new Vector3f(0.38F, 0.008F, 0.025F), 1.8F);
    private static final Random RANDOM = new Random();

    private static final Map<UUID, Long> TEAR_READY_AT = new HashMap<>();
    private static final int PLAYER_TEAR_CHARGE_TICKS = 34; // 1.7 seconds: burst at the hard-pull endpoint
    private static final int SPIKE_BURST_COUNT = 34;
    private static final int MAX_ACTIVE_FIELD_SPIKES = 102;
    private static final double SPIKE_FIELD_RADIUS = 13.5D;
    private static final float RED_THREAD_SPIKE_DAMAGE = 35.0F;
    private static final double SLAM_LOCK_RANGE = 14.0D;
    private static final double MELEE_SLASH_RANGE = 6.4D;
    private static final double MELEE_SLASH_RANGE_EXPANDED = 9.2D;
    private static final double MELEE_THRUST_RANGE = 8.6D;
    private static final double MELEE_THRUST_RANGE_EXPANDED = 12.0D;
    private static final float NPC_COMBO_DURATION_SCALE = 0.70F;
    private static final int MAX_BLADE_CAPTIVES = 3;
    private static final double BLADE_CAPTIVE_SPACING = 0.72D;
    private static final int HUMAN_THEATRE_COOLDOWN_TICKS = 300; // 15 seconds, per user/NPC
    /** V-key Tibia tear cooldown; doubled from the original 240 ticks (12s) to 24s. */
    private static final int TEAR_COOLDOWN_TICKS = 480;
    private static final int HUMAN_THEATRE_DURATION_TICKS = 120; // six seconds
    private static final int HUMAN_THEATRE_WINDUP_TICKS = 20; // one second: spike at the pull endpoint
    private static final float HUMAN_THEATRE_DAMAGE = 10.0F;
    private static final double HUMAN_THEATRE_SPIKE_TILT_DEGREES = 58.0D;
    private static final double HUMAN_THEATRE_TARGET_LIFT = 0.28D;
    private static final double HUMAN_THEATRE_TORSO_ANCHOR = 0.56D;

    private CallistoCombat() { }

    public static void registerTicking() {
        ServerTickEvents.END_SERVER_TICK.register(CallistoCombat::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for(UUID id:new java.util.ArrayList<>(COMBOS.keySet())) resetCombo(id);
            HUMAN_THEATRE_COOLDOWNS.clear();
            TEAR_READY_AT.clear();
            SpotlightSkill.expire(Long.MAX_VALUE);
            CallistoSounds.clearCooldowns();
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
                hand == Hand.MAIN_HAND && isHoldingTibia(player) && !player.isSpectator()
                        ? ActionResult.FAIL : ActionResult.PASS);
    }

    public static boolean startJumpSlam(LivingEntity owner) {
        if (!(owner.getWorld() instanceof ServerWorld world)
                || !owner.isAlive()
                || BLADE_CAPTIVES.containsKey(owner.getUuid())
                || MELEE_STATES.containsKey(owner.getUuid())
                || JUMP_STATES.containsKey(owner.getUuid())
                || TEAR_STATES.containsKey(owner.getUuid())
                || hasPendingTheatreFor(owner.getUuid())) {
            return false;
        }
        if (IMPALEMENTS.containsKey(owner.getUuid())) return false;
        if (owner instanceof PlayerEntity player && !isHoldingTibia(player)) return false;
        if (!owner.isOnGround()) return false;

        resetCombo(owner.getUuid());
        ActionProfile profile = ActionProfiles.get(ActionId.TIBIA_JUMP_SLAM);
        LivingEntity lockTarget = findBestJumpTarget(world, owner, SLAM_LOCK_RANGE);
        Vec3d forward = lockTarget != null ? horizontalToward(owner, lockTarget.getPos()) : horizontalForward(owner);
        if (profile.movementPolicy() == MovementPolicy.JUMP_ARC) {
            owner.setVelocity(forward.x * 0.95D, 0.84D, forward.z * 0.95D);
            owner.velocityModified = true;
            owner.fallDistance = 0.0F;
        }
        ActionTimelineManager.start(owner, ActionId.TIBIA_JUMP_SLAM);
        triggerTibia(owner, "grow");
        CallistoSounds.playNpcSkillGrunt(owner);
        JUMP_STATES.put(owner.getUuid(), new JumpState(owner, forward,
                lockTarget == null ? null : lockTarget.getUuid()));
        return true;
    }

    private static boolean hasPendingTheatreFor(UUID ownerId) {
        return PENDING_THEATRES.values().stream()
                .anyMatch(pending -> pending.owner.getUuid().equals(ownerId));
    }

    public static boolean isHumanTheatreCasting(LivingEntity owner) {
        return hasPendingTheatreFor(owner.getUuid());
    }

    public static boolean isHoldingTibia(PlayerEntity player) {
        return player.getMainHandStack().isOf(MiseruItems.TIBIA);
    }

    /** Synchronizes the authoritative V-key cooldown when a player joins or respawns. */
    public static void syncTearCooldown(ServerPlayerEntity player) {
        long readyAt = TEAR_READY_AT.getOrDefault(player.getUuid(), 0L);
        long remaining = Math.max(0L, readyAt - player.getWorld().getTime());
        ServerPlayNetworking.send(player, new TearCooldownPayload((int) Math.min(remaining, Integer.MAX_VALUE)));
    }

    /**
     * Player: Shift + right-click a target.
     * Callisto NPC: invoked by its combat AI when the skill cooldown is ready.
     * Readiness is cooldown-based; successful Tibia hit counts are not used.
     */
    public static boolean tryHumanTheatre(LivingEntity owner, LivingEntity target) {
        if (owner == null || target == null) return false;
        boolean playerOwner = owner instanceof PlayerEntity;
        boolean callistoOwner = owner instanceof CallistoEntity;
        if (!(owner.getWorld() instanceof ServerWorld world)
                || !owner.isAlive() || (playerOwner && (((PlayerEntity) owner).isSpectator() || !owner.isSneaking()))
                || !playerOwner && !callistoOwner
                || !owner.getMainHandStack().isOf(MiseruItems.TIBIA)
                || !isDamageTarget(owner, target)
                || target.getWorld() != world || owner.squaredDistanceTo(target) > 49.0D
                || HUMAN_THEATRE_COOLDOWNS.getOrDefault(owner.getUuid(), 0L) > world.getTime()
                || BLADE_CAPTIVES.containsKey(owner.getUuid())
                || BLADE_CAPTIVES.containsKey(target.getUuid())
                || IMPALEMENTS.containsKey(owner.getUuid())
                || IMPALEMENTS.containsKey(target.getUuid())
                || hasPendingTheatreFor(owner.getUuid())
                || hasPendingTheatreFor(target.getUuid())
                || PENDING_THEATRES.containsKey(target.getUuid())
                // A deliberate Shift + right-click can replace an ordinary player
                // combo. Blade captives remain protected by the checks above.
                || (callistoOwner && MELEE_STATES.containsKey(owner.getUuid()))
                || JUMP_STATES.containsKey(owner.getUuid())
                || TEAR_STATES.containsKey(owner.getUuid())
                || hasBladeVictim(owner)
                || hasBladeVictim(target)
                || isHumanTheatreOwnerPinned(owner)
                || isHumanTheatreOwnerPinned(target)
                || target.hasVehicle() || target.hasPassengers()) {
            return false;
        }

        ImpalementPlacement placement = findImpalementPlacement(world, owner, target);
        if (placement == null) return false;

        // Starting the skill spends its cooldown immediately; interruption does not refund it.
        HUMAN_THEATRE_COOLDOWNS.put(owner.getUuid(), world.getTime() + HUMAN_THEATRE_COOLDOWN_TICKS);

        // A completed melee recovery may be replaced, but an active swing is never interrupted.
        resetCombo(owner.getUuid());
        PENDING_THEATRES.put(target.getUuid(), new PendingHumanTheatre(owner, target, world, placement));
        CallistoSounds.playHumanTheatreVoice(owner);
        triggerTibia(owner, ActionProfiles.get(ActionId.HUMAN_THEATRE).weaponAnimation());
        ActionTimelineManager.start(owner, ActionId.HUMAN_THEATRE);
        return true;
    }

    private static boolean hasBladeVictim(LivingEntity owner) {
        ComboState combo = COMBOS.get(owner.getUuid());
        return combo != null && validCaptive(combo);
    }

    private static boolean isHumanTheatreOwnerPinned(LivingEntity entity) {
        return IMPALEMENTS.values().stream().anyMatch(state -> state.owner == entity);
    }

    /**
     * Blade impalement is the higher-priority attachment. If its target is in a
     * pending/completed Human Theatre, tear that state down before creating BladeImpalementRig.
     * Also interrupt a Human Theatre cast owned by the target being captured.
     */
    private static void yieldHumanTheatreToBlade(LivingEntity bladeTarget) {
        Iterator<Map.Entry<UUID, PendingHumanTheatre>> pending = PENDING_THEATRES.entrySet().iterator();
        while (pending.hasNext()) {
            PendingHumanTheatre state = pending.next().getValue();
            if (state.owner == bladeTarget || state.target == bladeTarget) {
                ActionTimelineManager.cancel(state.owner, ActionId.HUMAN_THEATRE);
                pending.remove();
            }
        }

        // If the blade target is the Human Theatre victim, release that pin first.
        releaseImpalement(bladeTarget.getUuid(), true);

        // If the blade target was the caster of an already completed Human Theatre,
        // release that caster's old victim as well: the caster is now being controlled
        // by the higher-priority blade action.
        for (Map.Entry<UUID, ImpalementState> entry
                : new java.util.ArrayList<>(IMPALEMENTS.entrySet())) {
            if (entry.getValue().owner == bladeTarget) {
                releaseImpalement(entry.getKey(), true);
            }
        }
    }

    private static void tickHumanTheatres() {
        Iterator<Map.Entry<UUID, PendingHumanTheatre>> iterator = PENDING_THEATRES.entrySet().iterator();
        while (iterator.hasNext()) {
            PendingHumanTheatre state = iterator.next().getValue();
            LivingEntity owner = state.owner;
            LivingEntity target = state.target;
            if (owner.isRemoved() || !owner.isAlive() || target.isRemoved() || !target.isAlive()
                    || owner.getWorld() != state.world || target.getWorld() != state.world
                    || !owner.getMainHandStack().isOf(MiseruItems.TIBIA)
                    || !isDamageTarget(owner, target)
                    || BLADE_CAPTIVES.containsKey(owner.getUuid())
                    || BLADE_CAPTIVES.containsKey(target.getUuid())
                    || IMPALEMENTS.containsKey(owner.getUuid())
                    || IMPALEMENTS.containsKey(target.getUuid())
                    || isHumanTheatreOwnerPinned(owner) || isHumanTheatreOwnerPinned(target)
                    || hasBladeVictim(owner) || hasBladeVictim(target)) {

                ActionTimelineManager.cancel(owner, ActionId.HUMAN_THEATRE);
                iterator.remove();
                continue;
            }

            state.ticks++;
            ImpalementPlacement currentPlacement = findImpalementPlacement(state.world, owner, target);
            if (currentPlacement != null) state.placement = currentPlacement;
            int burstTick = ActionProfiles.get(ActionId.HUMAN_THEATRE)
                    .eventTick(ActionEventType.BURST, HUMAN_THEATRE_WINDUP_TICKS);

            if (state.ticks >= burstTick) {
                completeHumanTheatre(state);
                iterator.remove();
            }
        }
    }

    private static void completeHumanTheatre(PendingHumanTheatre state) {

        LivingEntity owner = state.owner;
        LivingEntity target = state.target;
        ServerWorld world = state.world;
        if (BLADE_CAPTIVES.containsKey(target.getUuid()) || hasBladeVictim(target)
                || BLADE_CAPTIVES.containsKey(owner.getUuid()) || hasBladeVictim(owner)
                || IMPALEMENTS.containsKey(target.getUuid()) || IMPALEMENTS.containsKey(owner.getUuid())
                || isHumanTheatreOwnerPinned(owner) || isHumanTheatreOwnerPinned(target)) {
            ActionTimelineManager.cancel(owner, ActionId.HUMAN_THEATRE);
            return;
        }
        ImpalementPlacement placement = findImpalementPlacement(world, owner, target);
        if (placement == null) placement = state.placement;
        if (placement == null) {
            ActionTimelineManager.cancel(owner, ActionId.HUMAN_THEATRE);
            return;
        }

        double baseY = placement.ground().getY() + 1.0D;
        Vec3d lockedPosition = new Vec3d(
                target.getX(), target.getY() + HUMAN_THEATRE_TARGET_LIFT, target.getZ());

        BoneSpikeEntity spike = new BoneSpikeEntity(MiseruEntities.BONE_SPIKE, world);
        spike.setVariant(RANDOM.nextInt(BoneSpikeEntity.VARIANT_COUNT));
        spike.setImpalement(true);
        spike.refreshPositionAndAngles(
                placement.baseX(), baseY, placement.baseZ(), placement.yaw(), 0.0F);
        if (!world.spawnEntity(spike)) {
            ActionTimelineManager.cancel(owner, ActionId.HUMAN_THEATRE);
            return;
        }

        // Human Theatre is mutually exclusive with ordinary target actions, but it
        // may never take over a target already rigidly attached to a Tibia blade.
        if (BLADE_CAPTIVES.containsKey(target.getUuid()) || hasBladeVictim(target)
                || IMPALEMENTS.containsKey(target.getUuid())) {
            spike.discard();
            ActionTimelineManager.cancel(owner, ActionId.HUMAN_THEATRE);
            return;
        }
        resetCombo(target.getUuid());
        stopTear(target);
        JUMP_STATES.remove(target.getUuid());
        ActionTimelineManager.cancel(target, null);

        boolean originalNoGravity = target.hasNoGravity();
        IMPALEMENTS.put(target.getUuid(), new ImpalementState(
                owner, target, world, lockedPosition, originalNoGravity, HUMAN_THEATRE_DURATION_TICKS, spike));
        target.setNoGravity(true);
        target.setVelocity(Vec3d.ZERO);
        target.setPosition(lockedPosition.x, lockedPosition.y, lockedPosition.z);
        target.velocityModified = true;
        target.fallDistance = 0.0F;
        if (target instanceof MobEntity mob) mob.getNavigation().stop();

        var source = owner instanceof PlayerEntity player
                ? player.getDamageSources().playerAttack(player)
                : owner.getDamageSources().mobAttack(owner);
        AutomanikinManager.damageWithTibia(owner, target, source, HUMAN_THEATRE_DAMAGE);
        if (!target.isAlive() || (target instanceof MobEntity mob && AutomanikinManager.isAutomanikin(mob))) {
            releaseImpalement(target.getUuid(), true);
            spike.discard();
        }

        Vec3d targetCenter = lockedPosition.add(0.0D, target.getHeight() * HUMAN_THEATRE_TORSO_ANCHOR, 0.0D);
        world.spawnParticles(BLOOD_DUST, targetCenter.x, targetCenter.y, targetCenter.z,
                24, 0.28D, 0.38D, 0.28D, 0.035D);
        world.spawnParticles(ParticleTypes.CRIT, targetCenter.x, targetCenter.y, targetCenter.z,
                18, 0.22D, 0.32D, 0.22D, 0.18D);
        CallistoSounds.playHumanTheatreSpike(owner, target.getBlockPos());
    }

    /**
     * The dedicated impale GeoModel already bakes the shaft lean into its own cubes (the
     * bone centre line drifts only ~10 degrees from vertical), and the impale clip no
     * longer applies the old 58 degree root rotation. The shaft therefore rises almost
     * straight up, so the base belongs directly UNDER the victim: a base pushed behind the
     * victim by tan(58) * rise is what left the spike standing beside the body.
     */
    private static ImpalementPlacement findImpalementPlacement(
            ServerWorld world, LivingEntity owner, LivingEntity target) {
        Vec3d forward = horizontalToward(owner, target.getPos());
        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));

        // Look for ground beneath the victim, allowing a small horizontal nudge when the
        // exact column is not solid (edge of a ledge, partial block, low ceiling).
        BlockPos ground = findImpalementGroundNear(world, target.getX(), target.getY() + 3.0D, target.getZ());
        if (ground == null) {
            for (double offset = 0.25D; offset <= 0.95D; offset += 0.2D) {
                for (int dir = 0; dir < 4; dir++) {
                    double angle = dir * Math.PI * 0.5D;
                    double x = target.getX() + Math.cos(angle) * offset;
                    double z = target.getZ() + Math.sin(angle) * offset;
                    ground = findImpalementGroundNear(world, x, target.getY() + 3.0D, z);
                    if (ground != null) break;
                }
                if (ground != null) break;
            }
        }
        if (ground == null) {
            ground = findImpalementGroundFallback(world, target.getX(), target.getY() + 0.5D, target.getZ());
        }
        if (ground == null) return null;
        return new ImpalementPlacement(ground.toImmutable(), target.getX(), target.getZ(), yaw);
    }

    private static ImpalementPlacement findImpalementPlacementPrecise(
            ServerWorld world, LivingEntity owner, LivingEntity target) {
        Vec3d forward = horizontalToward(owner, target.getPos());
        double victimFeetY = target.getY() + HUMAN_THEATRE_TARGET_LIFT;
        double torsoY = victimFeetY + target.getHeight() * HUMAN_THEATRE_TORSO_ANCHOR;
        double tanTilt = Math.tan(Math.toRadians(HUMAN_THEATRE_SPIKE_TILT_DEGREES));

        // Estimate from the victim's current floor, then correct for the actual block
        // height at the spike base. Iteration handles shallow terrain changes.
        double horizontalOffset = Math.max(0.0D, (torsoY - target.getY()) * tanTilt);
        BlockPos ground = null;
        double baseX = target.getX();
        double baseZ = target.getZ();

        for (int attempt = 0; attempt < 5; attempt++) {
            baseX = target.getX() - forward.x * horizontalOffset;
            baseZ = target.getZ() - forward.z * horizontalOffset;
            ground = findImpalementGroundNear(world, baseX, target.getY() + 5.0D, baseZ);
            if (ground == null) return null;

            double baseY = ground.getY() + 1.0D;
            double rise = torsoY - baseY;
            if (rise < 0.20D || rise > 1.58D) return null;
            double correctedOffset = rise * tanTilt;
            if (Math.abs(correctedOffset - horizontalOffset) < 0.025D) {
                horizontalOffset = correctedOffset;
                break;
            }
            horizontalOffset = correctedOffset;
        }

        baseX = target.getX() - forward.x * horizontalOffset;
        baseZ = target.getZ() - forward.z * horizontalOffset;
        BlockPos finalGround = findImpalementGroundNear(world, baseX, target.getY() + 5.0D, baseZ);
        if (finalGround == null) return null;

        double baseY = finalGround.getY() + 1.0D;
        double verticalGap = target.getY() - baseY;
        double torsoRise = torsoY - baseY;
        if (verticalGap < -0.45D || verticalGap > 1.65D || torsoRise < 0.20D || torsoRise > 1.58D) {
            return null;
        }

        // Final sub-block correction makes the shaft centreline intersect the torso,
        // rather than passing through the victim's feet or floating beside the body.
        horizontalOffset = torsoRise * tanTilt;
        baseX = target.getX() - forward.x * horizontalOffset;
        baseZ = target.getZ() - forward.z * horizontalOffset;
        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        return new ImpalementPlacement(finalGround.toImmutable(), baseX, baseZ, yaw);
    }

    private static BlockPos findImpalementGroundFallback(ServerWorld world, double x, double y, double z) {
        // Search a wider footprint and require only a solid base, not three clear
        // blocks above it. The spike is an entity model and can render under ceilings.
        for (double radius : new double[]{0.0D, 0.20D, 0.40D, 0.60D}) {
            for (int ix = -1; ix <= 1; ix++) {
                for (int iz = -1; iz <= 1; iz++) {
                    BlockPos pos = BlockPos.ofFloored(x + ix * radius, Math.floor(y) - 1.0D, z + iz * radius);
                    while (pos.getY() > world.getBottomY()
                            && !world.getBlockState(pos).isSolidBlock(world, pos)) {
                        pos = pos.down();
                    }
                    if (world.getBlockState(pos).isSolidBlock(world, pos)) return pos;
                }
            }
        }
        return null;
    }

    private static BlockPos findImpalementGroundNear(ServerWorld world, double x, double y, double z) {
        double[][] offsets = {
                {0.0D, 0.0D},
                {0.12D, 0.0D}, {-0.12D, 0.0D},
                {0.0D, 0.12D}, {0.0D, -0.12D},
                {0.12D, 0.12D}, {-0.12D, -0.12D},
                {0.12D, -0.12D}, {-0.12D, 0.12D}
        };
        for (double[] offset : offsets) {
            BlockPos ground = findGround(world, x + offset[0], y, z + offset[1]);
            if (ground != null) return ground;
        }
        return null;
    }

    public static void startPlayerTear(PlayerEntity player) {
        UUID id = player.getUuid();
        if (!(player.getWorld() instanceof ServerWorld)
                || !player.isAlive()
                || player.isSpectator()
                || !isHoldingTibia(player)
                || TEAR_READY_AT.getOrDefault(id, 0L) > player.getWorld().getTime()
                || PLAYER_TEAR_INPUT_HELD.contains(id)
                || BLADE_CAPTIVES.containsKey(id) || IMPALEMENTS.containsKey(id)
                || hasPendingTheatreFor(id)) {
            return;
        }

        // V has priority while Tibia is held. A previous melee/jump recovery must not
        // make the signature skill silently unusable.
        resetCombo(id);
        JUMP_STATES.remove(id);
        PLAYER_TEAR_INPUT_HELD.add(id);
        TEAR_STATES.put(id,
                new TearState(player, true, PLAYER_TEAR_CHARGE_TICKS, player.getPos()));
        triggerTibia(player, ActionProfiles.get(ActionId.TIBIA_TEAR_PULL).weaponAnimation());
        ActionTimelineManager.start(player, ActionId.TIBIA_TEAR_PULL);
    }

    public static void startNpcTear(LivingEntity owner, LivingEntity target, int duration) {
        if (!(owner.getWorld() instanceof ServerWorld)
                || !owner.isAlive()
                || BLADE_CAPTIVES.containsKey(owner.getUuid()) || IMPALEMENTS.containsKey(owner.getUuid())
                || owner.getMainHandStack().getItem() != MiseruItems.TIBIA
                || MELEE_STATES.containsKey(owner.getUuid())
                || JUMP_STATES.containsKey(owner.getUuid())
                || TEAR_STATES.containsKey(owner.getUuid())
                || hasPendingTheatreFor(owner.getUuid())) {
            return;
        }

        resetCombo(owner.getUuid());
        int chargeTicks = PLAYER_TEAR_CHARGE_TICKS;
        TEAR_STATES.put(owner.getUuid(),
                new TearState(owner, false, chargeTicks, target.getPos()));
        CallistoSounds.playRedThreadVoice(owner);
        triggerTibia(owner, ActionProfiles.get(ActionId.TIBIA_TEAR_PULL).weaponAnimation());
        ActionTimelineManager.start(owner, ActionId.TIBIA_TEAR_PULL);
    }

    public static void stopTear(LivingEntity owner) {
        PLAYER_TEAR_INPUT_HELD.remove(owner.getUuid());
        TearState state = TEAR_STATES.remove(owner.getUuid());
        if (state != null) {

            if (!state.burstDone) {
                triggerTibia(owner, "tear_release");
                ActionTimelineManager.cancel(owner, ActionId.TIBIA_TEAR_PULL);
            }
        }
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 200 == 0) {
            long now = server.getOverworld().getTime();
            TEAR_READY_AT.values().removeIf(end -> end <= now);
            SpotlightSkill.expire(now);
        }
        ActionTimelineManager.tick();
        // Advance the authored weapon pose first, then write the captive's final socket
        // transform. This removes the previous one-server-tick lag between blade and target.
        tickMelee();
        tickComboHolds();
        tickJumpSlams();
        tickTearStates();
        tickHumanTheatres();
        tickImpalements();
    }

    public static void clearActions(LivingEntity owner) {
        stopTear(owner);
        resetCombo(owner.getUuid());
        UUID captor = BLADE_CAPTIVES.get(owner.getUuid());
        if (captor != null) resetCombo(captor);
        JUMP_STATES.remove(owner.getUuid());
        PENDING_THEATRES.entrySet().removeIf(entry -> {
            PendingHumanTheatre state = entry.getValue();
            boolean ownerMatches = state.owner.getUuid().equals(owner.getUuid());
            boolean matches = ownerMatches || state.target.getUuid().equals(owner.getUuid());
            if (matches) {

                ActionTimelineManager.cancel(state.owner, ActionId.HUMAN_THEATRE);
            }
            return matches;
        });
        releaseImpalement(owner.getUuid(), true);
        for (Map.Entry<UUID, ImpalementState> entry
                : new java.util.ArrayList<>(IMPALEMENTS.entrySet())) {
            if (entry.getValue().owner == owner) releaseImpalement(entry.getKey(), true);
        }
        ActionTimelineManager.clear(owner);
    }

    // The C2S packet retains its previous fields for protocol continuity, but all clicks
    // now advance the same six-step sequence. Server owns the step and target.
    public static boolean startMelee(LivingEntity owner, boolean ignoredThrust, boolean ignoredExpanded) {
        UUID id=owner.getUuid();
        if (!(owner.getWorld() instanceof ServerWorld world) || !owner.isAlive()
                || !owner.getMainHandStack().isOf(MiseruItems.TIBIA) || BLADE_CAPTIVES.containsKey(id)
                || IMPALEMENTS.containsKey(id) || JUMP_STATES.containsKey(id) || TEAR_STATES.containsKey(id)
                || hasPendingTheatreFor(id) || (owner instanceof PlayerEntity p && p.isSpectator())) return false;
        ComboState combo=COMBOS.get(id);
        if (combo!=null && !validCombo(combo)) { resetCombo(id); combo=null; }
        MeleeState active=MELEE_STATES.get(id);
        // Only validate the next branch between attacks. While step six is already
        // playing its throw/release frames, further input is buffered as before.
        if (active == null && combo != null && combo.next >= 5 && !validCaptive(combo)) {
            resetCombo(id);
            combo = null;
        }
        if (active!=null) {
            // One input may be buffered during recovery. Extra packets cannot skip steps.
            if (owner instanceof PlayerEntity && active.hitResolved) active.queued=true;
            return false;
        }
        if (combo==null) { combo=new ComboState(owner,world); COMBOS.put(id,combo); }
        beginComboStep(combo);
        return true;
    }

    private static void beginComboStep(ComboState combo) {
        LivingEntity owner = combo.owner;
        int step = combo.next;
        ActionId id = TibiaComboMotion.action(step);
        ActionProfile profile = ActionProfiles.get(id);
        int durationTicks = owner instanceof CallistoEntity
                ? Math.max(1, Math.round(profile.durationTicks() * NPC_COMBO_DURATION_SCALE))
                : profile.durationTicks();
        int originalHitTick = profile.eventTick(ActionEventType.HIT, 5);
        int hitTick = owner instanceof CallistoEntity
                ? Math.max(1, Math.min(durationTicks,
                        Math.round(originalHitTick * NPC_COMBO_DURATION_SCALE)))
                : originalHitTick;

        MELEE_STATES.put(owner.getUuid(),
                new MeleeState(combo, step, profile, durationTicks, hitTick));
        if (step == 1) CallistoSounds.playNpcComboVoice(owner);
        combo.deadline = combo.world.getTime() + durationTicks + TibiaComboMotion.HOLD_TICKS;
        if (step == 4) {
            Vec3d f = horizontalForward(owner);
            owner.addVelocity(f.x * .52D, .02D, f.z * .52D);
            owner.velocityModified = true;
        }
        ActionTimelineManager.start(owner, id, durationTicks);
        if (step == 5) {
            // Start the blade growth as an owner action. Its visual timeline is no longer
            // cancelled when the captive dies; only the later sixth-hit eligibility depends
            // on the captive remaining valid.
            combo.growthStarted = true;
            triggerTibia(owner, "grow");
        } else {
            triggerTibia(owner, profile.weaponAnimation());
        }
    }

    private static boolean validCombo(ComboState c) {
        // The combo belongs to the wielder, not to one Java ItemStack object identity.
        // Inventory/network updates may replace the stack instance while preserving the
        // same Tibia item. Do not cancel the weapon action merely because that reference changed.
        return c.owner.isAlive() && !c.owner.isRemoved() && c.owner.getWorld()==c.world
                && c.owner.getMainHandStack().isOf(MiseruItems.TIBIA)
                && !BLADE_CAPTIVES.containsKey(c.owner.getUuid()) && !IMPALEMENTS.containsKey(c.owner.getUuid())
                && (!(c.owner instanceof PlayerEntity p)||!p.isSpectator()) && c.world.getTime()<c.deadline;
    }
    private static boolean validCaptive(ComboState c) {
        for (BladeCaptive captive : c.captives) {
            if (validCaptive(c, captive)) return true;
        }
        return false;
    }

    private static boolean validCaptive(ComboState c, BladeCaptive captive) {
        LivingEntity target = captive.target();
        return captive.rig().isValid() && !target.isRemoved() && target.isAlive()
                && target.getWorld() == c.world && isDamageTarget(c.owner, target)
                && c.owner.getUuid().equals(BLADE_CAPTIVES.get(target.getUuid()))
                && (!(target instanceof PlayerEntity player) || !player.isSpectator());
    }

    private static void releaseCaptive(ComboState combo, BladeCaptive captive, Vec3d velocity) {
        if (!combo.captives.remove(captive)) return;
        LivingEntity target = captive.target();
        syncImpalementLink(combo, captive, false);
        BLADE_CAPTIVES.remove(target.getUuid(), combo.owner.getUuid());
        captive.rig().release(velocity, velocity.lengthSquared() < 1.0E-6D);
    }

    private static void releaseBlade(ComboState c, Vec3d velocity) {
        for (BladeCaptive captive : new ArrayList<>(c.captives)) {
            releaseCaptive(c, captive, velocity);
        }
    }

    private static void syncImpalementLink(ComboState combo, BladeCaptive captive, boolean active) {
        ServerWorld world = combo.world;
        LivingEntity target = captive.target();
        ImpalementLinkPayload payload = new ImpalementLinkPayload(
                combo.owner.getId(), target.getId(), captive.bladeOffset(), active);
        Set<ServerPlayerEntity> recipients = new HashSet<>();
        if (!combo.owner.isRemoved()) recipients.addAll(PlayerLookup.tracking(combo.owner));
        if (!target.isRemoved()) recipients.addAll(PlayerLookup.tracking(target));
        if (!combo.owner.isRemoved() && combo.owner instanceof ServerPlayerEntity player) recipients.add(player);
        if (!target.isRemoved() && target instanceof ServerPlayerEntity player) recipients.add(player);
        for (ServerPlayerEntity recipient : recipients) {
            if (recipient.getWorld() == world) ServerPlayNetworking.send(recipient, payload);
        }
    }

    /** Sends all active blade links when a watcher starts tracking the owner, or the matching link for a target. */
    public static void syncImpalementTo(net.minecraft.entity.Entity trackedEntity, ServerPlayerEntity watcher) {
        ComboState combo = COMBOS.get(trackedEntity.getUuid());
        if (combo == null) {
            UUID ownerId = BLADE_CAPTIVES.get(trackedEntity.getUuid());
            if (ownerId != null) combo = COMBOS.get(ownerId);
        }
        if (combo == null || combo.captives.isEmpty()) return;
        for (BladeCaptive captive : combo.captives) {
            if (trackedEntity == combo.owner || trackedEntity == captive.target()) {
                ServerPlayNetworking.send(watcher, new ImpalementLinkPayload(
                        combo.owner.getId(), captive.target().getId(), captive.bladeOffset(), true));
            }
        }
    }

    private static void resetCombo(UUID id) {
        MELEE_STATES.remove(id);
        ComboState c=COMBOS.remove(id);
        if(c==null)return;
        releaseBlade(c,Vec3d.ZERO);
        ItemStack currentStack = c.owner.getMainHandStack();
        boolean stillHoldingTibia = currentStack.isOf(MiseruItems.TIBIA);
        boolean animateShrink = c.growthStarted && !c.throwCompleted
                && c.owner.getWorld()==c.world && !c.owner.isRemoved() && stillHoldingTibia;
        if(c.owner.getWorld()==c.world && !c.owner.isRemoved() && currentStack.getItem() instanceof TibiaItem tibia) {
            if (animateShrink) {
                tibia.trigger(c.owner,currentStack,"shrink");
                ActionTimelineManager.start(c.owner,ActionId.TIBIA_COMBO_SHRINK);
            } else {
                tibia.trigger(c.owner,currentStack,"combo_reset");
                ActionTimelineManager.cancel(c.owner,null);
            }
        } else {
            ActionTimelineManager.cancel(c.owner,null);
        }
    }
    private static void tickComboHolds() {
        for (ComboState c : new ArrayList<>(COMBOS.values())) {
            if (!c.captives.isEmpty()) c.deadline = c.world.getTime() + TibiaComboMotion.HOLD_TICKS;
            if (!validCombo(c)) { resetCombo(c.owner.getUuid()); continue; }
            if (c.captives.isEmpty()) continue;
            MeleeState active = MELEE_STATES.get(c.owner.getUuid());
            ActionId action = active == null
                    ? (c.grown ? ActionId.TIBIA_COMBO_HOLD_GROWN : ActionId.TIBIA_COMBO_HOLD)
                    : active.profile.id();
            float progress = active == null ? 0.0F : active.ticks / (float) active.durationTicks;
            moveCaptives(c, action, progress);
        }
    }

    private static boolean moveCaptives(ComboState c, ActionId action, float progress) {
        for (BladeCaptive captive : new ArrayList<>(c.captives)) {
            if (!validCaptive(c, captive)
                    || !captive.rig().update(action, progress, c.grown)) {
                releaseCaptive(c, captive, Vec3d.ZERO);
            }
        }
        return validCaptive(c);
    }

    private static boolean capture(ComboState c, LivingEntity target, float progress) {
        UUID id = target.getUuid();
        if (c.captives.size() >= MAX_BLADE_CAPTIVES
                || !isDamageTarget(c.owner, target) || BLADE_CAPTIVES.containsKey(id)
                || hasBladeVictim(target) || target.hasVehicle() || target.hasPassengers()) return false;
        if (target instanceof PlayerEntity player && player.isSpectator()) return false;

        // Priority arbitration: sword impalement supersedes Human Theatre for this target.
        yieldHumanTheatreToBlade(target);
        if (BLADE_CAPTIVES.containsKey(id) || IMPALEMENTS.containsKey(id)
                || PENDING_THEATRES.containsKey(id)) return false;

        double bladeOffset = c.captives.size() * BLADE_CAPTIVE_SPACING;
        BladeImpalementRig rig = new BladeImpalementRig(c.owner, target, c.world, bladeOffset);
        BladeCaptive captive = new BladeCaptive(target, rig, bladeOffset);
        c.captives.add(captive);
        BLADE_CAPTIVES.put(id, c.owner.getUuid());
        syncImpalementLink(c, captive, true);

        // Stop any custom action the newly impaled target was already performing.
        resetCombo(id);
        stopTear(target);
        JUMP_STATES.remove(id);
        ActionTimelineManager.cancel(target, null);

        // Each additional victim is placed at a stable offset along the same blade axis.
        if (!rig.update(ActionId.TIBIA_COMBO_IMPALE, progress, c.grown)) {
            releaseCaptive(c, captive, Vec3d.ZERO);
            return false;
        }
        return true;
    }

    private static void tickMelee() {
        for(MeleeState state:new java.util.ArrayList<>(MELEE_STATES.values())) {
            ComboState c=state.combo;
            UUID id=c.owner.getUuid();
            if(MELEE_STATES.get(id)!=state)continue;
            if(!validCombo(c)){resetCombo(id);continue;}
            // Step five is allowed to finish its weapon-growth timeline even if the
            // impaled victim dies or is released mid-animation. Captive validity is
            // checked when step five starts and again before step six, not every tick
            // while the blade is growing.
            if (state.step == 6 && !state.hitResolved && !validCaptive(c)) {
                boolean restart = c.owner instanceof CallistoEntity || state.queued;
                resetCombo(id);
                if (restart) startMelee(c.owner, false, false);
                continue;
            }
            state.ticks++;
            if(state.ticks==state.hitTick && !state.hitResolved){
                performMelee(c.world,state);
                state.hitResolved=true;
                playMeleeSound(c.world,state);
            }
            if(MELEE_STATES.get(id)!=state)continue;
            if(state.ticks>=state.durationTicks) {
                MELEE_STATES.remove(id);
                if ((state.step == 4 || state.step == 5) && !validCaptive(c)) {
                    // A missed fourth thrust returns to step one. If the captive is lost
                    // during the fifth-hit growth, let the growth animation finish first,
                    // then reset instead of starting the sixth throw without a target.
                    boolean restart = c.owner instanceof CallistoEntity || state.queued;
                    resetCombo(id);
                    if (restart) startMelee(c.owner, false, false);
                    continue;
                }
                c.next=TibiaComboMotion.next(state.step);
                c.deadline=c.world.getTime()+TibiaComboMotion.HOLD_TICKS;
                if (state.step == 6) {
                    c.throwCompleted = true;
                    boolean queued = state.queued;
                    resetCombo(id);
                    if (queued) startMelee(c.owner, false, false);
                    continue;
                }
                // Callisto NPCs execute the six input-driven stages as one continuous combo;
                // players retain the original input-buffered cadence. Jump Slam is manual.
                if(c.owner instanceof CallistoEntity){beginComboStep(c);continue;}
                if(state.queued){beginComboStep(c);continue;}
                if(state.step==4 || state.step==5){
                    ActionId hold=c.grown?ActionId.TIBIA_COMBO_HOLD_GROWN:ActionId.TIBIA_COMBO_HOLD;
                    triggerTibia(c.owner,ActionProfiles.get(hold).weaponAnimation());
                    ActionTimelineManager.start(c.owner,hold);
                }
            }
        }
    }
    private static boolean comboDamage(ComboState c,LivingEntity target,float amount) {
        var source=c.owner instanceof PlayerEntity p?p.getDamageSources().playerAttack(p):c.owner.getDamageSources().mobAttack(c.owner);
        return AutomanikinManager.damageWithTibia(c.owner,target,source,amount);
    }
    private static void performMelee(ServerWorld world,MeleeState state) {
        ComboState c=state.combo;LivingEntity owner=c.owner;int step=state.step;
        if (step == 5) {
            c.grown = true;
            triggerTibia(owner, "grown");
            for (BladeCaptive captive : new ArrayList<>(c.captives)) {
                if (!validCaptive(c, captive)) {
                    releaseCaptive(c, captive, Vec3d.ZERO);
                    continue;
                }
                comboDamage(c, captive.target(), 18F);
                if (!validCaptive(c, captive)) releaseCaptive(c, captive, Vec3d.ZERO);
            }
            return;
        }
        if (step == 6) {
            if (!validCaptive(c)) return;
            if (!moveCaptives(c, state.profile.id(), state.ticks / (float) state.durationTicks)) {
                releaseBlade(c, Vec3d.ZERO);
                return;
            }
            Vec3d throwForward = horizontalForward(owner);
            int releasedIndex = 0;
            for (BladeCaptive captive : new ArrayList<>(c.captives)) {
                LivingEntity target = captive.target();
                comboDamage(c, target, 8F);
                boolean survives = target.isAlive() && isDamageTarget(owner, target);
                Vec3d throwVelocity = survives
                        ? throwForward.multiply(2.0D).add(0.0D, 0.55D + releasedIndex * 0.035D, 0.0D)
                        : Vec3d.ZERO;
                releaseCaptive(c, captive, throwVelocity);
                releasedIndex++;
            }
            return;
        }
        if (step == 4) {
            performThrustPierce(world, state);
            return;
        }
        double range=MELEE_SLASH_RANGE;
        Vec3d forward=horizontalForward(owner);
        var path=state.profile.bladePath();
        var samples=BladePathCollision.sampleWorld(owner,path,path.activeStart(),path.activeEnd(),20);
        // Sweep follows the authored path, not the vanilla swing cone. The vertical extent
        // must cover targets straight above/below the wielder, not just hand height.
        var targets=new java.util.ArrayList<>(world.getEntitiesByClass(LivingEntity.class,owner.getBoundingBox().expand(range,range,range),
                target->isDamageTarget(owner,target)&&owner.canSee(target)&&!BLADE_CAPTIVES.containsKey(target.getUuid())));
        targets.sort(java.util.Comparator.comparingDouble(owner::squaredDistanceTo));
        for(LivingEntity target:targets){
            if(owner.squaredDistanceTo(target)>range*range)continue;
            Box box=target.getBoundingBox().expand(.35D,.30D,.35D);
            boolean hit=BladePathCollision.intersects(box,samples);
            if(!hit && owner.squaredDistanceTo(target)<=2.25D){
                Vec3d d=target.getPos().subtract(owner.getPos());Vec3d flat=new Vec3d(d.x,0,d.z);
                hit=flat.lengthSquared()<.0001D||flat.normalize().dotProduct(forward)>.5D;
            }
            // The authored sweep is a horizontal fan at hand height, so a target above or
            // below the wielder can never intersect it. Fall back to a cone around the real
            // look vector (pitch included) so aiming up or down actually connects.
            if(!hit) hit=inLookCone(owner,target,range);
            if(!hit)continue;
            if (comboDamage(c, target, step == 3 ? 10F : 8F)) {
                target.addVelocity(forward.x * .32D, .09D, forward.z * .32D);
                target.velocityModified = true;
            }
        }
    }
    /**
     * Fourth-hit piercing is a dedicated forward blade corridor, not the generic swing sweep.
     * This catches every living target intersecting the same thrust lane, front-to-back, and
     * captures up to three targets on one shared blade axis.
     */
    private static void performThrustPierce(ServerWorld world, MeleeState state) {
        ComboState combo = state.combo;
        LivingEntity owner = combo.owner;
        Vec3d forward = horizontalForward(owner);
        Vec3d right = new Vec3d(forward.z, 0.0D, -forward.x)
                .multiply(owner.getMainArm() == net.minecraft.util.Arm.RIGHT ? 1.0D : -1.0D);
        Vec3d bladeLane = owner.getPos()
                .add(0.0D, owner.getHeight() * 0.34D + 0.65D, 0.0D)
                .add(right.multiply(0.30D));
        Vec3d start = bladeLane.add(forward.multiply(0.25D));
        Vec3d end = bladeLane.add(forward.multiply(MELEE_THRUST_RANGE));
        Box search = owner.getBoundingBox().expand(MELEE_THRUST_RANGE + 1.0D,
                MELEE_THRUST_RANGE + 1.0D, MELEE_THRUST_RANGE + 1.0D);

        List<LivingEntity> candidates = new ArrayList<>(world.getEntitiesByClass(
                LivingEntity.class, search,
                target -> isDamageTarget(owner, target)
                        && !BLADE_CAPTIVES.containsKey(target.getUuid())
                        && !(target instanceof PlayerEntity player && player.isSpectator())));
        candidates.sort(java.util.Comparator.comparingDouble(
                target -> target.getPos().subtract(start).dotProduct(forward)));

        float progress = state.ticks / (float) state.durationTicks;
        for (LivingEntity target : candidates) {
            if (combo.captives.size() >= MAX_BLADE_CAPTIVES) break;
            double along = target.getPos().subtract(owner.getPos()).dotProduct(forward);
            if (along < 0.0D || along > MELEE_THRUST_RANGE + target.getWidth()) continue;
            if (!owner.canSee(target)) continue;

            // Expand the target volume around the blade centreline to account for model
            // width, small elevation differences, and network/interpolation-sized offsets.
            Box hitVolume = target.getBoundingBox().expand(0.58D, 0.62D, 0.58D);
            boolean intersects = hitVolume.contains(start) || hitVolume.contains(end)
                    || hitVolume.raycast(start, end).isPresent();
            // The thrust corridor is horizontal; aiming up or down needs the look cone too.
            if (!intersects) intersects = inLookCone(owner, target, MELEE_THRUST_RANGE);
            if (!intersects) continue;

            if (comboDamage(combo, target, 9.0F) && target.isAlive()) {
                capture(combo, target, progress);
            }
        }
    }

    private static void playMeleeSound(ServerWorld world,MeleeState state) {
        CallistoSounds.playComboAttack(state.combo.owner, state.step);
    }
    public static boolean hasBladeCaptive(LivingEntity owner){ComboState c=COMBOS.get(owner.getUuid());return c!=null&&validCaptive(c);}
    private record BladeCaptive(LivingEntity target, BladeImpalementRig rig, double bladeOffset) { }

    private static final class ComboState {
        final LivingEntity owner;
        final ServerWorld world;
        final List<BladeCaptive> captives = new ArrayList<>();
        int next = 1;
        long deadline;
        boolean grown;
        boolean growthStarted;
        boolean throwCompleted;
        ComboState(LivingEntity owner, ServerWorld world) {
            this.owner = owner;
            this.world = world;
            deadline = world.getTime() + TibiaComboMotion.HOLD_TICKS;
        }
    }
    private static final class MeleeState {
        final ComboState combo;
        final int step;
        final ActionProfile profile;
        final int durationTicks;
        final int hitTick;
        int ticks;
        boolean hitResolved, queued;

        MeleeState(ComboState combo, int step, ActionProfile profile, int durationTicks, int hitTick) {
            this.combo = combo;
            this.step = step;
            this.profile = profile;
            this.durationTicks = durationTicks;
            this.hitTick = hitTick;
        }
    }

    private static void tickJumpSlams() {
        Iterator<Map.Entry<UUID, JumpState>> jumps = JUMP_STATES.entrySet().iterator();
        while (jumps.hasNext()) {
            JumpState state = jumps.next().getValue();
            LivingEntity owner = state.owner;

            if (owner.isRemoved() || !owner.isAlive() || !(owner.getWorld() instanceof ServerWorld world)) {
                ActionTimelineManager.cancel(owner, ActionId.TIBIA_JUMP_SLAM);
                jumps.remove();
                continue;
            }

            state.ticks++;
            LivingEntity lockTarget = state.targetUuid == null ? null : getTrackedTarget(world, state.targetUuid);
            if (lockTarget != null) {
                Vec3d toTarget = horizontalToward(owner, lockTarget.getPos());
                state.forward = state.forward.multiply(0.45D).add(toTarget.multiply(0.55D)).normalize();
            }

            state.actionTicks++;
            if (state.actionTicks <= 9) {
                Vec3d v = owner.getVelocity();
                double x = v.x * 0.35D + state.forward.x * 0.65D;
                double z = v.z * 0.35D + state.forward.z * 0.65D;
                owner.setVelocity(x, v.y, z);
                owner.velocityModified = true;
            }

            ActionProfile profile = ActionProfiles.get(ActionId.TIBIA_JUMP_SLAM);
            int descentTick = profile.eventTick(ActionEventType.DESCENT, 9);
            if (state.actionTicks == descentTick && !state.slammed) {
                Vec3d dir = lockTarget != null ? horizontalToward(owner, lockTarget.getPos()) : state.forward;
                state.forward = dir;
                owner.setVelocity(dir.x * 0.62D, -0.98D, dir.z * 0.62D);
                owner.velocityModified = true;
            }

            int earliestLandingTick = profile.eventTick(ActionEventType.LANDING, 10);
            if (!state.slammed && state.actionTicks >= earliestLandingTick
                    && (owner.isOnGround() || state.actionTicks >= 30)) {
                performSlam(world, owner, state.forward, lockTarget);
                state.slammed = true;
                state.slamTick = state.actionTicks;
                triggerTibia(owner, "grown");
            }

            if (state.slammed && state.actionTicks == state.slamTick + 18) {
                triggerTibia(owner, "shrink");
            }
            if (state.slammed && state.actionTicks >= state.slamTick + 30) {
                ActionTimelineManager.cancel(owner, ActionId.TIBIA_JUMP_SLAM);
                jumps.remove();
            }
        }
    }

    private static void tickTearStates() {
        Iterator<Map.Entry<UUID, TearState>> tears = TEAR_STATES.entrySet().iterator();
        while (tears.hasNext()) {
            TearState state = tears.next().getValue();
            LivingEntity owner = state.owner;

            if (owner.isRemoved() || !owner.isAlive() || !(owner.getWorld() instanceof ServerWorld world)) {
                PLAYER_TEAR_INPUT_HELD.remove(owner.getUuid());
                ActionTimelineManager.cancel(owner, ActionId.TIBIA_TEAR_PULL);

                tears.remove();
                continue;
            }

            if (state.playerHeld && owner instanceof PlayerEntity player && !isHoldingTibia(player)) {
                PLAYER_TEAR_INPUT_HELD.remove(owner.getUuid());
                triggerTibia(owner, "tear_release");
                ActionTimelineManager.cancel(owner, ActionId.TIBIA_TEAR_PULL);

                tears.remove();
                continue;
            }

            state.ticks++;
            if (state.playerHeld) state.center = owner.getPos();

            if (state.ticks == 6) triggerTibia(owner, "tear_hold");
            int burstTick = ActionProfiles.get(ActionId.TIBIA_TEAR_PULL)
                    .eventTick(ActionEventType.BURST, state.chargeTicks);

            // Red-thread model is client-side; gameplay burst remains server-authoritative.
            if (state.ticks >= burstTick) {

                if (state.playerHeld && owner instanceof ServerPlayerEntity player) {
                    TEAR_READY_AT.put(owner.getUuid(), world.getTime() + TEAR_COOLDOWN_TICKS);
                    ServerPlayNetworking.send(player, new TearCooldownPayload(TEAR_COOLDOWN_TICKS));
                }
                spawnSpikeField(world, owner, state.center);
                state.burstDone = true;
                triggerTibia(owner, "tear_release");
                tears.remove();
            }
        }
    }

    private static void performSlam(ServerWorld world, LivingEntity owner, Vec3d forward, LivingEntity lockedTarget) {
        owner.fallDistance = 0.0F;

        // Center the shockwave slightly ahead of the actual landing point. The target
        // test uses expanded entity boxes rather than only their feet/position, so tall,
        // short, moving and partially elevated targets are not skipped.
        Vec3d center = lockedTarget != null && lockedTarget.isAlive()
                ? lockedTarget.getPos().add(0.0D, Math.min(0.6D, lockedTarget.getHeight() * 0.15D), 0.0D)
                : owner.getPos().add(forward.multiply(3.2D)).add(0.0D, 0.25D, 0.0D);
        double radius = 7.15D;
        Box search = new Box(
                center.x - radius, owner.getY() - 2.8D, center.z - radius,
                center.x + radius, owner.getY() + 4.2D, center.z + radius);
        var source = owner instanceof PlayerEntity player
                ? player.getDamageSources().playerAttack(player)
                : owner.getDamageSources().mobAttack(owner);

        for (LivingEntity target : world.getEntitiesByClass(
                LivingEntity.class, search, entity -> isDamageTarget(owner, entity))) {
            Box targetBox = target.getBoundingBox().expand(0.42D, 0.28D, 0.42D);
            if (!targetBox.intersects(search)) continue;

            double nearestX = Math.max(targetBox.minX, Math.min(center.x, targetBox.maxX));
            double nearestZ = Math.max(targetBox.minZ, Math.min(center.z, targetBox.maxZ));
            double impactDx = nearestX - center.x;
            double impactDz = nearestZ - center.z;
            if (impactDx * impactDx + impactDz * impactDz > radius * radius) continue;

            double ownerDx = nearestX - owner.getX();
            double ownerDz = nearestZ - owner.getZ();
            double ownerDistanceSq = ownerDx * ownerDx + ownerDz * ownerDz;
            if (ownerDistanceSq > 12.5D * 12.5D) continue;
            if (ownerDistanceSq > 0.01D) {
                double facing = (ownerDx * forward.x + ownerDz * forward.z) / Math.sqrt(ownerDistanceSq);
                if (facing < -0.12D) continue;
            }
            if (targetBox.maxY < owner.getY() - 2.8D || targetBox.minY > owner.getY() + 4.2D) continue;

            if (AutomanikinManager.damageWithTibia(owner, target, source, owner instanceof PlayerEntity ? 17.0F : 19.0F)) {
                Vec3d push = new Vec3d(target.getX() - owner.getX(), 0.0D, target.getZ() - owner.getZ());
                if (push.lengthSquared() < 0.01D) push = forward;
                else push = push.normalize();
                target.addVelocity(push.x * 0.96D, 0.55D, push.z * 0.96D);
            }
        }

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(BLOOD_DUST,
                center.x, center.y, center.z, 18, 1.6D, 0.18D, 1.6D, 0.015D);
        world.spawnParticles(ParticleTypes.CRIT,
                center.x, center.y, center.z, 30, 1.7D, 0.3D, 1.7D, 0.22D);
        CallistoSounds.playJumpSlamImpact(owner);
    }

    private static void tickImpalements() {
        Iterator<Map.Entry<UUID, ImpalementState>> iterator = IMPALEMENTS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ImpalementState> entry = iterator.next();
            ImpalementState state = entry.getValue();
            LivingEntity target = state.target;
            if (state.owner.isRemoved() || !state.owner.isAlive() || state.owner.getWorld() != state.world
                    || target.isRemoved() || !target.isAlive() || target.getWorld() != state.world
                    || BLADE_CAPTIVES.containsKey(target.getUuid()) || hasBladeVictim(target)
                    || (target instanceof MobEntity mob && AutomanikinManager.isAutomanikin(mob))) {
                restoreImpalementTarget(state);
                ActionTimelineManager.cancel(state.owner, ActionId.HUMAN_THEATRE);
                iterator.remove();
                continue;
            }

            if (--state.ticksRemaining <= 0) {
                restoreImpalementTarget(state);
                ActionTimelineManager.cancel(state.owner, ActionId.HUMAN_THEATRE);
                state.world.spawnParticles(BLOOD_DUST,
                        state.lockedPosition.x, state.lockedPosition.y + target.getHeight() * 0.5D,
                        state.lockedPosition.z, 7, 0.22D, 0.28D, 0.22D, 0.012D);
                iterator.remove();
                continue;
            }

            target.setNoGravity(true);
            target.setPosition(state.lockedPosition.x, state.lockedPosition.y, state.lockedPosition.z);
            target.setVelocity(Vec3d.ZERO);
            target.velocityModified = true;
            target.fallDistance = 0.0F;
            if (target instanceof MobEntity mob) mob.getNavigation().stop();
        }
    }

    private static void releaseImpalement(UUID targetId, boolean restore) {
        ImpalementState state = IMPALEMENTS.remove(targetId);
        if (state != null && restore) {
            restoreImpalementTarget(state);
            ActionTimelineManager.cancel(state.owner, ActionId.HUMAN_THEATRE);
        }
    }

    private static void restoreImpalementTarget(ImpalementState state) {
        state.spike.discard();
        LivingEntity target = state.target;
        target.setNoGravity(state.originalNoGravity);
        target.setVelocity(Vec3d.ZERO);
        target.velocityModified = true;
        target.fallDistance = 0.0F;
        if (target instanceof MobEntity mob) mob.getNavigation().stop();
    }

    private static void spawnSpikeField(ServerWorld world, LivingEntity owner, Vec3d center) {
        Set<Long> usedGroundPositions = new HashSet<>();
        // Every spike is placed at the centre of an integer X/Z column. Sampling the
        // same column twice can never produce a new placement, so reject it before
        // asking the world for its surface height.
        Set<Long> sampledColumns = new HashSet<>();
        int spawned = 0;
        int variantOffset = RANDOM.nextInt(BoneSpikeEntity.VARIANT_COUNT);
        Box effectArea = new Box(
                center.x - SPIKE_FIELD_RADIUS - 3.0D, center.y - 5.0D, center.z - SPIKE_FIELD_RADIUS - 3.0D,
                center.x + SPIKE_FIELD_RADIUS + 3.0D, center.y + 6.0D, center.z + SPIKE_FIELD_RADIUS + 3.0D);
        int existingFieldSpikes = world.getEntitiesByClass(BoneSpikeEntity.class, effectArea,
                spike -> !spike.isImpalement()).size();
        int spawnBudget = Math.min(SPIKE_BURST_COUNT,
                Math.max(0, MAX_ACTIVE_FIELD_SPIKES - existingFieldSpikes));

        for (int attempt = 0; attempt < SPIKE_BURST_COUNT * 10 && spawned < spawnBudget; attempt++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            double radius = 3.0D + Math.sqrt(RANDOM.nextDouble()) * (SPIKE_FIELD_RADIUS - 3.0D);
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;

            BlockPos column = BlockPos.ofFloored(x, center.y + 12.0D, z);
            long columnKey = ((long) column.getX() << 32) | (column.getZ() & 0xFFFFFFFFL);
            if (!sampledColumns.add(columnKey)) continue;

            BlockPos ground = findGround(world, x, center.y + 12.0D, z);
            if (ground == null) continue;

            BlockPos spawnPos = ground.up();
            if (!usedGroundPositions.add(spawnPos.asLong())) continue;

            double spawnX = spawnPos.getX() + 0.5D;
            double spawnY = spawnPos.getY();
            double spawnZ = spawnPos.getZ() + 0.5D;

            BoneSpikeEntity spike = new BoneSpikeEntity(MiseruEntities.BONE_SPIKE, world);
            // Rotate through a randomly offset order so large fields always show all three silhouettes.
            spike.setVariant((spawned + variantOffset) % BoneSpikeEntity.VARIANT_COUNT);
            spike.refreshPositionAndAngles(spawnX, spawnY, spawnZ, RANDOM.nextFloat() * 360.0F, 0.0F);
            if (!world.spawnEntity(spike)) continue;

            world.spawnParticles(BLOOD_DUST,
                    spawnX, spawnY + 0.2D, spawnZ, 5, 0.35D, 0.12D, 0.35D, 0.02D);
            world.spawnParticles(ParticleTypes.DRIPPING_LAVA,
                    spawnX, spawnY + 0.15D, spawnZ, 1, 0.12D, 0.12D, 0.12D, 0.0D);
            spawned++;
        }

        // A single broad damage pulse makes the whole red-thread field read as one attack.
        Box field = new Box(
                center.x - SPIKE_FIELD_RADIUS, center.y - 4.0D, center.z - SPIKE_FIELD_RADIUS,
                center.x + SPIKE_FIELD_RADIUS, center.y + 5.0D, center.z + SPIKE_FIELD_RADIUS);
        for (LivingEntity target : world.getEntitiesByClass(
                LivingEntity.class, field, entity -> isDamageTarget(owner, entity)
                        && horizontalDistanceSquared(entity.getPos(), center) <= SPIKE_FIELD_RADIUS * SPIKE_FIELD_RADIUS)) {
            Vec3d away = target.getPos().subtract(center);
            Vec3d horizontal = new Vec3d(away.x, 0.0D, away.z);
            if (horizontal.lengthSquared() < 0.01D) {
                horizontal = new Vec3d(0.0D, 0.0D, 1.0D);
            } else {
                horizontal = horizontal.normalize();
            }

            var source = owner instanceof PlayerEntity player
                    ? player.getDamageSources().playerAttack(player)
                    : owner.getDamageSources().mobAttack(owner);
            AutomanikinManager.damageWithTibia(owner, target, source, RED_THREAD_SPIKE_DAMAGE);
            target.addVelocity(horizontal.x * 0.55D, 0.58D, horizontal.z * 0.55D);
        }

        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y + 0.2D, center.z, 2, 1.0D, 0.2D, 1.0D, 0.0D);
        world.spawnParticles(BLOOD_DUST,
                center.x, center.y + 0.5D, center.z, 24, 3.8D, 0.22D, 3.8D, 0.018D);
        world.spawnParticles(ParticleTypes.CRIT,
                center.x, center.y + 0.4D, center.z, 70, 5.0D, 0.4D, 5.0D, 0.24D);
        CallistoSounds.playRedThreadSpike(owner, BlockPos.ofFloored(center));
    }

    private static LivingEntity findBestJumpTarget(ServerWorld world, LivingEntity owner, double range) {
        Vec3d forward = horizontalForward(owner);
        Box search = owner.getBoundingBox().expand(range, 4.0D, range);
        LivingEntity best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, search,
                entity -> isDamageTarget(owner, entity) && owner.canSee(entity))) {
            Vec3d delta = target.getPos().subtract(owner.getPos());
            Vec3d flat = new Vec3d(delta.x, 0.0D, delta.z);
            double distSq = flat.lengthSquared();
            if (distSq > range * range || distSq < 0.01D) continue;
            Vec3d dir = flat.normalize();
            double facing = dir.dotProduct(forward);
            if (facing < 0.18D) continue;
            double score = distSq * (1.45D - facing);
            if (score < bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    private static LivingEntity getTrackedTarget(ServerWorld world, UUID id) {
        if (id == null) return null;
        var entity = world.getEntity(id);
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private static Vec3d horizontalToward(LivingEntity owner, Vec3d target) {
        Vec3d flat = new Vec3d(target.x - owner.getX(), 0.0D, target.z - owner.getZ());
        return flat.lengthSquared() < 1.0E-5D ? horizontalForward(owner) : flat.normalize();
    }

    private static double horizontalDistanceSquared(Vec3d a, Vec3d b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static boolean isDamageTarget(LivingEntity owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || target.isTeammate(owner)
                || (target instanceof PlayerEntity player && player.isSpectator())) return false;
        if (target instanceof CallistoEntity || target instanceof MiniCreeperEntity) return false;
        return !(target instanceof MobEntity mob && AutomanikinManager.isAutomanikin(mob));
    }

    private static BlockPos findGround(ServerWorld world, double x, double y, double z) {
        BlockPos probe = BlockPos.ofFloored(x, y, z);
        int minY = world.getBottomY();

        // WORLD_SURFACE returns the first free Y above the highest non-air block
        // in this column. This replaces a potentially hundreds-of-blocks-long
        // downward scan with one heightmap lookup plus four local block checks.
        int surfaceY = world.getTopY(Heightmap.Type.WORLD_SURFACE,
                probe.getX(), probe.getZ());
        int groundY = surfaceY - 1;

        // Preserve the old probe-height semantics for the uncommon case where a
        // roof/overhang is above the probe point: the previous scan deliberately
        // started below that overhang, so only this edge case uses the old scan.
        if (groundY > probe.getY()) {
            BlockPos scan = probe;
            while (scan.getY() > minY && world.getBlockState(scan).isAir()) {
                scan = scan.down();
            }
            groundY = scan.getY();
        }

        if (groundY < minY) return null;
        BlockPos ground = new BlockPos(probe.getX(), groundY, probe.getZ());
        if (world.getBlockState(ground).isAir()
                || !world.getBlockState(ground).isSolidBlock(world, ground)) {
            return null;
        }

        // Preserve the existing three-block clearance required by the spike models.
        for (int i = 1; i <= 3; i++) {
            if (!world.getBlockState(ground.up(i)).isAir()) return null;
        }
        return ground;
    }

    /**
     * True when {@code target} sits inside a cone around the wielder's real look vector.
     *
     * <p>All authored Tibia click paths are horizontal fans at hand height, so a target
     * straight above or below the wielder can never be touched by them. This cone restores
     * vertical reach for aiming up/down while keeping the same distance limit.</p>
     */
    private static boolean inLookCone(LivingEntity owner, LivingEntity target, double range) {
        Vec3d eye = owner.getEyePos();
        Vec3d look = owner.getRotationVec(1.0F);
        if (look.lengthSquared() < 1.0E-6D) return false;
        look = look.normalize();

        Vec3d to = target.getBoundingBox().getCenter().subtract(eye);
        double distance = to.length();
        double limit = range + target.getWidth() * 0.5D;
        if (distance < 1.0E-4D || distance > limit) return false;

        // Roughly a 42 degree half-angle; close targets get a little more grace.
        double required = distance <= 1.6D ? 0.55D : 0.74D;
        return to.normalize().dotProduct(look) >= required;
    }

    private static Vec3d horizontalForward(LivingEntity owner) {
        Vec3d look = owner.getRotationVec(1.0F);
        Vec3d horizontal = new Vec3d(look.x, 0.0D, look.z);
        return horizontal.lengthSquared() < 1.0E-5D
                ? new Vec3d(0.0D, 0.0D, 1.0D)
                : horizontal.normalize();
    }

    private static void triggerTibia(LivingEntity owner, String animation) {
        if (owner.getMainHandStack().getItem() instanceof TibiaItem tibia) {
            tibia.trigger(owner, owner.getMainHandStack(), animation);
        }
    }

    private record ImpalementPlacement(BlockPos ground, double baseX, double baseZ, float yaw) { }

    private static final class PendingHumanTheatre {
        private final LivingEntity owner;
        private final LivingEntity target;
        private final ServerWorld world;
        private ImpalementPlacement placement;
        private int ticks;

        private PendingHumanTheatre(LivingEntity owner, LivingEntity target, ServerWorld world,
                                    ImpalementPlacement placement) {
            this.owner = owner;
            this.target = target;
            this.world = world;
            this.placement = placement;
        }
    }

    private static final class ImpalementState {
        private final LivingEntity owner;
        private final LivingEntity target;
        private final ServerWorld world;
        private final Vec3d lockedPosition;
        private final boolean originalNoGravity;
        private final BoneSpikeEntity spike;
        private int ticksRemaining;

        private ImpalementState(LivingEntity owner, LivingEntity target, ServerWorld world,
                                Vec3d lockedPosition, boolean originalNoGravity, int ticksRemaining, BoneSpikeEntity spike) {
            this.owner = owner;
            this.target = target;
            this.world = world;
            this.lockedPosition = lockedPosition;
            this.originalNoGravity = originalNoGravity;
            this.spike = spike;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class JumpState {
        private final LivingEntity owner;
        private Vec3d forward;
        private final UUID targetUuid;
        private int ticks;
        private int actionTicks;
        private int slamTick;
        private boolean slammed;

        private JumpState(LivingEntity owner, Vec3d forward, UUID targetUuid) {
            this.owner = owner;
            this.forward = forward;
            this.targetUuid = targetUuid;
        }
    }

    private static final class TearState {
        private final LivingEntity owner;
        private final boolean playerHeld;
        private final int chargeTicks;
        private int ticks;
        private boolean burstDone;
        private Vec3d center;

        private TearState(LivingEntity owner, boolean playerHeld, int chargeTicks, Vec3d center) {
            this.owner = owner;
            this.playerHeld = playerHeld;
            this.chargeTicks = chargeTicks;
            this.center = center;
        }
    }
}
