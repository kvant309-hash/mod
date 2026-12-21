package ru.example.granatomet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class CooldownToggle {
    private static final String KEY = "granatomet_disable_cooldowns";
    private CooldownToggle() {}
    public static boolean disabled(Player player) { return player.getPersistentData().getBoolean(KEY); }
    public static boolean isOnCooldown(Player player, Item item) { return !disabled(player) && player.getCooldowns().isOnCooldown(item); }
    public static void addCooldown(Player player, Item item, int ticks) {
        if (disabled(player)) return;
        ItemStack held = player.getMainHandItem().is(item) ? player.getMainHandItem()
                : player.getOffhandItem().is(item) ? player.getOffhandItem() : ItemStack.EMPTY;
        player.getCooldowns().addCooldown(item, SusloManager.getEffectiveCooldownTicks(ticks, held, player));
    }
    private static java.util.List<Item> cooldownItems() {
        return java.util.List.of(GranatometMod.DAGON.get(), GranatometMod.DAGON_II.get(), GranatometMod.DAGON_III.get(),
                GranatometMod.DAGON_IV.get(), GranatometMod.DAGON_V.get(), GranatometMod.MEAT_HOOK.get(),
                GranatometMod.PSI_AMULET.get(), GranatometMod.SOUR_RIBBONS.get(), GranatometMod.WITHER_STAFF.get(), GranatometMod.STAFF_OF_EXTINCTION.get(),
                GranatometMod.GRANATOMET.get(), GranatometMod.MALACHITE_GRANATOMET.get(),
                GranatometMod.DUNE_SABRE.get(), GranatometMod.INTELLIGENT_BLADE.get(), GranatometMod.SERENADE.get(), GranatometMod.LIVING_FIRECRACKERS.get(),
                GranatometMod.MEGAGANDON.get(), GranatometMod.MALACHITE_GLOVE.get(), GranatometMod.END_DAGGER.get(),
                GranatometMod.MALACHITE_AXE.get(), GranatometMod.MANAGAWK.get(), GranatometMod.MANAGAN.get(),
                GranatometMod.INFERNO_BLADE.get(), GranatometMod.FINSKIY_ICE.get());
    }
    private static void clearAll(Player player, boolean syncClient) {
        LivingFirecrackersItem.clearCooldowns(player);
        player.getPersistentData().putLong("SerenadeDashCooldownUntil", 0L);
        player.getPersistentData().putBoolean("SerenadeDashUsed", false);
        for (Item item : cooldownItems()) {
            player.getCooldowns().removeCooldown(item);
            if (syncClient && player instanceof ServerPlayer serverPlayer)
                serverPlayer.connection.send(new ClientboundCooldownPacket(item, 0));
        }
    }
    @SubscribeEvent public static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("minuswtf").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            boolean next = !disabled(player);
            player.getPersistentData().putBoolean(KEY, next);
            if (next) clearAll(player, true);
            ctx.getSource().sendSuccess(() -> Component.literal(next ? "Перезарядки отключены." : "Перезарядки включены."), false);
            return 1;
        }));
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide && disabled(event.player)) clearAll(event.player, false);
    }
}
