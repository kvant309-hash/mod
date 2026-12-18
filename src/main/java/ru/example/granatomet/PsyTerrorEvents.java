package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class PsyTerrorEvents {
    private static final String CASTER_KEY = "GranatometPsyCaster";
    private static final String UNTIL_KEY = "GranatometPsyTerrorUntil";

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (!entity.getPersistentData().hasUUID(CASTER_KEY)) return;

        long until = entity.getPersistentData().getLong(UNTIL_KEY);
        if (entity.level().getGameTime() > until) {
            entity.getPersistentData().remove(CASTER_KEY);
            entity.getPersistentData().remove(UNTIL_KEY);
            return;
        }

        UUID casterId = entity.getPersistentData().getUUID(CASTER_KEY);
        Player caster = entity.level().getPlayerByUUID(casterId);
        int tick = entity.tickCount;
        float phase = (float)(tick * 0.19D);
        entity.setYRot(entity.getYRot() + (float)Math.sin(phase) * 0.42F);
        entity.setYHeadRot(entity.getYHeadRot() + (float)Math.cos(phase * 0.83F) * 0.48F);
        entity.setXRot(Math.max(-75.0F, Math.min(75.0F, entity.getXRot() + (float)Math.sin(phase * 0.61F) * 0.22F)));

        // The persistent timer also works on bosses that reject vanilla potion effects.
        if (entity instanceof Mob mob) {
            if (caster != null && mob.getTarget() == caster) mob.setTarget(null);
            if (tick % 5 == 0) {
                LivingEntity opponent = entity.level().getEntitiesOfClass(LivingEntity.class,
                                entity.getBoundingBox().inflate(64.0D), other -> other != entity && other.isAlive()
                                        && !other.getUUID().equals(casterId)
                                        && !isSamePsyTerrorAlly(other, casterId)
                                        && (other instanceof Enemy || (caster != null && other instanceof Mob hostile && hostile.getTarget() == caster))
                                        && !mob.isAlliedTo(other)
                                        && (caster == null || !other.isAlliedTo(caster)))
                        .stream().min((a, b) -> Double.compare(entity.distanceToSqr(a), entity.distanceToSqr(b)))
                        .orElse(null);
                if (opponent != null) {
                    mob.setTarget(opponent);
                    mob.setAggressive(true);
                } else {
                    mob.setTarget(null);
                    mob.setAggressive(false);
                }
            }
        }

        if (tick % 47 == 0 && entity.onGround()) {
            var velocity = entity.getDeltaMovement();
            entity.setDeltaMovement(velocity.x, 0.34D, velocity.z);
            entity.hurtMarked = true;
        }
        if (entity instanceof Player player && tick % 31 == 0) {
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        }
    }

    private static boolean isSamePsyTerrorAlly(LivingEntity other, UUID casterId) {
        return other.getPersistentData().hasUUID(CASTER_KEY)
                && other.getPersistentData().getUUID(CASTER_KEY).equals(casterId)
                && other.getPersistentData().getLong(UNTIL_KEY) >= other.level().getGameTime();
    }
}
