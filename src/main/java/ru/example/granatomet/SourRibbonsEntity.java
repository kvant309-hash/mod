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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
    private static final EntityDataAccessor<Float> ROPE_LENGTH = SynchedEntityData.defineId(SourRibbonsEntity.class, EntityDataSerializers.FLOAT);
    private UUID hitboxId;
    private Vec3 anchor = Vec3.ZERO;
    private Vec3 victimVelocity = Vec3.ZERO;
    private double victimRopeLength = 12.0D;
    private int age, hitCooldown, victimImpactCooldown;
    private boolean released, wasBlockColliding;

    public SourRibbonsEntity(EntityType<? extends SourRibbonsEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
        entityData.define(VICTIM, Optional.empty());
        entityData.define(VICTIM_ENTITY_ID, -1);
        entityData.define(LATCHED, false);
        entityData.define(ROPE_LENGTH, 12.0F);
    }

    public void setOwner(Player player) { entityData.set(OWNER, Optional.of(player.getUUID())); }
    public Player owner() { return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null); }
    public boolean isOwnedBy(Player player) { return entityData.get(OWNER).filter(player.getUUID()::equals).isPresent(); }
    public boolean isHoldingTarget() { return entityData.get(VICTIM).isPresent(); }
    public boolean isLatched() { return entityData.get(LATCHED); }
    public double ropeLength() { return isHoldingTarget() ? entityData.get(ROPE_LENGTH) : 12.0D; }

    public static SourRibbonsEntity findOwned(Level level, Player player) {
        return level.getEntitiesOfClass(SourRibbonsEntity.class, player.getBoundingBox().inflate(32),
                entity -> entity.isAlive() && entity.isOwnedBy(player)).stream().findFirst().orElse(null);
    }

    public LivingEntity victim() {
        Entity entity = level().isClientSide
                ? level().getEntity(entityData.get(VICTIM_ENTITY_ID))
                : entityData.get(VICTIM).map(id -> ((ServerLevel) level()).getEntity(id)).orElse(null);
        return entity instanceof LivingEntity living ? living : null;
    }

    private void catchTarget(LivingEntity target) {
        entityData.set(VICTIM, Optional.of(target.getUUID()));
        entityData.set(VICTIM_ENTITY_ID, target.getId());
        victimVelocity = target.getDeltaMovement();
        Player player = owner();
        victimRopeLength = player == null ? 12.0D : Math.max(2.0D, Math.min(12.0D, player.getEyePosition().distanceTo(target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D))));
        entityData.set(ROPE_LENGTH, (float) victimRopeLength);
        target.setNoGravity(false);
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        SourRibbonsHitbox hitbox = new SourRibbonsHitbox(GranatometMod.SOUR_RIBBONS_HITBOX.get(), level());
        hitbox.setOwner(owner());
        hitbox.setTentacle(this);
        double side = target.getBbWidth() * 0.5D + 0.35D;
        hitbox.setPos(target.getX() + side, target.getY() + target.getBbHeight() * 0.55D, target.getZ());
        level().addFreshEntity(hitbox);
        hitboxId = hitbox.getUUID();
        if (target instanceof Mob mob) mob.setTarget(hitbox);
    }

    public void releaseWithVelocity() {
        if (released) return;
        released = true;
        Player player = owner();
        if (player != null) player.setNoGravity(false);
        LivingEntity target = victim();
        if (target != null && target.isAlive()) {
            // The target was never frozen: keep its actual current velocity, including
            // knockback received since the last tentacle tick.
            target.setNoGravity(false);
            target.hasImpulse = true;
            target.hurtMarked = true;
        }
        entityData.set(VICTIM, Optional.empty());
        entityData.set(VICTIM_ENTITY_ID, -1);
        removeHitbox();
        discard();
    }

    public void pullPlayerToAnchor() {
        Player player = owner();
        if (player == null || !isLatched()) return;
        Vec3 pull = anchor.subtract(player.getEyePosition());
        player.setNoGravity(false);
        if (pull.lengthSqr() > 1.0E-5D) {
            Vec3 direction = pull.normalize();
            Vec3 velocity = player.getDeltaMovement();
            double towardSpeed = velocity.dot(direction);
            // Preserve tangential momentum, but make sure the pull actually reverses
            // an outward drift instead of merely slowing it down.
            double impulse = Math.max(0.42D, 0.42D - towardSpeed);
            player.setDeltaMovement(velocity.add(direction.scale(impulse)));
            player.hasImpulse = true;
        }
        player.fallDistance = 0;
        releaseWithVelocity();
    }

    public void pullTarget() {
        LivingEntity target = victim();
        Player player = owner();
        if (target == null || player == null) return;
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 pull = player.getEyePosition().subtract(targetCenter);
        target.setNoGravity(false);
        if (pull.lengthSqr() > 1.0E-5D) {
            Vec3 direction = pull.normalize();
            Vec3 velocity = target.getDeltaMovement();
            double towardSpeed = velocity.dot(direction);
            // Apply the usual pull impulse and compensate enough to turn a target
            // that is still moving away, without deleting its tangential velocity.
            double impulse = Math.max(0.42D, 0.42D - towardSpeed);
            target.setDeltaMovement(velocity.add(direction.scale(impulse)));
        }
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        target.hasImpulse = true;
        target.hurtMarked = true;
        entityData.set(VICTIM, Optional.empty());
        entityData.set(VICTIM_ENTITY_ID, -1);
        removeHitbox();
        discard();
    }

    public void damageWeakPoint(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (hitboxId == null || !(level() instanceof ServerLevel server)) return;
        Entity entity = server.getEntity(hitboxId);
        if (entity instanceof SourRibbonsHitbox hitbox) hitbox.hurt(source, amount);
    }

    private void removeHitbox() {
        if (hitboxId != null && level() instanceof ServerLevel server) {
            Entity hitbox = server.getEntity(hitboxId);
            if (hitbox != null) hitbox.discard();
        }
    }

    private void tickCapturedTarget(Player player, LivingEntity target) {
        if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof SourRibbonsItem)) {
            releaseWithVelocity();
            return;
        }
        // Resolve a hard collision using the velocity retained from the previous movement tick.
        if (victimImpactCooldown > 0) victimImpactCooldown--;
        if (victimImpactCooldown == 0 && (target.horizontalCollision || target.verticalCollision)) {
            Vec3 incoming = victimVelocity;
            Vec3 afterCollision = target.getDeltaMovement();

            // Detect only axes whose movement was actually clipped. A side scrape must
            // not reverse the mob's untouched tangent velocity.
            double impactX = target.horizontalCollision
                    && Math.abs(incoming.x) > 0.05D
                    && Math.abs(incoming.x - afterCollision.x) > 0.05D ? incoming.x : 0.0D;
            double impactY = target.verticalCollision
                    && Math.abs(incoming.y) > 0.05D
                    && Math.abs(incoming.y - afterCollision.y) > 0.05D ? incoming.y : 0.0D;
            double impactZ = target.horizontalCollision
                    && Math.abs(incoming.z) > 0.05D
                    && Math.abs(incoming.z - afterCollision.z) > 0.05D ? incoming.z : 0.0D;
            double impactSpeed = Math.sqrt(impactX * impactX + impactY * impactY + impactZ * impactZ);

            if (impactSpeed > 0.35D) {
                float impactDamage = (float) Math.min(12.0D, 2.0D + impactSpeed * 7.0D);
                target.hurt(level().damageSources().flyIntoWall(), impactDamage);

                Vec3 rebound = afterCollision;
                if (impactX != 0.0D) rebound = new Vec3(-impactX * 0.55D, rebound.y, rebound.z);
                if (impactZ != 0.0D) rebound = new Vec3(rebound.x, rebound.y, -impactZ * 0.55D);
                if (impactY != 0.0D) {
                    // Floor impacts bounce upward; ceiling impacts rebound downward.
                    double verticalBounce = impactY < 0.0D
                            ? Math.abs(impactY) * 0.35D
                            : -Math.abs(impactY) * 0.25D;
                    rebound = new Vec3(rebound.x, verticalBounce, rebound.z);
                }
                target.setDeltaMovement(rebound);
                target.hasImpulse = true;
                target.hurtMarked = true;
                victimImpactCooldown = 10;
            }
        }
        // Keep normal entity physics: the target can fall, move and retain momentum.
        target.setNoGravity(false);
        Vec3 tetherPoint = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 fromPlayer = tetherPoint.subtract(player.getEyePosition());
        double distance = fromPlayer.length();
        if (distance > victimRopeLength && distance > 1.0E-6D) {
            Vec3 radial = fromPlayer.scale(1.0D / distance);
            Vec3 velocity = target.getDeltaMovement();
            // The rope constrains relative radial motion, not the target's velocity in
            // isolation. When the player runs or swings away, the taut rope transfers
            // that radial momentum to the captured target just like a physical tether.
            Vec3 relativeVelocity = velocity.subtract(player.getDeltaMovement());
            double outward = relativeVelocity.dot(radial);
            if (outward > 0.0D) target.setDeltaMovement(velocity.subtract(radial.scale(outward)));

            Vec3 corrected = player.getEyePosition().add(radial.scale(victimRopeLength))
                    .subtract(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            // Move through collision resolution instead of teleporting through terrain.
            // A fast correction can itself drive the target into a wall, so measure the
            // blocked part of that movement and resolve it as a physical impact too.
            Vec3 beforeCorrection = target.position();
            Vec3 requestedCorrection = corrected.subtract(beforeCorrection);
            target.move(MoverType.SELF, requestedCorrection);
            Vec3 actualCorrection = target.position().subtract(beforeCorrection);
            Vec3 blockedCorrection = requestedCorrection.subtract(actualCorrection);
            double correctionImpactSpeed = blockedCorrection.length();
            if (victimImpactCooldown == 0 && correctionImpactSpeed > 0.35D) {
                float impactDamage = (float) Math.min(12.0D, 2.0D + correctionImpactSpeed * 7.0D);
                target.hurt(level().damageSources().flyIntoWall(), impactDamage);

                Vec3 rebound = target.getDeltaMovement();
                if (Math.abs(blockedCorrection.x) > 0.05D) {
                    double bounceX = -Math.signum(requestedCorrection.x)
                            * Math.max(Math.abs(rebound.x), Math.abs(requestedCorrection.x) * 0.55D);
                    rebound = new Vec3(bounceX, rebound.y, rebound.z);
                }
                if (Math.abs(blockedCorrection.z) > 0.05D) {
                    double bounceZ = -Math.signum(requestedCorrection.z)
                            * Math.max(Math.abs(rebound.z), Math.abs(requestedCorrection.z) * 0.55D);
                    rebound = new Vec3(rebound.x, rebound.y, bounceZ);
                }
                if (Math.abs(blockedCorrection.y) > 0.05D) {
                    double bounceY = requestedCorrection.y < 0.0D
                            ? Math.abs(requestedCorrection.y) * 0.35D
                            : -Math.abs(requestedCorrection.y) * 0.25D;
                    rebound = new Vec3(rebound.x, bounceY, rebound.z);
                }
                target.setDeltaMovement(rebound);
                victimImpactCooldown = 10;
            }
            target.hasImpulse = true;
            target.hurtMarked = true;
        }
        victimVelocity = target.getDeltaMovement();
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        if (hitboxId != null && level() instanceof ServerLevel server) {
            Entity hitbox = server.getEntity(hitboxId);
            if (hitbox != null) {
                LivingEntity held = victim();
                if (held != null) {
                    double side = held.getBbWidth() * 0.5D + 0.35D;
                    hitbox.setPos(held.getX() + side, held.getY() + held.getBbHeight() * 0.55D, held.getZ());
                    if (held instanceof Mob mob && mob.getTarget() != hitbox) mob.setTarget((LivingEntity) hitbox);
                }
            }
        }
    }

    @Override public void tick() {
        super.tick();
        age++;
        if (level().isClientSide) return;
        Player player = owner();
        if (player == null || !player.isAlive()) { releaseWithVelocity(); return; }
        if (hitCooldown > 0) hitCooldown--;

        LivingEntity target = victim();
        if (isHoldingTarget()) {
            // A saved target may be gone or dead by the time the tether ticks again.
            // Release cleanly instead of letting a stale tether resume flying as a projectile.
            if (target == null || !target.isAlive()) {
                releaseWithVelocity();
                return;
            }
            // Rebuild the runtime entity ID after chunk/world reloads from the saved UUID.
            entityData.set(VICTIM_ENTITY_ID, target.getId());
            tickCapturedTarget(player, target);
            return;
        }

        if (isLatched()) {
            if (!player.isUsingItem() || player.getEyePosition().distanceTo(anchor) > 12.0D) {
                releaseWithVelocity();
                return;
            }
            // A taut 12-block rope constrains only radial motion; gravity creates a natural pendulum.
            Vec3 fromAnchor = player.getEyePosition().subtract(anchor);
            double distance = fromAnchor.length();
            if (distance >= 11.95D) {
                Vec3 radial = fromAnchor.scale(1.0D / Math.max(distance, 1.0E-6D));
                Vec3 velocity = player.getDeltaMovement();
                double outward = velocity.dot(radial);
                if (outward > 0.0D) player.setDeltaMovement(velocity.subtract(radial.scale(outward)));
                if (distance > 12.0D) {
                    Vec3 corrected = anchor.add(radial.scale(12.0D)).subtract(0.0D, player.getEyeHeight(), 0.0D);
                    // The rope may pull the player back to its limit, but never through blocks.
                    player.move(MoverType.SELF, corrected.subtract(player.position()));
                }
            }
            player.setNoGravity(false);
            setPos(anchor);
            return;
        }

        Vec3 velocity = getDeltaMovement();
        if (position().distanceTo(player.getEyePosition()) > 12.0D) {
            releaseWithVelocity();
            return;
        }

        Vec3 next = position().add(velocity);
        BlockHitResult block = level().clip(new net.minecraft.world.level.ClipContext(
                position(), next, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (block.getType() == HitResult.Type.BLOCK) {
            anchor = block.getLocation();
            entityData.set(LATCHED, true);
            player.setNoGravity(false);
            setPos(anchor);
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        LivingEntity hit = level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().expandTowards(velocity).inflate(0.35D),
                        entity -> entity != player && entity.isAlive()
                                && entity.getBoundingBox().inflate(0.2D).intersects(getBoundingBox().move(velocity)))
                .stream().findFirst().orElse(null);
        if (hit != null) { catchTarget(hit); return; }

        setPos(next.x, next.y, next.z);
        setDeltaMovement(velocity.scale(0.985D));
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        entityData.get(OWNER).ifPresent(id -> tag.putUUID("Owner", id));
        entityData.get(VICTIM).ifPresent(id -> tag.putUUID("Victim", id));
        tag.putBoolean("Latched", entityData.get(LATCHED));
        tag.putDouble("AnchorX", anchor.x);
        tag.putDouble("AnchorY", anchor.y);
        tag.putDouble("AnchorZ", anchor.z);
        tag.putInt("Age", age);
        if (hitboxId != null) tag.putUUID("Hitbox", hitboxId);
        tag.putDouble("VictimVelocityX", victimVelocity.x);
        tag.putDouble("VictimVelocityY", victimVelocity.y);
        tag.putDouble("VictimVelocityZ", victimVelocity.z);
        tag.putDouble("VictimRopeLength", victimRopeLength);
        tag.putInt("VictimImpactCooldown", victimImpactCooldown);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        if (tag.hasUUID("Victim")) entityData.set(VICTIM, Optional.of(tag.getUUID("Victim")));
        entityData.set(LATCHED, tag.getBoolean("Latched"));
        anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        age = tag.getInt("Age");
        if (tag.hasUUID("Hitbox")) hitboxId = tag.getUUID("Hitbox");
        victimVelocity = new Vec3(tag.getDouble("VictimVelocityX"), tag.getDouble("VictimVelocityY"), tag.getDouble("VictimVelocityZ"));
        victimRopeLength = tag.contains("VictimRopeLength") ? tag.getDouble("VictimRopeLength") : 12.0D;
        entityData.set(ROPE_LENGTH, (float) victimRopeLength);
        victimImpactCooldown = tag.getInt("VictimImpactCooldown");
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}