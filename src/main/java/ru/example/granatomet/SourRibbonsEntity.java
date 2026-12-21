package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.Optional;
import java.util.UUID;

public class SourRibbonsEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SourRibbonsEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> VICTIM = SynchedEntityData.defineId(SourRibbonsEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> VICTIM_ENTITY_ID = SynchedEntityData.defineId(SourRibbonsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LATCHED = SynchedEntityData.defineId(SourRibbonsEntity.class, EntityDataSerializers.BOOLEAN);
    private UUID hitboxId;
    private Vec3 anchor = Vec3.ZERO, previousVictimPos = Vec3.ZERO, victimVelocity = Vec3.ZERO, victimAcceleration = Vec3.ZERO;
    private int pullTicks;
    private int age, hitCooldown;
    private boolean released;

    public SourRibbonsEntity(EntityType<? extends SourRibbonsEntity> type, Level level) { super(type, level); noPhysics = true; }
    @Override protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty()); entityData.define(VICTIM, Optional.empty()); entityData.define(VICTIM_ENTITY_ID, -1); entityData.define(LATCHED, false);
    }
    public void setOwner(Player p) { entityData.set(OWNER, Optional.of(p.getUUID())); }
    public Player owner() { return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null); }
    public boolean isOwnedBy(Player p) { return entityData.get(OWNER).filter(p.getUUID()::equals).isPresent(); }
    public boolean isHoldingTarget() { return entityData.get(VICTIM).isPresent(); }
    public static SourRibbonsEntity findOwned(Level level, Player p) {
        return level.getEntitiesOfClass(SourRibbonsEntity.class, p.getBoundingBox().inflate(32),
                e -> e.isAlive() && e.isOwnedBy(p)).stream().findFirst().orElse(null);
    }
    public LivingEntity victim() {
        UUID id = entityData.get(VICTIM).orElse(null);
        Entity e = level().isClientSide ? level().getEntity(entityData.get(VICTIM_ENTITY_ID)) : (id == null ? null : ((ServerLevel) level()).getEntity(id));
        return e instanceof LivingEntity l ? l : null;
    }
    private void catchTarget(LivingEntity target) {
        entityData.set(VICTIM, Optional.of(target.getUUID())); entityData.set(VICTIM_ENTITY_ID, target.getId());
        previousVictimPos = target.position();
        victimVelocity = target.getDeltaMovement();
        victimAcceleration = Vec3.ZERO;
        pullTicks = 0;
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        SourRibbonsHitbox box = new SourRibbonsHitbox(GranatometMod.SOUR_RIBBONS_HITBOX.get(), level());
        box.setOwner(owner()); box.setTentacle(this); box.setPos(position());
        level().addFreshEntity(box); hitboxId = box.getUUID();
    }
    public void releaseWithVelocity() {
        if (released) return;
        released = true;
        Player p = owner(); if (p != null) p.setNoGravity(false);
        LivingEntity target = victim();
        if (target != null && target.isAlive()) {
            target.setDeltaMovement(victimVelocity);
            target.hasImpulse = true;
            target.hurtMarked = true;
        }
        entityData.set(VICTIM, Optional.empty()); entityData.set(VICTIM_ENTITY_ID, -1);
        removeHitbox();
        discard();
    }
    public void pullPlayerToAnchor() {
        Player p = owner();
        if (p == null || !entityData.get(LATCHED)) return;
        Vec3 pull = anchor.subtract(p.getEyePosition());
        p.setNoGravity(false);
        p.setDeltaMovement(pull.normalize().scale(Math.min(1.35D, pull.length() * 0.22D)));
        p.hasImpulse = true; p.fallDistance = 0;
        releaseWithVelocity();
    }
    public void pullTarget() {
        LivingEntity target = victim();
        Player p = owner();
        if (target == null || p == null) return;
        Vec3 pull = p.getEyePosition().subtract(target.position());
        Vec3 pullVelocity = pull.lengthSqr() < 1.0E-5D ? Vec3.ZERO : pull.normalize().scale(Math.min(1.05D, 0.28D + pull.length() * 0.12D));
        target.setDeltaMovement(pullVelocity);
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        target.hurtMarked = true;
        entityData.set(VICTIM, Optional.empty()); entityData.set(VICTIM_ENTITY_ID, -1);
        removeHitbox();
        discard();
    }
    public void damageWeakPoint(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (hitboxId == null || !(level() instanceof ServerLevel server)) return;
        Entity box = server.getEntity(hitboxId);
        if (box instanceof SourRibbonsHitbox hitbox) hitbox.hurt(source, amount);
    }
    private void removeHitbox() {
        if (hitboxId != null && level() instanceof ServerLevel s) {
            Entity box = s.getEntity(hitboxId); if (box != null) box.discard();
        }
    }

    @Override public void tick() {
        super.tick(); age++;
        if (level().isClientSide) return;
        Player p = owner();
        if (p == null || !p.isAlive()) { releaseWithVelocity(); return; }
        if (hitCooldown > 0) hitCooldown--;
        LivingEntity target = victim();
        if (target != null) {
            if (!p.isUsingItem() || !(p.getUseItem().getItem() instanceof SourRibbonsItem)) { releaseWithVelocity(); return; }
            Vec3 old = target.position();
            Vec3 desired = p.getEyePosition().add(p.getLookAngle().normalize().scale(4.5D));
            Vec3 error = desired.subtract(old);
            // Spring-damper control: accelerate toward the cursor instead of teleporting the victim.
            Vec3 desiredVelocity = error.scale(0.34D).subtract(victimVelocity.scale(0.42D));
            double accelerationLimit = 0.42D;
            if (desiredVelocity.length() > accelerationLimit) desiredVelocity = desiredVelocity.normalize().scale(accelerationLimit);
            victimAcceleration = desiredVelocity;
            Vec3 nextVelocity = victimVelocity.add(victimAcceleration);
            double maxSpeed = 1.65D;
            if (nextVelocity.length() > maxSpeed) nextVelocity = nextVelocity.normalize().scale(maxSpeed);

            // Move through Minecraft's collision solver so the victim cannot tunnel through blocks.
            target.setDeltaMovement(nextVelocity);
            target.move(MoverType.SELF, nextVelocity);
            Vec3 actualMovement = target.position().subtract(old);
            boolean hitBlock = actualMovement.distanceToSqr(nextVelocity) > 0.0025D;
            victimVelocity = actualMovement;
            if (hitBlock) {
                double impactSpeed = nextVelocity.length();
                if (hitCooldown == 0 && impactSpeed > 0.20D) {
                    MagicDamage.hurt(target, level(), p, this, (float)Math.min(6.0D, impactSpeed * 4.0D));
                    hitCooldown = 5;
                }
                // Remove the component directed into the wall, retain tangential motion.
                Vec3 slide = new Vec3(
                        Math.abs(actualMovement.x - nextVelocity.x) > 0.04D ? 0.0D : nextVelocity.x,
                        Math.abs(actualMovement.y - nextVelocity.y) > 0.04D ? 0.0D : nextVelocity.y,
                        Math.abs(actualMovement.z - nextVelocity.z) > 0.04D ? 0.0D : nextVelocity.z);
                victimVelocity = slide.scale(0.72D);
            }
            target.hurtMarked = true;
            setPos(target.getX(), target.getY() + target.getBbHeight()*0.5D, target.getZ());
            if (hitboxId != null && level() instanceof ServerLevel server) {
                Entity box = server.getEntity(hitboxId);
                if (box != null) box.setPos(getX(), getY(), getZ());
            }
            previousVictimPos = old;
            return;
        }
        Vec3 velocity = getDeltaMovement();
        if (entityData.get(LATCHED)) {
            Vec3 delta = anchor.subtract(p.getEyePosition());
            if (delta.length() > 12.5D || !p.isUsingItem()) { releaseWithVelocity(); return; }
            p.setNoGravity(true);
            Vec3 pullVelocity = delta.lengthSqr() < 0.02D ? Vec3.ZERO : delta.normalize().scale(Math.min(0.62D, 0.16D + delta.length() * 0.10D));
            p.setDeltaMovement(pullVelocity);
            p.fallDistance = 0;
            setPos(anchor);
            return;
        }
        Vec3 next = position().add(velocity);
        if (position().distanceTo(p.getEyePosition()) > 12.0D) { releaseWithVelocity(); return; }
        BlockHitResult block = level().clip(new net.minecraft.world.level.ClipContext(position(), next,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (block.getType() == HitResult.Type.BLOCK) {
            anchor = block.getLocation(); entityData.set(LATCHED, true); p.setNoGravity(true); setPos(anchor); setDeltaMovement(Vec3.ZERO); return;
        }
        LivingEntity hit = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(velocity).inflate(0.35D),
                e -> e != p && e.isAlive() && e.getBoundingBox().inflate(0.2D).intersects(getBoundingBox().move(velocity)))
                .stream().findFirst().orElse(null);
        if (hit != null) { catchTarget(hit); return; }
        setPos(next.x, next.y, next.z);
        setDeltaMovement(velocity.scale(0.985D));
    }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        entityData.get(OWNER).ifPresent(id -> t.putUUID("Owner", id));
        entityData.get(VICTIM).ifPresent(id -> t.putUUID("Victim", id));
        t.putBoolean("Latched", entityData.get(LATCHED));
        t.putDouble("AnchorX", anchor.x); t.putDouble("AnchorY", anchor.y); t.putDouble("AnchorZ", anchor.z);
        t.putInt("Age", age);
        if (hitboxId != null) t.putUUID("Hitbox", hitboxId);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if (t.hasUUID("Owner")) entityData.set(OWNER, Optional.of(t.getUUID("Owner")));
        if (t.hasUUID("Victim")) entityData.set(VICTIM, Optional.of(t.getUUID("Victim")));
        entityData.set(LATCHED, t.getBoolean("Latched"));
        anchor = new Vec3(t.getDouble("AnchorX"), t.getDouble("AnchorY"), t.getDouble("AnchorZ"));
        age = t.getInt("Age"); if (t.hasUUID("Hitbox")) hitboxId = t.getUUID("Hitbox");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}