package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class GnomeBastardEvents {
    private static final String LOCK_TAG = "granatomet_gnome_foot_lock";
    private static final String PREVIOUS_NO_AI = "granatomet_gnome_previous_no_ai";

    private GnomeBastardEvents() {}

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity instanceof Player) return;

        int ticks = entity.getPersistentData().getInt(LOCK_TAG);
        if (ticks > 0) {
            entity.getPersistentData().putInt(LOCK_TAG, ticks - 1);
            entity.setDeltaMovement(0.0D, 0.0D, 0.0D);
            entity.fallDistance = 0.0F;
            if (entity instanceof Mob mob) {
                mob.setNoAi(true);
                mob.getNavigation().stop();
            }
        } else if (entity instanceof Mob mob && entity.getPersistentData().contains(PREVIOUS_NO_AI)) {
            mob.setNoAi(entity.getPersistentData().getBoolean(PREVIOUS_NO_AI));
            entity.getPersistentData().remove(PREVIOUS_NO_AI);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        int ticks = player.getPersistentData().getInt(LOCK_TAG);
        if (ticks <= 0) return;

        player.getPersistentData().putInt(LOCK_TAG, ticks - 1);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.fallDistance = 0.0F;
        player.setSprinting(false);
        player.setPos(player.getPersistentData().getDouble("granatomet_gnome_lock_x"),
                player.getPersistentData().getDouble("granatomet_gnome_lock_y"),
                player.getPersistentData().getDouble("granatomet_gnome_lock_z"));
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (event.getEntity().getPersistentData().getInt(LOCK_TAG) > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker.getPersistentData().getInt(LOCK_TAG) > 0) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof LivingEntity owner
                && owner.getPersistentData().getInt(LOCK_TAG) > 0) {
            event.setCanceled(true);
        }
    }
}
