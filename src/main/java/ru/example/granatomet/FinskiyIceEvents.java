package ru.example.granatomet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class FinskiyIceEvents {
    private FinskiyIceEvents() {}

    @SubscribeEvent
    public static void onEquipmentChanged(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
                || player.level().isClientSide
                || player.getPersistentData().getBoolean("FinskiyHandLock")) return;
        player.getPersistentData().putBoolean("FinskiyHandLock", true);
        try {
            if (event.getSlot() == net.minecraft.world.entity.EquipmentSlot.OFFHAND
                    && event.getTo().getItem() instanceof FinskiyIceItem) {
                ItemStack rifle = player.getOffhandItem().copy();
                ItemStack displaced = player.getMainHandItem().copy();
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, rifle);
                if (!displaced.isEmpty() && !player.getInventory().add(displaced)) player.drop(displaced, false);
            } else if (event.getSlot() == net.minecraft.world.entity.EquipmentSlot.MAINHAND
                    && event.getTo().getItem() instanceof FinskiyIceItem && !player.getOffhandItem().isEmpty()) {
                ItemStack displaced = player.getOffhandItem().copy();
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                if (!player.getInventory().add(displaced)) player.drop(displaced, false);
            }
        } finally {
            player.getPersistentData().putBoolean("FinskiyHandLock", false);
        }
    }
    @SubscribeEvent public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || !(event.player.level() instanceof ServerLevel level)) return;
        var player = event.player;
        // The rifle occupies the right hand exclusively: the offhand must remain empty.
        // Also reject attempts to move the rifle itself into the offhand.
        ItemStack offhand = player.getOffhandItem();
        boolean rifleInMainHand = player.getMainHandItem().getItem() instanceof FinskiyIceItem;
        boolean rifleInOffhand = offhand.getItem() instanceof FinskiyIceItem;
        if (rifleInOffhand) {
            ItemStack rifle = offhand.copy();
            ItemStack displaced = player.getMainHandItem().copy();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, rifle);
            if (!displaced.isEmpty() && !player.getInventory().add(displaced)) player.drop(displaced, false);
        } else if (rifleInMainHand && !offhand.isEmpty()) {
            ItemStack displaced = offhand.copy();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            if (!player.getInventory().add(displaced)) player.drop(displaced, false);
        }
        int pending = player.getPersistentData().getInt("FinskiyPendingShots");
        if (pending <= 0 || level.getGameTime() < player.getPersistentData().getLong("FinskiyNextShotAt")) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FinskiyIceItem)) { player.getPersistentData().putInt("FinskiyPendingShots", 0); return; }
        FinskiyIceItem.fireDelayed(level, player, stack);
    }
}
