package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class IntelligentBladeEvents {
    private IntelligentBladeEvents() {}

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide) return;
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof IntelligentBladeItem)) return;
        boolean offhand = false;
        String path = EntityType.getKey(event.getEntity().getType()).getPath();
        CompoundTag tag = held.getOrCreateTag();
        if (isDesertMob(path)) {
            int kills = tag.getInt("DesertGroupKills") + 1;
            tag.putInt("DesertGroupKills", kills);
            tag.putString("KillHudGroup", "desert");
            tag.putInt("KillHudTicks", 100);
            if (kills >= 100) transform(player, held, offhand, GranatometMod.DUNE_SABRE.get());
        } else if (isRoyalMob(path)) {
            int kills = tag.getInt("RoyalGroupKills") + 1;
            tag.putInt("RoyalGroupKills", kills);
            tag.putString("KillHudGroup", "royal");
            tag.putInt("KillHudTicks", 100);
            if (kills >= 100) transform(player, held, offhand, GranatometMod.SERENADE.get());
        } else if (isPurebloodMob(path)) {
            int kills = tag.getInt("PurebloodGroupKills") + 1;
            tag.putInt("PurebloodGroupKills", kills);
            tag.putString("KillHudGroup", "pureblood");
            tag.putInt("KillHudTicks", 100);
            if (kills >= 100) transform(player, held, offhand, GranatometMod.ARTER.get());
        }
    }


    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        ItemStack held = event.player.getMainHandItem();
        if (!(held.getItem() instanceof IntelligentBladeItem)) held = event.player.getOffhandItem();
        if (!(held.getItem() instanceof IntelligentBladeItem) || !held.hasTag()) return;
        CompoundTag tag = held.getTag();
        int ticks = tag.getInt("KillHudTicks");
        if (ticks > 0) tag.putInt("KillHudTicks", ticks - 1);
    }
    private static boolean isDesertMob(String path) {
        return path.equals("cadavr") || path.equals("cadaver") || path.equals("rabbit") || path.equals("skeleton");
    }
    private static boolean isRoyalMob(String path) {
        return path.equals("pillager") || path.equals("vindicator") || path.equals("witch")
                || path.equals("vex") || path.equals("evoker") || path.equals("ravager");
    }
    private static boolean isPurebloodMob(String path) {
        return path.equals("villager") || path.equals("iron_golem") || path.equals("player");
    }
    private static void transform(Player player, ItemStack old, boolean offhand, net.minecraft.world.item.Item result) {
        ItemStack replacement = new ItemStack(result);
        if (old.hasTag()) replacement.setTag(old.getTag().copy());
        if (!replacement.hasCustomHoverName()) {
            replacement.setHoverName(net.minecraft.network.chat.Component.translatable(result.getDescriptionId())
                    .withStyle(net.minecraft.ChatFormatting.RED));
        }
        replacement.setDamageValue(Math.min(old.getDamageValue(), Math.max(0, replacement.getMaxDamage() - 1)));
        if (offhand) player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, replacement);
        else player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, replacement);
        player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.15F);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    result == GranatometMod.DUNE_SABRE.get() ? "Разумный клинок стал Саблей дюн!"
                    : result == GranatometMod.SERENADE.get() ? "Разумный клинок стал Серенадой!"
                    : "Разумный клинок стал Артером!"));
        }
    }
}
