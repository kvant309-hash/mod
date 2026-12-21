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
    private UUID hitboxId;
    private Vec3 anchor = Vec3.ZERO;
    private Vec3 victimVelocity = Vec3.ZERO;
    private int age, hitCooldown;
    private boolean released;

    public SourRibbonsEntity(EntityType<? extends SourRibbonsEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
        entityData.define(VICTIM, Optional.empty());
        entityData.define(VICTIM_ENTITY_ID, -1);
        entityData.define(LATCHED, false);
    }

    public void setOwner(Player player) { entityData.set(OWNER, Optional.of(player.getUUID())); }
    public Player owner() { return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null); }
    public boolean isOwnedBy(Player player) { return entityData.get(OWNER).filter(player.getUUID()::equals).isPresent(); }
    public boolean isHoldingTarget() { return entityData.get(VICTIM).isPresent(); }
    public boolean isLatched() { return entityData.get(LATCHED); }
    public boolean isLatched() { return entityData.get(LATCHED); }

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
        victimVelocity = Vec3.ZERO;
        target.setNoGravity(true);
        target.setDeltaMovement(Vec3.ZERO);
        if (target instanceof Mob mob && owner() != null) {
            // The captor is the mob's forced combat target; attacks are redirected to the nearby weak point.
            mob.setTarget(owner());
        }
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        SourRibbonsHitbox hitbox = new SourRibbonsHitbox(GranatometMod.SOUR_RIBBONS_HITBOX.get(), level());
        hitbox.setOwner(owner());
        hitbox.setTentacle(this);
        hitbox.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
        level().addFreshEntity(hitbox);
        hitboxId = hitbox.getUUID();
    }

    public void releaseWithVelocity() {
        if (released) return;
        released = true;
        Player player = owner();
        if (player != null) player.setNoGravity(false);
        LivingEntity target = victim();
        if (target != null && target.isAlive()) {
            target.setNoGravity(false);
            target.setDeltaMovement(victimVelocity);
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
            player.setDeltaMovement(pull.normalize().scale(Math.min(1.45D, 0.55D + pull.length() * 0.12D)));
            player.hasImpulse = true;
        }
        player.fallDistance = 0;
        releaseWithVelocity();
    }

    public void pullTarget() {
        LivingEntity target = victim();
        Player player = owner();
        if (target == null || player == null) return;
        Vec3 pull = player.getEyePosition().subtract(target.position());
        target.setNoGravity(false);
        if (pull.lengthSqr() > 1.0E-5D) {
            target.setDeltaMovement(pull.normalize().scale(0.9D));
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

        if (target instanceof Mob mob && mob.getTarget() != player) mob.setTarget(player);

        target.setNoGravity(true);
        Vec3 desired = player.getEyePosition().add(player.getLookAngle().normalize().scale(4.5D));
        Vec3 error = desired.subtract(target.position());
        Vec3 desiredVelocity = error.scale(0.30D);
        if (desiredVelocity.length() > 1.15D) desiredVelocity = desiredVelocity.normalize().scale(1.15D);

        // A damped spring follows the view smoothly instead of teleporting the victim to the aim point.
        Vec3 attemptedVelocity = victimVelocity.scale(0.55D).add(desiredVelocity.scale(0.45D));
        if (attemptedVelocity.length() > 1.15D) attemptedVelocity = attemptedVelocity.normalize().scale(1.15D);

        Vec3 oldPosition = target.position();
        target.setDeltaMovement(attemptedVelocity);
        target.move(MoverType.SELF, attemptedVelocity);
        Vec3 actualMovement = target.position().subtract(oldPosition);

        boolean collided = target.horizontalCollision || target.verticalCollision
                || actualMovement.distanceTo(attemptedVelocity) > 0.035D;
        if (collided && hitCooldown == 0) {
            float impactDamage = (float) Math.min(6.0D, attemptedVelocity.length() * 6.0D);
            if (impactDamage > 0.25F) {
                MagicDamage.hurt(target, level(), player, this, impactDamage);
                hitCooldown = 5;
            }
        }

        victimVelocity = target.getDeltaMovement();
        if (!collided) victimVelocity = actualMovement;
        target.setDeltaMovement(victimVelocity);
        target.hurtMarked = true;
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());

        if (hitboxId != null && level() instanceof ServerLevel server) {
            Entity hitbox = server.getEntity(hitboxId);
            if (hitbox != null) hitbox.setPos(getX(), getY(), getZ());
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
        if (target != null) {
            tickCapturedTarget(player, target);
            return;
        }

        if (isLatched()) {
            Vec3 delta = anchor.subtract(player.getEyePosition());
            if (delta.length() > 12.5D || !player.isUsingItem()) {
                player.setNoGravity(false);
                releaseWithVelocity();
                return;
            }
            player.setNoGravity(true);
            Vec3 pullVelocity = delta.lengthSqr() < 0.02D
                    ? Vec3.ZERO : delta.normalize().scale(Math.min(0.55D, delta.length() * 0.12D));
            player.setDeltaMovement(pullVelocity);
            player.fallDistance = 0;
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
            player.setNoGravity(true);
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
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        if (tag.hasUUID("Victim")) entityData.set(VICTIM, Optional.of(tag.getUUID("Victim")));
        entityData.set(LATCHED, tag.getBoolean("Latched"));
        anchor = new Vec3(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
        age = tag.getInt("Age");
        if (tag.hasUUID("Hitbox")) hitboxId = tag.getUUID("Hitbox");
        victimVelocity = new Vec3(tag.getDouble("VictimVelocityX"), tag.getDouble("VictimVelocityY"), tag.getDouble("VictimVelocityZ"));
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}