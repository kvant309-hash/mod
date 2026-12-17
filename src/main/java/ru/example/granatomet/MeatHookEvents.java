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

    @SubscribeEvent
    public static void lockChainWhileHookIsAway(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||event.player.level().isClientSide)return;
        Player player=event.player;
        var hooks=player.level().getEntitiesOfClass(MeatHookProjectile.class,player.getBoundingBox().inflate(128.0D),
                p->p.isAlive()&&p.isOwnedBy(player));
        if(hooks.isEmpty())return;
        InteractionHand launch=hooks.get(0).getLaunchHand();
        ItemStack slot=player.getItemInHand(launch);
        if(!slot.is(GranatometMod.HOOK_CHAIN.get())){
            if(!slot.isEmpty()&&!player.getInventory().add(slot.copy()))player.drop(slot.copy(),false);
            if(player.containerMenu!=null&&player.containerMenu.getCarried().is(GranatometMod.HOOK_CHAIN.get()))
                player.containerMenu.setCarried(ItemStack.EMPTY);
            for(int i=0;i<player.getInventory().items.size();i++)
                if(player.getInventory().items.get(i).is(GranatometMod.HOOK_CHAIN.get()))player.getInventory().items.set(i,ItemStack.EMPTY);
            for(int i=0;i<player.getInventory().offhand.size();i++)
                if(player.getInventory().offhand.get(i).is(GranatometMod.HOOK_CHAIN.get()))player.getInventory().offhand.set(i,ItemStack.EMPTY);
            player.setItemInHand(launch,new ItemStack(GranatometMod.HOOK_CHAIN.get()));
        }
    }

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
