package ru.example.granatomet;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Makes Guzlik defend the player who created him. */
public class GuzlikTargetGoal extends Goal {
    private final WitherSkeleton guzlik;
    private final UUID ownerId;
    private Player owner;
    private Mob candidate;
    private int scanCooldown;

    public GuzlikTargetGoal(WitherSkeleton guzlik, UUID ownerId) {
        this.guzlik = guzlik;
        this.ownerId = ownerId;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        owner = guzlik.level().getPlayerByUUID(ownerId);
        if (owner == null || !owner.isAlive()) return false;
        candidate = findEnemy();
        return candidate != null;
    }

    @Override
    public boolean canContinueToUse() {
        return owner != null && owner.isAlive() && candidate != null && candidate.isAlive()
                && guzlik.getTarget() == candidate && guzlik.distanceToSqr(candidate) <= 24.0D * 24.0D;
    }

    @Override
    public void start() {
        guzlik.setTarget(candidate);
    }

    @Override
    public void tick() {
        if (--scanCooldown <= 0) {
            scanCooldown = 10;
            if (candidate == null || !candidate.isAlive()
                    || guzlik.distanceToSqr(candidate) > 24.0D * 24.0D) {
                candidate = findEnemy();
            }
            if (candidate != null) guzlik.setTarget(candidate);
        }
    }

    @Override
    public void stop() {
        guzlik.setTarget(null);
        candidate = null;
        owner = null;
    }

    private Mob findEnemy() {
        AABB area = guzlik.getBoundingBox().inflate(24.0D);
        return guzlik.level().getEntitiesOfClass(Mob.class, area,
                mob -> mob != guzlik && mob instanceof Monster && mob.isAlive()
                        && !mob.isAlliedTo(guzlik)
                        && !(mob instanceof WitherSkeleton)
                        && (mob.getTarget() == owner || mob.getTarget() == guzlik
                            || mob.distanceToSqr(owner) <= 16.0D * 16.0D))
                .stream()
                .min((a, b) -> Double.compare(guzlik.distanceToSqr(a), guzlik.distanceToSqr(b)))
                .orElse(null);
    }
}
