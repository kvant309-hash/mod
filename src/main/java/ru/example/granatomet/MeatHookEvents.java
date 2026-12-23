package ru.example.granatomet;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class MeatHookEvents {
    private MeatHookEvents() {}

    // The chain is intentionally left in the slot where launch replaced the hook:
    // offhand launches keep it in offhand; main-hand launches leave it in that inventory slot.
    // Moving it back into the active hand every tick caused hotbar switching to relocate it.

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        ItemStack tossed = event.getEntity().getItem();
        if (player.level().isClientSide || !tossed.is(GranatometMod.HOOK_CHAIN.get())) return;

        boolean hookInFlight = !player.level().getEntitiesOfClass(
                MeatHookProjectile.class, player.getBoundingBox().inflate(32.0D),
                projectile -> projectile.isAlive() && projectile.isOwnedBy(player)).isEmpty();
        if (hookInFlight) {
            // ItemTossEvent is fired after the stack was split from the inventory.
            // Cancel the world drop and put that exact stack back, preventing the
            // placeholder chain from being duplicated when the hook returns.
            event.setCanceled(true);
            ItemStack refund = tossed.copy();
            if (!player.getInventory().add(refund)) {
                if (player.getMainHandItem().isEmpty()) player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, refund);
                else if (player.getOffhandItem().isEmpty()) player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, refund);
                // The toss normally leaves an empty inventory slot, so this is only
                // a defensive fallback for unusual full-inventory states.
            }
        }
    }
}
