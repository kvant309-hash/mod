package ru.example.granatomet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class DuneSabreEvents {
    private static final String MARK = "DuneSabreMarkedUntil";
    private static final String OWNER = "DuneSabreOwner";
    private static final String DETONATE = "DuneSabreDetonateAt";
    private DuneSabreEvents() {}

    @SubscribeEvent public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!(player.getMainHandItem().getItem() instanceof DuneSabreItem) && !(player.getOffhandItem().getItem() instanceof DuneSabreItem)) return;
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        CompoundTag tag = target.getPersistentData();
        if (tag.contains(DETONATE)) return;
        tag.putLong(MARK, target.level().getGameTime() + 120L);
        tag.putUUID(OWNER, player.getUUID());
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
        // Refreshing a mark must never cancel an ability that has already started.
        // DETONATE is deliberately left untouched until the scheduled explosion.
    }

    public static void activate(Player owner, net.minecraft.world.level.Level level) {
        if (!(level instanceof ServerLevel server)) return;
        AABB area = owner.getBoundingBox().inflate(48.0D);
        for (LivingEntity marked : server.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive()
                && e.getPersistentData().getLong(MARK) > server.getGameTime()
                && e.getPersistentData().hasUUID(OWNER) && e.getPersistentData().getUUID(OWNER).equals(owner.getUUID()))) {
            marked.getPersistentData().putLong(DETONATE, server.getGameTime() + 60L);
        }
    }

    @SubscribeEvent public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity marked = event.getEntity();
        if (!(marked.level() instanceof ServerLevel level)) return;
        CompoundTag data = marked.getPersistentData();
        long now = level.getGameTime();
        boolean markActive = data.getLong(MARK) > now;
        boolean abilityActive = data.contains(DETONATE);
        if (!markActive && !abilityActive) return;
        double angle = (now % 40) * Math.PI / 20.0D;
        double radius = 0.85D;
        if (markActive) level.sendParticles(ParticleTypes.FLAME, marked.getX() + Math.cos(angle) * radius, marked.getY() + 0.8D,
                marked.getZ() + Math.sin(angle) * radius, 2, 0.03D, 0.03D, 0.03D, 0.005D);
        if (abilityActive) {
            double tornadoAngle = (now % 24) * Math.PI / 12.0D;
            for (int i = 0; i < 3; i++) {
                double a = tornadoAngle + i * Math.PI * 2.0D / 3.0D;
                double r = 0.45D + (i * 0.12D);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, net.minecraft.world.level.block.Blocks.SAND.defaultBlockState()),
                        marked.getX() + Math.cos(a) * r, marked.getY() + 0.15D + (now % 20) * 0.08D, marked.getZ() + Math.sin(a) * r,
                        1, 0.05D, 0.08D, 0.05D, 0.01D);
            }
        }
        if (!data.contains(DETONATE)) return;
        AABB pullArea = marked.getBoundingBox().inflate(7.0D);
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, pullArea, e -> e != marked && e.isAlive()
                && (!data.hasUUID(OWNER) || !e.getUUID().equals(data.getUUID(OWNER))))) {
            Vec3 delta = marked.position().subtract(mob.position());
            if (delta.lengthSqr() > 0.01D) mob.setDeltaMovement(mob.getDeltaMovement().add(delta.normalize().scale(0.055D)));
        }
        if (now >= data.getLong(DETONATE)) {
            MagicDamage.mark(marked);
            level.explode(marked, marked.getX(), marked.getY(), marked.getZ(), 4.0F, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
            marked.getPersistentData().remove(MagicDamage.MARKER);
            data.remove(MARK); data.remove(OWNER); data.remove(DETONATE);
        }
    }
}
