package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

public class FinskiyBulletEntity extends Entity {
    private static final EntityDataAccessor<Boolean> SMALL = SynchedEntityData.defineId(FinskiyBulletEntity.class, EntityDataSerializers.BOOLEAN);
    private UUID ownerId;
    private boolean small;
    private double damageScale = 1.0D;
    private double travelled;
    private int delay;
    public FinskiyBulletEntity(EntityType<? extends FinskiyBulletEntity> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }
    public void setOwner(LivingEntity owner) { ownerId = owner.getUUID(); }
    public void setSmall(boolean value) { small = value; entityData.set(SMALL, value); refreshDimensions(); }
    public boolean isSmall() { return entityData.get(SMALL); }
    public void setDamageScale(double value) { damageScale = value; }
    public void setDelay(int value) { delay = value; }
    private LivingEntity owner() { if (ownerId == null || !(level() instanceof net.minecraft.server.level.ServerLevel server)) return null; Entity e = server.getEntity(ownerId); return e instanceof LivingEntity l ? l : null; }
    @Override public void tick() {
        super.tick();
        if (delay > 0) { delay--; return; }
        if (level().isClientSide) return;
        if (small) tickSmall(); else tickMain();
    }
    private void tickMain() {
        Vec3 start = position(); Vec3 motion = getDeltaMovement(); Vec3 end = start.add(motion);
        BlockHitResult block = level().clip(new net.minecraft.world.level.ClipContext(start, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        Vec3 stop = block.getType() == HitResult.Type.BLOCK ? block.getLocation() : end;
        AABB search = getBoundingBox().expandTowards(motion).inflate(0.35D);
        Entity hit = level().getEntitiesOfClass(Entity.class, search,
                        e -> e.isAlive() && e != owner() && e != this)
                .stream().filter(e -> e.getBoundingBox().inflate(0.15D).clip(start, stop).isPresent())
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(start))).orElse(null);
        if (hit != null) {
            Vec3 hitPoint = hit.getBoundingBox().getCenter();
            double damage = (10.0D + (travelled + start.distanceTo(hitPoint)) * 0.8D) * damageScale;
            LivingEntity shooter = owner();
            double actualDamage = 0.0D;
            if (shooter != null) {
                if (hit instanceof LivingEntity living) {
                    double before = living.getHealth() + living.getAbsorptionAmount();
                    living.hurt(level().damageSources().indirectMagic(this, shooter), (float)damage);
                    double after = living.getHealth() + living.getAbsorptionAmount();
                    actualDamage = Math.max(0.0D, before - after);
                } else if (hit.hurt(level().damageSources().indirectMagic(this, shooter), (float)damage)) {
                    actualDamage = damage;
                }
            }
            spawnSmallBullets(hitPoint, actualDamage / 5.0D);
            discard(); return;
        }
        double moved = start.distanceTo(stop); travelled += moved; setPos(stop);
        if (block.getType() == HitResult.Type.BLOCK) { discard(); return; }
    }
    private void spawnSmallBullets(Vec3 point, double damage) {
        for (int i = 0; i < 10; i++) {
            FinskiyBulletEntity child = new FinskiyBulletEntity(GranatometMod.FINSKIY_BULLET.get(), level());
            if (owner() != null) child.setOwner(owner()); child.setSmall(true); child.setDamageScale(damage);
            double x = random.nextDouble() * 2.0D - 1.0D;
            double y = random.nextDouble() * 2.0D - 1.0D;
            double z = random.nextDouble() * 2.0D - 1.0D;
            Vec3 offset = new Vec3(x, y, z);
            if (offset.lengthSqr() < 1.0E-5D) offset = new Vec3(1,0,0);
            offset = offset.normalize().scale(5.0D);
            Vec3 origin = point.add(offset); child.setPos(origin);
            LivingEntity target = nearestTarget(origin);
            child.setDeltaMovement(target == null ? new Vec3(0,0.12,0) : target.getBoundingBox().getCenter().subtract(origin).normalize().scale(0.35D));
            level().addFreshEntity(child);
        }
    }
    private LivingEntity nearestTarget(Vec3 from) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(32), e -> e.isAlive() && e != owner() && (e instanceof Enemy || e instanceof Player))
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }
    private void tickSmall() {
        LivingEntity target = nearestTarget(position());
        if (target == null) { discard(); return; }
        Vec3 motion = getDeltaMovement(); Vec3 desired = target.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.35D);
        Vec3 next = motion.scale(0.75D).add(desired.scale(0.25D)).normalize().scale(0.35D);
        setDeltaMovement(next);
        Vec3 start = position(), end = start.add(next);
        LivingEntity hit = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(next).inflate(0.3D), e -> e == target && e.isAlive()).stream().findFirst().orElse(null);
        setPos(end);
        if (hit != null && hit.distanceToSqr(this) < 1.0D) {
            LivingEntity owner = owner();
            if (owner != null) hit.hurt(level().damageSources().indirectMagic(this, owner), (float)damageScale);
            hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            discard();
        }
    }
    @Override public EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) { return EntityDimensions.scalable(isSmall() ? 0.11F : 0.22F, isSmall() ? 0.11F : 0.22F); }
    @Override protected void defineSynchedData() { entityData.define(SMALL, false); }
    @Override protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) { if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner"); small = tag.getBoolean("Small"); entityData.set(SMALL, small); damageScale = tag.getDouble("Damage"); travelled = tag.getDouble("Travelled"); delay = tag.getInt("Delay"); }
    @Override protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) { if (ownerId != null) tag.putUUID("Owner", ownerId); tag.putBoolean("Small", small); tag.putDouble("Damage", damageScale); tag.putDouble("Travelled", travelled); tag.putInt("Delay", delay); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
