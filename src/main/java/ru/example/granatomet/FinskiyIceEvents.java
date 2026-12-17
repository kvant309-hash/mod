package ru.example.granatomet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class FinskiyIceEvents {
    private FinskiyIceEvents() {}
    @SubscribeEvent public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || !(event.player.level() instanceof ServerLevel level)) return;
        var player = event.player;
        // The rifle is main-hand only. Undo an offhand swap immediately.
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof FinskiyIceItem) {
            ItemStack returned = offhand.copy();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            if (!player.getInventory().add(returned)) player.drop(returned, false);
        }
        int pending = player.getPersistentData().getInt("FinskiyPendingShots");
        if (pending <= 0 || level.getGameTime() < player.getPersistentData().getLong("FinskiyNextShotAt")) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FinskiyIceItem)) { player.getPersistentData().putInt("FinskiyPendingShots", 0); return; }
        FinskiyIceItem.fireDelayed(level, player, stack);
    }
}
