package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

public class DelayedDamageClockItem extends Item {
    private static final String KEY = "GranatometDelayedDamage";
    private static final String REPLAY = "GranatometReplayingDamage";
    public DelayedDamageClockItem(Properties properties) { super(properties); }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
            List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.literal("Curios: слот «ожерелье»").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("35% полученного урона откладывается на 7 секунд").withStyle(ChatFormatting.GRAY));
    }

    @Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void onHurt(LivingHurtEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                    || player.getPersistentData().getBoolean(REPLAY)
                    || !CuriosCompat.hasItem(player, "necklace", GranatometMod.DELAYED_DAMAGE_CLOCK.get())) return;
            float original = event.getAmount();
            if (original <= 0.0F) return;
            event.setAmount(original * 0.65F);
            long now = player.level().getGameTime();
            long firstDue = ((now / 20L) + 1L) * 20L;
            ListTag list = player.getPersistentData().getList(KEY, 10);
            for (int i = 0; i < 7; i++) {
                CompoundTag entry = new CompoundTag();
                entry.putLong("Due", firstDue + i * 20L);
                entry.putFloat("Damage", original * 0.05F);
                list.add(entry);
            }
            player.getPersistentData().put(KEY, list);
        }

        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
            Player player = event.player;
            ListTag list = player.getPersistentData().getList(KEY, 10);
            if (list.isEmpty()) return;
            long now = player.level().getGameTime();
            float dueDamage = 0.0F;
            ListTag remaining = new ListTag();
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                if (entry.getLong("Due") <= now) dueDamage += entry.getFloat("Damage");
                else remaining.add(entry.copy());
            }
            player.getPersistentData().put(KEY, remaining);
            if (dueDamage > 0.0F && player.isAlive()) {
                player.getPersistentData().putBoolean(REPLAY, true);
                player.hurt(player.damageSources().generic(), dueDamage);
                player.getPersistentData().remove(REPLAY);
            }
        }
    }
}
