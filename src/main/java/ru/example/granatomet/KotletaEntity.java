package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

public class KotletaEntity extends Entity {
    private UUID ownerId;
    private Vec3 target = Vec3.ZERO;
    private Vec3 rollDirection = new Vec3(0, 0, 1);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TX = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TY = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TZ = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RX = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RY = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RZ = SynchedEntityData.defineId(KotletaEntity.class, EntityDataSerializers.FLOAT);

    public KotletaEntity(EntityType<? extends KotletaEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void setOwner(LivingEntity owner) { this.ownerId = owner.getUUID(); }
    public void setTarget(Vec3 requested) {
        // Land on the nearest solid block below the requested X/Z, even when the aim point is in mid-air.
        double landingY = level().getMinBuildHeight();
        BlockPos scan = BlockPos.containing(requested.x, requested.y - 0.001D, requested.z);
        for (int y = scan.getY(); y >= level().getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(scan.getX(), y, scan.getZ());
            BlockState state = level().getBlockState(pos);
            if (!state.isAir() && !state.getCollisionShape(level(), pos).isEmpty()) {
                landingY = y + 1.0D;
                break;
            }
        }
        this.target = new Vec3(requested.x, landingY, requested.z);
        entityData.set(TX, (float)this.target.x); entityData.set(TY, (float)this.target.y); entityData.set(TZ, (float)this.target.z);
    }
    public void setRollDirection(Vec3 direction) {
        Vec3 flat = new Vec3(direction.x, 0, direction.z);
        this.rollDirection = flat.lengthSqr() < 1.0E-5 ? new Vec3(0,0,1) : flat.normalize();
        entityData.set(RX, (float)this.rollDirection.x); entityData.set(RY, (float)this.rollDirection.y); entityData.set(RZ, (float)this.rollDirection.z);
    }
    public float getVisualScale() { int phase = getPhase(), ticks = entityData.get(PHASE_TICKS); return phase == 0 ? Math.min(1.0F, ticks / 40.0F) : phase == 2 ? Math.max(0.0F, 1.0F - ticks / 100.0F) : 1.0F; }
    public int getPhase() { return entityData.get(PHASE); }
    private int getPhaseTicks() { return entityData.get(PHASE_TICKS); }
    private void setPhase(int value) { entityData.set(PHASE, value); }
    private void setPhaseTicks(int value) { entityData.set(PHASE_TICKS, value); }

    private LivingEntity owner() {
        if (ownerId == null || !(level() instanceof ServerLevel server)) return null;
        return (LivingEntity) server.getEntity(ownerId);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        int phase = getPhase();
        int phaseTicks = getPhaseTicks() + 1;
        setPhaseTicks(phaseTicks);
        if (phase == 0) {
            spawnAura();
            if (phaseTicks >= 40) { setPhase(1); setPhaseTicks(0); }
            return;
        }
        if (phase == 1) {
            spawnAura();
            igniteNearby();
            double dy = Math.min(1.5D, Math.max(0.0D, getY() - target.y));
            if (dy > 0.0D) {
                setPos(getX(), getY() - dy, getZ());
                carveAtCurrentPosition();
            }
            if (getY() <= target.y + 0.15D) {
                setPos(target.x, target.y, target.z);
                explode(6.0F, 100.0F);
                setPhase(2);
                setPhaseTicks(0);
                noPhysics = false;
                setNoGravity(false);
                setMaxUpStep(2.0F);
                setDeltaMovement(0.0D, 0.0D, 0.0D);
            }
            return;
        }
        if (phase == 2) {
            igniteNearby();
            Vec3 motion = getDeltaMovement();
            double vertical = onGround() ? 0.0D : Math.max(-0.65D, motion.y - 0.08D);
            setDeltaMovement(rollDirection.x * 0.12D, vertical, rollDirection.z * 0.12D);
            move(MoverType.SELF, getDeltaMovement());
            if (horizontalCollision && !verticalCollision) setDeltaMovement(rollDirection.x * 0.12D, vertical, rollDirection.z * 0.12D);
            if (phaseTicks % 25 == 0) explode(3.0F, 30.0F);
            if (phaseTicks >= 100) discard();
        }
    }



    private void igniteNearby() {
        if (!(level() instanceof ServerLevel server)) return;
        // Ignite hostile and other living entities within five blocks.
        AABB area = getBoundingBox().inflate(5.0D);
        for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && entity.distanceToSqr(this) <= 25.0D)) {
            living.setSecondsOnFire(5);
        }
        // Spread small patches of fire around the meatball without replacing solid blocks.
        if (tickCount % 4 != 0) return;
        BlockPos center = blockPosition();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx * dx + dz * dz > 25 || server.random.nextFloat() > 0.10F) continue;
                BlockPos ground = center.offset(dx, -1, dz);
                BlockPos firePos = ground.above();
                if (!server.getBlockState(firePos).isAir()) continue;
                if (!server.getBlockState(ground).isFaceSturdy(server, ground, net.minecraft.core.Direction.UP)) continue;
                BlockState fire = net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState();
                if (fire.canSurvive(server, firePos)) server.setBlock(firePos, fire, 3);
            }
        }
    }

    private void carveAtCurrentPosition() {
        if (!(level() instanceof ServerLevel server)) return;
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1,-1,-1), center.offset(1,1,1))) {
            BlockState state = server.getBlockState(pos);
            if (state.isAir()) continue;
            float hardness = state.getDestroySpeed(server, pos);
            if (hardness >= 0.0F && hardness <= 3.0F) server.destroyBlock(pos, true, owner());
        }
    }

    private void explode(float power, float bonusDamage) {
        if (!(level() instanceof ServerLevel)) return;
        LivingEntity owner = owner();
        level().explode(this, getX(), getY(), getZ(), power, Level.ExplosionInteraction.MOB);
        AABB area = getBoundingBox().inflate(4.0D);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && entity != owner && entity instanceof Enemy
                        && entity.distanceToSqr(getX(), getY(), getZ()) <= 16.0D)) {
            target.hurt(level().damageSources().explosion(this, owner), bonusDamage);
        }
    }

    private void spawnAura() {
        if (!(level() instanceof ServerLevel server)) return;
        // Persistent ground marker: a visible ring of fire at the exact landing point.
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0D * i / 32.0D;
            double ring = 1.75D;
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                    target.x + Math.cos(angle) * ring, target.y + 0.06D,
                    target.z + Math.sin(angle) * ring, 1, 0.015D, 0.015D, 0.015D, 0.002D);
        }
        for (int i = 0; i < 8; i++) {
            double angle = (tickCount * 0.22D) + Math.PI * 2.0D * i / 8.0D;
            double radius = 1.4D * Math.max(0.15D, getVisualScale());
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                    getX() + Math.cos(angle) * radius, getY() + 0.3D,
                    getZ() + Math.sin(angle) * radius, 1, 0, 0.02, 0, 0.005);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    getX() + Math.cos(angle) * radius * 0.7D, getY() + 0.6D,
                    getZ() + Math.sin(angle) * radius * 0.7D, 1, 0.08, 0.08, 0.08, 0.005);
        }
    }

    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override protected void defineSynchedData() { entityData.define(PHASE, 0); entityData.define(PHASE_TICKS, 0); entityData.define(TX, 0F); entityData.define(TY, 0F); entityData.define(TZ, 0F); entityData.define(RX, 0F); entityData.define(RY, 0F); entityData.define(RZ, 1F); }
    @Override public EntityDimensions getDimensions(Pose pose) { return EntityDimensions.scalable(2.5F, 2.5F); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        target = new Vec3(tag.getDouble("TargetX"), tag.getDouble("TargetY"), tag.getDouble("TargetZ"));
        rollDirection = new Vec3(tag.getDouble("RollX"), tag.getDouble("RollY"), tag.getDouble("RollZ"));
        setPhase(tag.getInt("Phase")); setPhaseTicks(tag.getInt("PhaseTicks"));
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("TargetX", target.x); tag.putDouble("TargetY", target.y); tag.putDouble("TargetZ", target.z);
        tag.putDouble("RollX", rollDirection.x); tag.putDouble("RollY", rollDirection.y); tag.putDouble("RollZ", rollDirection.z);
        tag.putInt("Phase", getPhase()); tag.putInt("PhaseTicks", getPhaseTicks());
        if (ownerId != null) tag.putUUID("Owner", ownerId);
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
