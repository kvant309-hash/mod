package ru.example.granatomet;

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
        if (player.level().isClientSide || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())
                || !player.isUsingItem()) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);

        // Shift+LMB deliberately attacks the weak point. Plain LMB while a tether
        // exists always reels in, regardless of which ordinary entity is under cursor.
        if (event.getTarget() instanceof SourRibbonsHitbox && player.isShiftKeyDown()) return;
        if (tentacle != null && tentacle.isHoldingTarget()) {
            event.setCanceled(true);
            tentacle.pullTarget();
            return;
        }
        if (tentacle != null && tentacle.isLatched()) {
            event.setCanceled(true);
            tentacle.pullPlayerToAnchor();
            return;
        }
        if (event.getTarget() instanceof SourRibbonsHitbox) return;
        if (event.getTarget() instanceof net.minecraft.world.entity.LivingEntity target) {
            event.setCanceled(true);
            MagicDamage.hurt(target, player.level(), player, player, 9.0F);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        var player = event.getEntity();
        if (player.level().isClientSide
                || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())
                || !player.isUsingItem()) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);
        if (tentacle == null) return;
        if (tentacle.isLatched()) {
            event.setCanceled(true);
            tentacle.pullPlayerToAnchor();
        } else if (tentacle.isHoldingTarget()) {
            event.setCanceled(true);
            tentacle.pullTarget();
        }
    }
}
