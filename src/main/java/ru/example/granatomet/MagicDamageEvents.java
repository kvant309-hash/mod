package ru.example.granatomet;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class MagicDamageEvents {
    private MagicDamageEvents() {}

    @SubscribeEvent
    public static void onMobJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof net.minecraft.world.entity.LivingEntity living)
                || living instanceof Player) return;
        if (!living.getAttributes().hasAttribute(GranatometMod.MAGIC_RESISTANCE.get())) {
            living.getAttributes().registerAttribute(GranatometMod.MAGIC_RESISTANCE.get()).setBaseValue(0.20D);
        }
    }

    @SubscribeEvent
    public static void onMagicDamage(LivingHurtEvent event) {
        if (!MagicDamage.isMagic(event.getSource()) || event.getAmount() <= 0.0F) return;
        if (event.getSource().getEntity() instanceof Player attacker
                && !attacker.level().isClientSide
                && net.minecraftforge.fml.ModList.get().isLoaded("curios")
                && CuriosCompat.hasItem(attacker, "head", GranatometMod.FIRST_SORCERER_REGALIA.get())) {
            event.setAmount(event.getAmount() * 1.25F);
        }
        if (!(event.getEntity() instanceof Player)) {
            var resistance = event.getEntity().getAttribute(GranatometMod.MAGIC_RESISTANCE.get());
            if (resistance == null) {
                resistance = event.getEntity().getAttributes().registerAttribute(GranatometMod.MAGIC_RESISTANCE.get());
                resistance.setBaseValue(0.20D);
            }
            double value = Math.max(0.0D, Math.min(1.0D, resistance.getValue()));
            event.setAmount((float)(event.getAmount() * (1.0D - value)));
        }
    }
}
