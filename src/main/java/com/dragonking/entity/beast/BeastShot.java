package com.dragonking.entity.beast;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

final class BeastShot {
    @FunctionalInterface
    interface Trail {
        void draw(ServerLevel level, Vec3 from, Vec3 to, Vec3 direction);
    }

    private final SpiritBeastEntity owner;
    private final Vec3 direction;
    private final double speed;
    private final Trail trail;
    private final Consumer<LivingEntity> onHit;
    private Vec3 position;
    private double remaining;

    BeastShot(SpiritBeastEntity owner, LivingEntity target, double speed, double range, Trail trail,
              Consumer<LivingEntity> onHit) {
        this.owner = owner;
        this.speed = speed;
        this.trail = trail;
        this.onHit = onHit;
        position = owner.getEyePosition();
        direction = target.position().add(0, target.getBbHeight() * .55, 0).subtract(position).normalize();
        remaining = range;
    }

    boolean tick(ServerLevel level) {
        double step = Math.min(speed, remaining);
        var block = level.clip(new ClipContext(position, position.add(direction.scale(step)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 end = block.getLocation();
        LivingEntity closest = null;
        Vec3 impact = end;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(position, end).inflate(.25),
                entity -> entity.isAlive() && !(entity instanceof SpiritBeastEntity)
                    && owner.canAttack(entity) && !owner.isAlliedTo(entity))) {
            AABB box = victim.getBoundingBox().inflate(.15);
            Vec3 hit = box.contains(position) ? position : box.clip(position, end).orElse(null);
            if (hit != null && (closest == null || position.distanceToSqr(hit) < position.distanceToSqr(impact))) {
                closest = victim;
                impact = hit;
            }
        }
        trail.draw(level, position, impact, direction);
        if (closest != null) {
            onHit.accept(closest);
            return true;
        }
        position = end;
        remaining -= step;
        return block.getType() != HitResult.Type.MISS || remaining <= 0;
    }
}
