package ru.example.granatomet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class GnomeBastardEntity extends PathfinderMob {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState walkAnimationState = new AnimationState();
    public final AnimationState sweepAnimationState = new AnimationState();

    private LivingEntity currentVictim;
    private UUID currentVictimUuid;
    private static final EntityDataAccessor<Integer> DATA_SWEEP_TICKS =
            SynchedEntityData.defineId(GnomeBastardEntity.class, EntityDataSerializers.INT);
    private int cooldownTicks;
    private int escapeTicks;
    private int escapePathTicks;
    private int paymentCheckTicks;
    private ItemStack stolenBoots = ItemStack.EMPTY;
    private static final String LOCK_TAG = "granatomet_gnome_foot_lock";

    public GnomeBastardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 2;
        this.setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, net.minecraft.world.DifficultyInstance difficulty) {
        // This gnome never spawns with weapons or armor.
    }

    @Override
    protected void populateDefaultEquipmentEnchantments(RandomSource random, net.minecraft.world.DifficultyInstance difficulty) {
        // No equipment means there is nothing to enchant.
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            updateAnimationStates();
            return;
        }

        if (cooldownTicks > 0) cooldownTicks--;
        if (escapeTicks > 0) {
            escapeTicks--;
            this.setTarget(null);
            this.setInvisible(this.hasEffect(MobEffects.INVISIBILITY));
            if (this.hasEffect(MobEffects.INVISIBILITY) && this.tickCount % 10 == 0) {
                ((ServerLevel)this.level()).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        this.getX(), this.getY() + 0.2D, this.getZ(), 3,
                        0.22D, 0.12D, 0.22D, 0.008D);
            }
            if (--escapePathTicks <= 0) {
                escapePathTicks = 30;
                moveAwayFromVictim();
            }
            if (escapeTicks == 0) {
                this.removeEffect(MobEffects.INVISIBILITY);
                this.setInvisible(false);
                this.currentVictim = null;
                this.currentVictimUuid = null;
            }
        }

        if (getSweepTicks() > 0) {
            setSweepTicks(getSweepTicks() - 1);
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, 0.0D, 0.0D);
            if (getSweepTicks() == 0) finishSweeping();
        } else if (escapeTicks <= 0 && cooldownTicks <= 0) {
            if (currentVictim == null || !currentVictim.isAlive()) {
                currentVictim = findVictim();
                currentVictimUuid = currentVictim == null ? null : currentVictim.getUUID();
            }
            if (currentVictim != null && currentVictim.isAlive()) {
                if (!this.hasLineOfSight(currentVictim)) {
                    this.getNavigation().moveTo(currentVictim, 1.05D);
                } else if (this.distanceToSqr(currentVictim) <= 2.25D) {
                    beginSweeping(currentVictim);
                } else {
                    this.getNavigation().moveTo(currentVictim, 1.05D);
                }
            }
        }

        if (++paymentCheckTicks >= 10) {
            paymentCheckTicks = 0;
            checkForPayment();
        }

        updateAnimationStates();
    }

    public int getSweepTicks() {
        return this.entityData.get(DATA_SWEEP_TICKS);
    }

    private void setSweepTicks(int ticks) {
        this.entityData.set(DATA_SWEEP_TICKS, Math.max(0, ticks));
    }

    private void updateAnimationStates() {
        boolean sweeping = getSweepTicks() > 0;
        boolean walking = this.getDeltaMovement().horizontalDistanceSqr() > 0.0008D && !sweeping;
        if (sweeping) {
            if (!sweepAnimationState.isStarted()) sweepAnimationState.start(this.tickCount);
            idleAnimationState.stop();
            walkAnimationState.stop();
        } else {
            sweepAnimationState.stop();
            if (walking) {
                if (!walkAnimationState.isStarted()) walkAnimationState.start(this.tickCount);
                idleAnimationState.stop();
            } else {
                walkAnimationState.stop();
                if (!idleAnimationState.isStarted()) idleAnimationState.start(this.tickCount);
            }
        }
    }

    private LivingEntity findVictim() {
        AABB area = this.getBoundingBox().inflate(32.0D);
        List<Player> players = this.level().getEntitiesOfClass(Player.class, area,
                p -> p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild
                        && p.getPersistentData().getInt(LOCK_TAG) <= 0 && this.hasLineOfSight(p));
        if (!players.isEmpty()) {
            return players.stream().min(Comparator.comparingDouble((Player p) -> this.distanceToSqr(p))).orElse(null);
        }
        List<Mob> mobs = this.level().getEntitiesOfClass(Mob.class, area,
                m -> m != this && !(m instanceof GnomeBastardEntity) && m.isAlive()
                        && m.getPersistentData().getInt(LOCK_TAG) <= 0
                        && m.getTarget() != this && this.hasLineOfSight(m));
        return mobs.stream().min(Comparator.comparingDouble((Mob m) -> this.distanceToSqr(m))).orElse(null);
    }

    private void beginSweeping(LivingEntity victim) {
        currentVictim = victim;
        currentVictimUuid = victim.getUUID();
        setSweepTicks(60); // The Blockbench podmetanie animation is three seconds.
        victim.getPersistentData().putInt(LOCK_TAG, 100);
        if (victim instanceof Mob mob) {
            victim.getPersistentData().putBoolean("granatomet_gnome_previous_no_ai", mob.isNoAi());
            mob.setNoAi(true);
        }
        victim.getPersistentData().putDouble("granatomet_gnome_lock_x", victim.getX());
        victim.getPersistentData().putDouble("granatomet_gnome_lock_y", victim.getY());
        victim.getPersistentData().putDouble("granatomet_gnome_lock_z", victim.getZ());
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false, false));
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, false, false));
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 10, false, false, false));
        if (victim instanceof Mob mob) mob.getNavigation().stop();
        this.getNavigation().stop();
        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH,
                SoundSource.NEUTRAL, 0.7F, 0.65F);
    }

    private void finishSweeping() {
        LivingEntity victim = currentVictim;
        boolean playerVictim = victim instanceof Player;
        if (victim != null && victim.isAlive()) {
            ItemStack boots = victim.getItemBySlot(EquipmentSlot.FEET);
            if (!boots.isEmpty()) {
                stolenBoots = boots.copy();
                victim.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            }
        }

        cooldownTicks = playerVictim ? 900 : 200;
        escapeTicks = 300;
        escapePathTicks = 1;
        if (playerVictim) {
            this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 300, 0, false, false, false));
            this.setInvisible(true);
        } else {
            this.removeEffect(MobEffects.INVISIBILITY);
            this.setInvisible(false);
        }
        if (playerVictim) {
            ((ServerLevel)this.level()).sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.25D, this.getZ(), 18,
                    0.35D, 0.18D, 0.35D, 0.04D);
        }
        this.currentVictim = victim;
        this.currentVictimUuid = victim == null ? null : victim.getUUID();
        this.sweepAnimationState.stop();
        moveAwayFromVictim();
    }

    private void moveAwayFromVictim() {
        if (currentVictim != null && currentVictim.isAlive()) {
            Vec3 away = this.position().subtract(currentVictim.position()).normalize();
            if (away.lengthSqr() < 0.01D) away = new Vec3(1, 0, 0);
            Vec3 destination = this.position().add(away.scale(24.0D));
            this.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.35D);
        } else {
            this.getNavigation().moveTo(this.getX() + (this.random.nextDouble() - 0.5D) * 32.0D,
                    this.getY(), this.getZ() + (this.random.nextDouble() - 0.5D) * 32.0D, 1.35D);
        }
    }

    private void checkForPayment() {
        if (stolenBoots.isEmpty() || getSweepTicks() > 0) return;
        List<ItemEntity> payments = this.level().getEntitiesOfClass(ItemEntity.class,
                this.getBoundingBox().inflate(8.0D), item -> !item.isRemoved() && isPayment(item.getItem()));
        if (payments.isEmpty()) return;
        ItemEntity payment = payments.stream().min(Comparator.comparingDouble((ItemEntity item) -> this.distanceToSqr(item))).orElse(null);
        if (payment == null) return;
        if (this.distanceToSqr(payment) > 2.0D) {
            this.getNavigation().moveTo(payment, 1.15D);
            return;
        }

        payment.getItem().shrink(1);
        if (payment.getItem().isEmpty()) payment.discard();
        dropStack(stolenBoots);
        stolenBoots = ItemStack.EMPTY;
        dropPaymentBook();
        this.level().playSound(null, this.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 0.8F);
        escapeTicks = Math.max(escapeTicks, 160);
        escapePathTicks = 1;
        moveAwayFromVictim();
    }

    private boolean isPayment(ItemStack stack) {
        return stack.is(Items.DIAMOND) || stack.is(Items.GOLD_INGOT) || stack.is(Items.IRON_INGOT)
                || stack.is(Items.NETHERITE_SCRAP) || stack.is(Items.NETHERITE_INGOT)
                || stack.is(GranatometMod.MALACHITE_INGOT.get());
    }

    private void dropPaymentBook() {
        List<Enchantment> possible = BuiltInRegistries.ENCHANTMENT.stream()
                .filter(e -> e.getMaxLevel() >= 1).toList();
        if (possible.isEmpty()) return;
        Enchantment enchantment = possible.get(this.random.nextInt(possible.size()));
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(enchantment, 1));
        dropStack(book);
    }

    private void dropStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || this.level().isClientSide) return;
        ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY() + 0.35D, this.getZ(), stack.copy());
        item.setPickUpDelay(10);
        this.level().addFreshEntity(item);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && !stolenBoots.isEmpty()) {
            dropStack(stolenBoots);
            stolenBoots = ItemStack.EMPTY;
            this.removeEffect(MobEffects.INVISIBILITY);
            this.setInvisible(false);
            escapeTicks = Math.max(escapeTicks, 200);
            escapePathTicks = 1;
            this.currentVictim = source.getEntity() instanceof LivingEntity attacker ? attacker : null;
            this.currentVictimUuid = currentVictim == null ? null : currentVictim.getUUID();
            moveAwayFromVictim();
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int lootingLevel, boolean recentlyHit) {
        if (!stolenBoots.isEmpty()) {
            ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), stolenBoots.copy());
            this.level().addFreshEntity(item);
            stolenBoots = ItemStack.EMPTY;
        }
    }

    @Override
    public int getExperienceReward() {
        return 1 + this.random.nextInt(3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SWEEP_TICKS, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SweepTicks", getSweepTicks());
        tag.putInt("CooldownTicks", cooldownTicks);
        tag.putInt("EscapeTicks", escapeTicks);
        if (currentVictimUuid != null) tag.putUUID("CurrentVictim", currentVictimUuid);
        if (!stolenBoots.isEmpty()) tag.put("StolenBoots", stolenBoots.save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSweepTicks(tag.getInt("SweepTicks"));
        cooldownTicks = tag.getInt("CooldownTicks");
        escapeTicks = tag.getInt("EscapeTicks");
        currentVictimUuid = tag.hasUUID("CurrentVictim") ? tag.getUUID("CurrentVictim") : null;
        stolenBoots = tag.contains("StolenBoots") ? ItemStack.of(tag.getCompound("StolenBoots")) : ItemStack.EMPTY;
    }
}
