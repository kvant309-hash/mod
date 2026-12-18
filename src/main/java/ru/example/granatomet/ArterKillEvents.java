package ru.example.granatomet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class ArterKillEvents {
    private ArterKillEvents() {}
    @SubscribeEvent public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim=event.getEntity();
        var source=event.getSource();
        Player killer=source.getEntity() instanceof Player p ? p : null;
        int meatLevel=0;
        if (source.getDirectEntity() instanceof ArterProjectile projectile) meatLevel=projectile.meatMountainLevel();
        if (killer != null) {
            ItemStack main=killer.getMainHandItem(), off=killer.getOffhandItem();
            if (source.getDirectEntity()==killer && main.getItem() instanceof ArterItem) ArterItem.recordMeleeKill(main);
            else if (source.getDirectEntity()==killer && off.getItem() instanceof ArterItem) ArterItem.recordMeleeKill(off);
            if (meatLevel==0) {
                int a=EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.MEAT_MOUNTAIN.get(),main);
                int b=EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.MEAT_MOUNTAIN.get(),off);
                meatLevel=Math.max(a,b);
            }
            if (meatLevel>0) healOverMax(killer,victim,meatLevel);
        }
    }
    private static void healOverMax(Player player, LivingEntity victim, int level) {
        float heal=victim.getMaxHealth()*(0.05F*level);
        float cap=player.getMaxHealth()*(0.25F*level);
        float normal=Math.min(player.getMaxHealth()-player.getHealth(),heal);
        if(normal>0) player.heal(normal);
        float extra=Math.max(0.0F,heal-normal);
        player.setAbsorptionAmount(Math.min(cap,player.getAbsorptionAmount()+extra));
    }
}
