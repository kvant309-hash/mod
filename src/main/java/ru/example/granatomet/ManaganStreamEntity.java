package ru.example.granatomet;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ManaganStreamEntity extends AbstractArrow {
    private static final DustParticleOptions STREAM_PARTICLE =
            new DustParticleOptions(new Vector3f(0.66F, 0.94F, 0.66F), 0.40F);
    private static final int PARTICLE_COUNT = 40;
    private static final double PARTICLE_SPACING = 0.05D;

    public ManaganStreamEntity(EntityType<? extends ManaganStreamEntity> type, Level level) {
        super(type, level); MagicDamage.mark(this);
        // A fully drawn bow arrow travels at speed 3. Its vanilla arrow damage
        // multiplier then yields approximately the requested 3 damage.
        setBaseDamage(1.0D);
        setCritArrow(false);
        pickup = Pickup.DISALLOWED;
        setInvisible(true);
    }

    @Override
    protected ItemStack getPickupItem() { return ItemStack.EMPTY; }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 1));
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || !(level() instanceof ServerLevel server)) return;

        // Emit a 40-dot chain along the exact path of the invisible arrow.
        // Every game tick the whole chain advances, giving the visual motion
        // of a continuous water-like jet instead of a solid projectile.
        Vec3 direction = getDeltaMovement().normalize();
        Vec3 head = position();
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Vec3 point = head.subtract(direction.scale(i * PARTICLE_SPACING));
            server.sendParticles(STREAM_PARTICLE, point.x, point.y, point.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}
