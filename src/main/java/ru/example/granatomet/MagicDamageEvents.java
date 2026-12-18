package ru.example.granatomet;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class MagicDamageEvents {
    private MagicDamageEvents() {}

    @SubscribeEvent
    public static void onMobJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob)) return;
        if (!mob.getAttributes().hasAttribute(GranatometMod.MAGIC_RESISTANCE.get())) {
            mob.getAttributes().registerAttribute(GranatometMod.MAGIC_RESISTANCE.get()).setBaseValue(0.20D);
        }
    }

    @SubscribeEvent
    public static void onMagicDamage(LivingHurtEvent event) {
        if (!MagicDamage.isMagic(event.getSource()) || event.getAmount() <= 0.0F) return;
        Player attacker = MagicDamage.getAttacker(event.getSource());
        if (attacker != null && !attacker.level().isClientSide
                && net.minecraftforge.fml.ModList.get().isLoaded("curios")
                && CuriosCompat.hasItem(attacker, "head", GranatometMod.FIRST_SORCERER_REGALIA.get())) {
            event.setAmount(event.getAmount() * 1.25F);
        }
        if (event.getEntity() instanceof Mob mob) {
            var resistance = mob.getAttribute(GranatometMod.MAGIC_RESISTANCE.get());
            if (resistance == null) {
                resistance = mob.getAttributes().registerAttribute(GranatometMod.MAGIC_RESISTANCE.get());
                resistance.setBaseValue(0.20D);
            }
            double value = Math.max(0.0D, Math.min(1.0D, resistance.getValue()));
            event.setAmount((float)(event.getAmount() * (1.0D - value)));
        }
    }
}
