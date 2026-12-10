package com.miseru.callisto.automaton;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Hand;

import java.util.EnumSet;

/**
 * Lightweight melee controller for converted passive humanoids such as villagers.
 * Hostile mobs keep their original vanilla attack goals (bows, melee, spells, etc.).
 */
public final class AutomanikinMeleeGoal extends Goal {
    private final MobEntity mob;
    private int attackCooldown;
    private int pathRefresh;

    public AutomanikinMeleeGoal(MobEntity mob) {
        this.mob = mob;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean shouldContinue() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.squaredDistanceTo(target) < 400.0D;
    }

    @Override
    public void start() {
        this.attackCooldown = 0;
        this.pathRefresh = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            mob.getNavigation().stop();
            return;
        }

        mob.getLookControl().lookAt(target, 30.0F, 30.0F);
        double distanceSq = mob.squaredDistanceTo(target);

        if (distanceSq > 3.1D) {
            if (--pathRefresh <= 0) {
                pathRefresh = 5;
                mob.getNavigation().startMovingTo(target, 1.12D);
            }
        } else {
            mob.getNavigation().stop();
            if (attackCooldown > 0) attackCooldown--;
            if (attackCooldown <= 0) {
                mob.swingHand(Hand.MAIN_HAND);
                target.damage(mob.getDamageSources().mobAttack(mob), 4.0F);
                attackCooldown = 22;
            }
        }
    }
}
