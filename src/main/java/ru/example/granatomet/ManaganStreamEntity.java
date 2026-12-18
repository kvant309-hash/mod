package ru.example.granatomet;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

public class ManaganStreamEntity extends AbstractArrow {
    private static final DustParticleOptions STREAM_PARTICLE =
            new DustParticleOptions(new Vector3f(0.66F, 0.94F, 0.66F), 0.48F);

    public ManaganStreamEntity(EntityType<? extends ManaganStreamEntity> type, Level level) {
        super(type, level);
        setBaseDamage(1.0D);
        setCritArrow(false);
        pickup = Pickup.DISALLOWED;
        setInvisible(true);
    }

    @Override
    protected ItemStack getPickupItem() { return ItemStack.EMPTY; }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        double speed = getDeltaMovement().length();
        setBaseDamage(2.999999D / Math.max(speed, 1.0E-6D));
        super.onHitEntity(result);
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 1));
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && level() instanceof ServerLevel server) {
            server.sendParticles(STREAM_PARTICLE, getX(), getY(), getZ(), 3, 0.035D, 0.035D, 0.035D, 0.005D);
        }
    }
}
