package com.dragonking.entity.beast;

import com.dragonking.ModEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

final class AerialPursuitGoal extends Goal {
    private final SpiritBeastEntity beast;
    private final boolean circles;
    private int pursuitTicks;
    private int biteCooldown;

    AerialPursuitGoal(SpiritBeastEntity beast, boolean circles) {
        this.beast = beast;
        this.circles = circles;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = beast.getTarget();
        return target != null && beast.canAttack(target) && !ModEffects.restrained(beast);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        pursuitTicks = 0;
    }

    @Override
    public void stop() {
        beast.getNavigation().stop();
        beast.setNoGravity(false);
    }

    @Override
    public void tick() {
        LivingEntity target = beast.getTarget();
        if (target == null) return;
        pursuitTicks++;
        if (biteCooldown > 0) biteCooldown--;
        Vec3 aim = target.position().add(0, target.getBbHeight() * .48, 0);
        boolean circling = circles && pursuitTicks % 52 < 22 && beast.distanceToSqr(target) < 144;
        if (circling) {
            double angle = Math.atan2(beast.getZ() - target.getZ(), beast.getX() - target.getX()) + .75;
            aim = aim.add(Math.cos(angle) * 4, 3, Math.sin(angle) * 4);
        }
        beast.getLookControl().setLookAt(target, 25, 30);
        if (beast.hasLineOfSight(target) && beast.level().clip(new ClipContext(beast.position(), aim,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, beast)).getType() == HitResult.Type.MISS) {
            beast.getNavigation().stop();
            beast.getMoveControl().setWantedPosition(aim.x, aim.y, aim.z, circling ? 1 : 1.28);
        } else if (pursuitTicks % 8 == 1) {
            beast.getNavigation().moveTo(target, 1.12);
        }
        if (biteCooldown == 0 && !circling && beast.getBoundingBox().inflate(.55)
                .intersects(target.getBoundingBox()) && beast.hasLineOfSight(target)) {
            biteCooldown = 20;
            beast.swing(InteractionHand.MAIN_HAND);
            beast.doHurtTarget(target);
        }
    }
}
