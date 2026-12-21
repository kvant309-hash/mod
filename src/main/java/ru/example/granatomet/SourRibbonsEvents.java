package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SourRibbonsEvents {
    private SourRibbonsEvents() {}

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        var player = event.getEntity();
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

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        var player = event.getEntity();
        if (player.level().isClientSide || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);
        if (tentacle != null && tentacle.isLatched() && player.isUsingItem()) {
            event.setCanceled(true);
            tentacle.pullPlayerToAnchor();
        }
    }

    @SubscribeEvent
    public static void onCapturedMobAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof net.minecraft.world.entity.player.Player owner)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(owner.level(), owner);
        if (tentacle == null || !tentacle.isHoldingTarget() || tentacle.victim() != attacker) return;
        event.setCanceled(true);
        tentacle.damageWeakPoint(event.getSource(), event.getAmount());
    }
}