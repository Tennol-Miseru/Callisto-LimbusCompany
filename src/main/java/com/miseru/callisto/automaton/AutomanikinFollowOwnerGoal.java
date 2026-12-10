package com.miseru.callisto.automaton;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Keeps a converted humanoid near the player or Callisto that converted it.
 * It yields immediately whenever the automanikin has a combat target.
 */
public final class AutomanikinFollowOwnerGoal extends Goal {
    private final MobEntity mob;
    private LivingEntity owner;
    private int pathRefresh;

    public AutomanikinFollowOwnerGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    public boolean canStart() {
        if (mob.getTarget() != null && mob.getTarget().isAlive()) return false;
        owner = findOwner();
        return owner != null && owner.isAlive() && mob.squaredDistanceTo(owner) > 64.0D;
    }

    @Override
    public boolean shouldContinue() {
        if (mob.getTarget() != null && mob.getTarget().isAlive()) return false;
        owner = findOwner();
        return owner != null && owner.isAlive() && mob.squaredDistanceTo(owner) > 16.0D;
    }

    @Override
    public void start() {
        pathRefresh = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        owner = null;
    }

    @Override
    public void tick() {
        if (owner == null || !owner.isAlive()) return;
        if (--pathRefresh <= 0) {
            pathRefresh = 10;
            mob.getNavigation().startMovingTo(owner, 1.0D);
        }
    }

    private LivingEntity findOwner() {
        if (!(mob.getWorld() instanceof ServerWorld world)) return null;
        for (String tag : mob.getCommandTags()) {
            String prefix = tag.startsWith(AutomanikinManager.OWNER_PREFIX)
                    ? AutomanikinManager.OWNER_PREFIX
                    : tag.startsWith(AutomanikinManager.LEGACY_OWNER_PREFIX)
                    ? AutomanikinManager.LEGACY_OWNER_PREFIX : null;
            if (prefix == null) continue;
            try {
                UUID uuid = UUID.fromString(tag.substring(prefix.length()));
                if (world.getEntity(uuid) instanceof LivingEntity living) return living;
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }
}
