package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SourRibbonsEvents {
    private SourRibbonsEvents() {}

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())) return;
        if (event.getTarget() instanceof SourRibbonsHitbox) return;

        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);
        if (tentacle != null && tentacle.isHoldingTarget() && event.getTarget() == tentacle.victim()) {
            event.setCanceled(true);
            tentacle.pullTarget();
            return;
        }
        if (event.getTarget() instanceof LivingEntity target) {
            event.setCanceled(true);
            MagicDamage.hurt(target, player.level(), player, player, 9.0F);
        }
    }

    // Left-clicking while the tentacle is latched to a block reels the player toward its anchor.
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);
        if (tentacle != null && tentacle.isLatched()) {
            event.setCanceled(true);
            tentacle.pullPlayerToAnchor();
        }
    }

    // A captured creature's melee hit is redirected to the nearby 8-HP weak point.
    @SubscribeEvent
    public static void onCapturedMobAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof Player owner)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(owner.level(), owner);
        if (tentacle == null || !tentacle.isHoldingTarget() || tentacle.victim() != attacker) return;
        event.setCanceled(true);
        tentacle.damageWeakPoint(event.getSource(), event.getAmount());
    }
}
