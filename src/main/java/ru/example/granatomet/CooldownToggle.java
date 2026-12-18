package ru.example.granatomet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
        int rings = CuriosCompat.countItem(player, "ring", GranatometMod.QUICK_SORCERER_RING.get());
        double reduction = Math.min(0.90D, rings * 0.10D);
        if (CuriosCompat.hasItem(player, "head", GranatometMod.FIRST_SORCERER_REGALIA.get()))
            reduction = 1.0D - (1.0D - reduction) * 0.85D;
        player.getCooldowns().addCooldown(item, Math.max(1, (int)Math.ceil(ticks * (1.0D - reduction))));
    }
    private static java.util.List<Item> cooldownItems() {
        return java.util.List.of(GranatometMod.DAGON.get(), GranatometMod.DAGON_II.get(), GranatometMod.DAGON_III.get(),
                GranatometMod.DAGON_IV.get(), GranatometMod.DAGON_V.get(), GranatometMod.MEAT_HOOK.get(),
                GranatometMod.PSI_AMULET.get(), GranatometMod.WITHER_STAFF.get(), GranatometMod.STAFF_OF_EXTINCTION.get(),
                GranatometMod.GRANATOMET.get(), GranatometMod.MALACHITE_GRANATOMET.get(),
                GranatometMod.DUNE_SABRE.get(), GranatometMod.INTELLIGENT_BLADE.get(), GranatometMod.SERENADE.get(),
                GranatometMod.MEGAGANDON.get(), GranatometMod.MALACHITE_GLOVE.get(), GranatometMod.END_DAGGER.get());
    }
    private static void clearAll(Player player, boolean syncClient) {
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
