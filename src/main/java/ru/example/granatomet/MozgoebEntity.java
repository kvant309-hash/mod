package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MozgoebEntity extends WaterAnimal implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANIM =
            SynchedEntityData.defineId(MozgoebEntity.class, EntityDataSerializers.INT);
    private static final int IDLE = 0, SWIM = 1, CHARGE = 2, SUCK = 3;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Player prey;
    private int chargeTicks, attachedTicks, damageTicks;
    private long nextChargeAt;
    private boolean attached;
    private Vec3 wanderDirection = new Vec3(0.3D, 0.2D, 0.9D).normalize();
    private int wanderTicks;

    public MozgoebEntity(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
        xpReward = 4;
        setNoGravity(true);
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.10D).add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        // Movement is driven by the entity tick in all three axes; vanilla ground
        // swimming goals otherwise leave this model resting on the riverbed.
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        // Outside water, stop aquatic steering and let gravity pull the mob down.
        if (!isInWater()) {
            setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(0.8D, 1.0D, 0.8D));
            setAnim(IDLE);
            return;
        }
        setNoGravity(true);

        if (attached) {
            if (prey == null || !prey.isAlive() || attachedTicks <= 0) {
                detach();
                return;
            }
            setNoAi(true);
            setNoGravity(true);
            // The authored "prisos" bone is the attachment anchor on the Mozgoeb
            // model (pivot [-7, 3.5, -0.5] in Blockbench pixels). Position the
            // entity so that this bone, rather than the entity origin, sits on
            // the player's upper torso. Rotate the offset with the player's view.
            setYRot(prey.getYRot());
            setYBodyRot(prey.getYRot());
            setYHeadRot(prey.getYRot());
            setXRot(prey.getXRot());
            // "full" has an authored -90 degree Y rotation; the prisos pivot
            // differs from it by seven pixels along local X, which becomes +Z.
            Vec3 anchorOffset = new Vec3(0.0D, 0.0D, 7.0D / 16.0D)
                    .yRot((float)-Math.toRadians(prey.getYRot()))
                    .xRot((float)Math.toRadians(prey.getXRot()));
            Vec3 targetAnchor = new Vec3(prey.getX(), prey.getY() + prey.getBbHeight() * 0.72D, prey.getZ());
            Vec3 entityOrigin = targetAnchor.subtract(anchorOffset);
            setPos(entityOrigin.x, entityOrigin.y, entityOrigin.z);
            setDeltaMovement(Vec3.ZERO);
            if (++damageTicks >= 20) {
                damageTicks = 0;
                prey.hurt(damageSources().mobAttack(this), 2.0F);
            }
            if (attachedTicks % 40 == 0 && attachedTicks < 120) damageArmor(prey);
            attachedTicks--;
            return;
        }

        setNoAi(true);
        setNoGravity(true);
        if (chargeTicks > 0) {
            setAnim(CHARGE);
            if (prey == null || !prey.isAlive()) {
                chargeTicks = 0;
                nextChargeAt = level().getGameTime() + 400L;
                prey = null;
                setDeltaMovement(Vec3.ZERO);
                setAnim(SWIM);
                return;
            }
            Vec3 target = prey.position().add(0.0D, prey.getBbHeight() * 0.45D, 0.0D);
            Vec3 direction = target.subtract(position()).normalize();
            if (direction.y > 0.0D && !hasWaterAbove()) {
                direction = new Vec3(direction.x, 0.0D, direction.z);
                if (direction.lengthSqr() < 1.0E-6D) direction = new Vec3(0.0D, 0.0D, 1.0D);
                direction = direction.normalize();
            }
            setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            setXRot((float)-Math.toDegrees(Math.asin(direction.y)));
            setDeltaMovement(direction.scale(0.15D)); // 3 blocks per second
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(Vec3.ZERO); // manual movement is applied once, not again by next tick's travel
            chargeTicks--;
            if (distanceToSqr(prey) < 1.65D) {
                int count = level().getEntitiesOfClass(MozgoebEntity.class, prey.getBoundingBox().inflate(4),
                        e -> e != this && e.attached && e.prey == prey).size();
                if (count < 3) {
                    attached = true;
                    nextChargeAt = level().getGameTime() + 400L;
                    attachedTicks = 120;
                    damageTicks = 0;
                    setDeltaMovement(Vec3.ZERO);
                    setAnim(SUCK);
                } else {
                    prey = null;
                    chargeTicks = 0;
                    setAnim(SWIM);
                }
            } else if (chargeTicks <= 0) {
                prey = null;
                nextChargeAt = level().getGameTime() + 400L;
                setAnim(SWIM);
            }
            return;
        }

        Player candidate = level().getNearestPlayer(this, 12.0D);
        if (candidate != null && candidate.isAlive() && !candidate.isSpectator()
                && level().getGameTime() >= nextChargeAt) {
            int attachedCount = level().getEntitiesOfClass(MozgoebEntity.class, candidate.getBoundingBox().inflate(4),
                    e -> e.attached && e.prey == candidate).size();
            if (attachedCount < 3) {
                prey = candidate;
                chargeTicks = 100;
                setAnim(CHARGE);
                return;
            }
        }

        // Continuous, deliberately erratic 3D swimming: change the target vector
        // every 1-3 seconds, including a vertical component, and keep moving.
        if (wanderTicks-- <= 0 || horizontalCollision || verticalCollision) {
            Vec3 next = new Vec3(random.nextDouble() * 2.0D - 1.0D,
                    random.nextDouble() * 1.4D - 0.7D,
                    random.nextDouble() * 2.0D - 1.0D);
            if (next.lengthSqr() < 0.01D) next = new Vec3(0.0D, 0.4D, 1.0D);
            wanderDirection = next.normalize();
            wanderTicks = 20 + random.nextInt(41);
        }
        setYRot((float)Math.toDegrees(Math.atan2(-wanderDirection.x, wanderDirection.z)));
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
        setXRot((float)-Math.toDegrees(Math.asin(wanderDirection.y)));
        Vec3 allowedDirection = wanderDirection;
        if (allowedDirection.y > 0.0D && !hasWaterAbove()) {
            allowedDirection = new Vec3(allowedDirection.x, 0.0D, allowedDirection.z);
            if (allowedDirection.lengthSqr() < 1.0E-6D) allowedDirection = new Vec3(0.0D, 0.0D, 1.0D);
            allowedDirection = allowedDirection.normalize();
        }
        setDeltaMovement(allowedDirection.scale(0.075D)); // 1.5 blocks per second
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(Vec3.ZERO); // manual movement is applied once per tick
        setAnim(SWIM);
    }

    private boolean hasWaterAbove() {
        return level().getFluidState(blockPosition().above()).is(FluidTags.WATER);
    }

    private void damageArmor(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!armor.isEmpty()) armor.hurtAndBreak(5, player, p -> p.broadcastBreakEvent(slot));
        }
    }

    private void detach() {
        attached = false;
        attachedTicks = 0;
        prey = null;
        setNoAi(false);
        setNoGravity(false);
        setAnim(IDLE);
    }

    private void setAnim(int state) {
        if (entityData.get(ANIM) != state) entityData.set(ANIM, state);
    }

    public int getAnimState() { return entityData.get(ANIM); }
    public boolean isAttachedToPlayer() { return attached && prey != null && prey.isAlive(); }
    public Player getAttachedPlayer() { return isAttachedToPlayer() ? prey : null; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ANIM, IDLE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ChargeTicks", chargeTicks);
        tag.putInt("AttachedTicks", attachedTicks);
        tag.putBoolean("Attached", attached);
        tag.putLong("NextChargeAt", nextChargeAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        chargeTicks = tag.getInt("ChargeTicks");
        attachedTicks = tag.getInt("AttachedTicks");
        attached = tag.getBoolean("Attached");
        nextChargeAt = tag.getLong("NextChargeAt");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, state -> {
            RawAnimation animation = switch (getAnimState()) {
                case SWIM -> RawAnimation.begin().thenLoop("swim");
                case CHARGE -> RawAnimation.begin().thenLoop("charge");
                case SUCK -> RawAnimation.begin().thenLoop("suck");
                default -> RawAnimation.begin().thenLoop("idle");
            };
            return state.setAndContinue(animation);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
