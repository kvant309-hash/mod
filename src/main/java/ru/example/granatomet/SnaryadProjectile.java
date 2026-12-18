package ru.example.granatomet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SnaryadProjectile extends ThrowableItemProjectile {
    private static final float VANILLA_EXPLOSION_POWER = 3.0F;
    // The bonus-damage zone is a 3x3x3 cube centered on the impact point.
    private static final double BONUS_HALF_SIZE = 1.5D;
    private static final double FARTHEST_CUBE_DISTANCE = Math.sqrt(3.0D) * BONUS_HALF_SIZE;
    private static final float BONUS_MAX_DAMAGE = 300.0F;

    private static final EntityDataAccessor<Integer> LAUNCH_DELAY =
            SynchedEntityData.defineId(SnaryadProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LAUNCH_SPEED =
            SynchedEntityData.defineId(SnaryadProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> HOMING =
            SynchedEntityData.defineId(SnaryadProjectile.class, EntityDataSerializers.BOOLEAN);
    private float effectiveness = 1.0F;
    private float launchSpeed = 1.5F;
    private boolean homing = false;

    public SnaryadProjectile(EntityType<? extends SnaryadProjectile> type, Level level) {
        super(type, level);
    }

    public SnaryadProjectile(Level level, LivingEntity owner) {
        this(level, owner, 1.0F, 0, 1.5F, false);
    }

    public SnaryadProjectile(Level level, LivingEntity owner, float effectiveness, int launchDelay, float launchSpeed, boolean homing) {
        super(GranatometMod.SNARYAD_PROJECTILE.get(), owner, level);
        this.effectiveness = effectiveness;
        this.launchSpeed = launchSpeed;
        this.homing = homing;
        this.entityData.set(LAUNCH_DELAY, launchDelay);
        this.entityData.set(LAUNCH_SPEED, launchSpeed);
        this.entityData.set(HOMING, homing);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LAUNCH_DELAY, 0);
        this.entityData.define(LAUNCH_SPEED, 1.5F);
        this.entityData.define(HOMING, false);
    }

    @Override
    public void tick() {
        // The delay is synchronized so the client sees each enchanted shot leave in sequence.
        this.launchSpeed = this.entityData.get(LAUNCH_SPEED);
        this.homing = this.entityData.get(HOMING);
        int delay = this.entityData.get(LAUNCH_DELAY);
        if (delay > 0) {
            int remaining = delay - 1;
            this.entityData.set(LAUNCH_DELAY, remaining);
            if (remaining == 0) {
                // Re-sample both the launch position and aim at the actual launch
                // moment, not when the trigger was first pressed.
                Entity owner = getOwner();
                if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
                    setPos(livingOwner.getX(), livingOwner.getEyeY() - 0.1D, livingOwner.getZ());
                    shootFromRotation(livingOwner, livingOwner.getXRot(), livingOwner.getYRot(),
                            0.0F, launchSpeed, 1.0F);
                }
            }
            return;
        }
        super.tick();
        if (homing && !level().isClientSide) steerTowardNearestEnemy();
    }

    private void steerTowardNearestEnemy() {
        AABB search = getBoundingBox().inflate(10.0D);
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, search,
                entity -> entity.isAlive() && entity != getOwner() && entity instanceof Enemy)
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) return;
        Vec3 current = getDeltaMovement();
        double speed = Math.max(3.0D, current.length());
        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(position());
        if (toTarget.lengthSqr() < 1.0E-6D || current.lengthSqr() < 1.0E-6D) return;

        // Smooth homing: rotate the existing velocity by at most 7 degrees per tick.
        // Never teleport or snap the projectile to its target.
        Vec3 from = current.normalize();
        Vec3 to = toTarget.normalize();
        double dot = Math.max(-1.0D, Math.min(1.0D, from.dot(to)));
        double angle = Math.acos(dot);
        double maxTurn = Math.toRadians(7.0D);
        double blend = angle < 1.0E-5D ? 1.0D : Math.min(1.0D, maxTurn / angle);
        Vec3 steered = from.scale(1.0D - blend).add(to.scale(blend));
        if (steered.lengthSqr() > 1.0E-6D) setDeltaMovement(steered.normalize().scale(speed));
    }

    @Override
    protected Item getDefaultItem() {
        return GranatometMod.SNARYAD.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            explodeAt(position());
            discard();
        }
    }

    private void explodeAt(Vec3 center) {
        // Keep the real vanilla/Forge explosion pipeline. NONE prevents block damage.
        float explosionPower = VANILLA_EXPLOSION_POWER * effectiveness;
        level().explode(this, center.x, center.y, center.z,
                explosionPower, Level.ExplosionInteraction.NONE);

        // Invisible bonus damage only: no second explosion, particles or sound.
        // The affected volume is a 3x3x3 cube. Damage is 300 HP at its center
        // and falls linearly to 150 HP at the farthest cube corners.
        AABB area = new AABB(
                center.x - BONUS_HALF_SIZE, center.y - BONUS_HALF_SIZE, center.z - BONUS_HALF_SIZE,
                center.x + BONUS_HALF_SIZE, center.y + BONUS_HALF_SIZE, center.z + BONUS_HALF_SIZE
        );
        Entity owner = getOwner();
        float maximumDamage = BONUS_MAX_DAMAGE * effectiveness;

        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && entity != owner)) {
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            double distance = targetCenter.distanceTo(center);
            // Linear falloff: 100% in the center, 50% at the farthest point of the cube.
            double falloff = 1.0D - 0.5D * Math.min(distance / FARTHEST_CUBE_DISTANCE, 1.0D);
            float damage = (float) (maximumDamage * falloff);
            target.hurt(level().damageSources().explosion(this, owner), damage);
        }
    }
}
