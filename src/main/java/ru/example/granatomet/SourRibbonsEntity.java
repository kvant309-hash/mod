package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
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
    private static final String OWNER_TETHER_TAG = "GranatometSourRibbonsTether";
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

    public void setOwner(Player player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        if (!player.level().isClientSide) {
            player.getPersistentData().putUUID(OWNER_TETHER_TAG, getUUID());
        }
    }
    public Player owner() { return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null); }
    public boolean isOwnedBy(Player player) { return entityData.get(OWNER).filter(player.getUUID()::equals).isPresent(); }
    public boolean isHoldingTarget() { return entityData.get(VICTIM).isPresent(); }
    public boolean isLatched() { return entityData.get(LATCHED); }
    public double ropeLength() { return isHoldingTarget() ? entityData.get(ROPE_LENGTH) : 12.0D; }

    public static SourRibbonsEntity findOwned(Level level, Player player) {
        // On the server resolve the exact active tether in O(1), even if telekinesis
        // has carried the victim hundreds of blocks away from the player.
        if (level instanceof ServerLevel server && player.getPersistentData().hasUUID(OWNER_TETHER_TAG)) {
            Entity linked = server.getEntity(player.getPersistentData().getUUID(OWNER_TETHER_TAG));
            if (linked instanceof SourRibbonsEntity ribbons && ribbons.isAlive() && ribbons.isOwnedBy(player)) {
                return ribbons;
            }
        }
        // Client fallback: only tracked entities are visible here, so search a generous
        // range. The LMB packet itself does not depend on this client-side lookup.
        return level.getEntitiesOfClass(SourRibbonsEntity.class, player.getBoundingBox().inflate(512.0D),
                entity -> entity.isAlive() && entity.isOwnedBy(player)).stream().findFirst().orElse(null);
    }

    private void clearOwnerReference() {
        Player player = owner();
        if (player != null && player.getPersistentData().hasUUID(OWNER_TETHER_TAG)
                && player.getPersistentData().getUUID(OWNER_TETHER_TAG).equals(getUUID())) {
            player.getPersistentData().remove(OWNER_TETHER_TAG);
        }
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
        clearOwnerReference();
        discard();
    }

    public void pullPlayerToAnchor() {
        Player player = owner();
        if (player == null || !isLatched()) return;
        Vec3 pull = anchor.subtract(player.getEyePosition());
        player.setNoGravity(false);
        if (pull.lengthSqr() > 1.0E-5D) {
            // A direct reel-in impulse, matching the original grapple behaviour.
            // Replace outward drift so a falling player is actually pulled to the anchor.
            Vec3 pullVelocity = pull.normalize().scale(Math.min(4.05D, 0.48D + pull.length() * 0.30D));
            player.setDeltaMovement(pullVelocity);
            player.hasImpulse = true;
            player.hurtMarked = true;
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
        }
        player.fallDistance = 0.0F;
        releaseWithVelocity();
    }

    public void pullTarget() {
        LivingEntity target = victim();
        Player player = owner();
        if (target == null || player == null || !target.isAlive()) return;
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        Vec3 pull = player.getEyePosition().subtract(targetCenter);
        target.setNoGravity(false);
        if (pull.lengthSqr() > 1.0E-5D) {
            // Use a real reel-in velocity, not a tiny additive nudge. This immediately
            // reverses outward movement and visibly launches the mob toward its owner.
            Vec3 pullVelocity = pull.normalize().scale(Math.min(1.05D, 0.28D + pull.length() * 0.12D));
            target.setDeltaMovement(pullVelocity);
        }
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        target.hasImpulse = true;
        target.hurtMarked = true;
        entityData.set(VICTIM, Optional.empty());
        entityData.set(VICTIM_ENTITY_ID, -1);
        removeHitbox();
        clearOwnerReference();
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

        // Original telekinetic control: the victim is continuously driven toward a
        // point 4.5 blocks in front of the player's current look direction. The spring
        // damper makes fast aim changes feel like swinging/motying a heavy object,
        // rather than constraining the victim to a physical leash.
        target.setNoGravity(false);
        Vec3 previousPosition = target.position();
        Vec3 desiredPosition = player.getEyePosition().add(player.getLookAngle().normalize().scale(4.5D));
        Vec3 positionError = desiredPosition.subtract(previousPosition);

        Vec3 desiredAcceleration = positionError.scale(0.34D).subtract(victimVelocity.scale(0.42D));
        double accelerationLimit = 0.42D;
        if (desiredAcceleration.length() > accelerationLimit) {
            desiredAcceleration = desiredAcceleration.normalize().scale(accelerationLimit);
        }

        Vec3 nextVelocity = victimVelocity.add(desiredAcceleration);
        double maxSpeed = 1.65D;
        if (nextVelocity.length() > maxSpeed) nextVelocity = nextVelocity.normalize().scale(maxSpeed);

        // Use Minecraft's collision solver: walls, ceilings and the floor stop the
        // controlled movement and create an impact instead of allowing tunnelling.
        target.setDeltaMovement(nextVelocity);
        target.move(MoverType.SELF, nextVelocity);
        Vec3 actualMovement = target.position().subtract(previousPosition);
        boolean hitBlock = actualMovement.distanceToSqr(nextVelocity) > 0.0025D;
        victimVelocity = actualMovement;

        if (hitBlock) {
            double impactSpeed = nextVelocity.length();
            if (victimImpactCooldown > 0) victimImpactCooldown--;
            if (victimImpactCooldown == 0 && impactSpeed > 0.20D) {
                MagicDamage.hurt(target, level(), player, this, (float) Math.min(18.0D, impactSpeed * 12.0D));
                victimImpactCooldown = 5;
            }

            // Keep the part of the movement parallel to a wall; discard only the
            // component that was blocked, so the target can be swung off obstacles.
            Vec3 slide = new Vec3(
                    Math.abs(actualMovement.x - nextVelocity.x) > 0.04D ? 0.0D : nextVelocity.x,
                    Math.abs(actualMovement.y - nextVelocity.y) > 0.04D ? 0.0D : nextVelocity.y,
                    Math.abs(actualMovement.z - nextVelocity.z) > 0.04D ? 0.0D : nextVelocity.z);
            victimVelocity = slide.scale(0.72D);
            target.setDeltaMovement(victimVelocity);
        } else if (victimImpactCooldown > 0) {
            victimImpactCooldown--;
        }

        target.hasImpulse = true;
        target.hurtMarked = true;
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        // The visual line follows the real owner-to-target distance; this is only a
        // rendered length, not a physical limit on the telekinetically controlled mob.
        victimRopeLength = Math.max(1.0D, Math.min(12.0D, player.getEyePosition().distanceTo(targetCenter)));
        entityData.set(ROPE_LENGTH, (float) victimRopeLength);

        if (hitboxId != null && level() instanceof ServerLevel server) {
            Entity hitbox = server.getEntity(hitboxId);
            if (hitbox != null) {
                double side = target.getBbWidth() * 0.5D + 0.35D;
                hitbox.setPos(target.getX() + side, target.getY() + target.getBbHeight() * 0.55D, target.getZ());
                if (target instanceof Mob mob && mob.getTarget() != hitbox) mob.setTarget((LivingEntity) hitbox);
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
            // The rope remains latched until the item's releaseUsing callback, suslo
            // exhaustion or explicit destruction. Distance and falling never snap it.
            player.setNoGravity(false);
            Vec3 fromAnchor = player.getEyePosition().subtract(anchor);
            double distance = fromAnchor.length();
            if (distance >= 11.90D && distance > 1.0E-6D) {
                Vec3 radial = fromAnchor.scale(1.0D / distance);
                Vec3 velocity = player.getDeltaMovement();
                double outward = velocity.dot(radial);

                // A taut rope cancels only velocity directed away from its anchor.
                // Tangential speed is untouched, so the player can swing like a pendulum.
                if (outward > 0.0D) {
                    velocity = velocity.subtract(radial.scale(outward));
                    player.setDeltaMovement(velocity);
                    player.hurtMarked = true;
                }

                if (distance > 12.0D) {
                    Vec3 corrected = anchor.add(radial.scale(12.0D))
                            .subtract(0.0D, player.getEyeHeight(), 0.0D);
                    player.move(MoverType.SELF, corrected.subtract(player.position()));
                    player.fallDistance = 0.0F;
                }

                // Player velocity is normally client-authoritative. Explicitly sync the
                // rope constraint so the local client does not keep predicting a free fall.
                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                    serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            }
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