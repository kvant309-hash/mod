package ru.example.granatomet;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SuslovarEvents {
    private SuslovarEvents() {}
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getSource().getDirectEntity() != event.getSource().getEntity()) return;
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        int mainLevel = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLOVAR.get(), main);
        int offLevel = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLOVAR.get(), off);
        double damage = event.getAmount();
        double bonus = SusloManager.getAsuslanDamageBonus(player);
        if (bonus > 0.0D) {
            damage *= 1.0D + bonus / 100.0D;
            event.setAmount((float) damage);
        }
        SusloManager.restoreFromDamageLevel(player, (float) damage, Math.max(mainLevel, offLevel));
    }
}
