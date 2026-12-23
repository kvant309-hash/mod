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
        MagicResistance.ensure(mob);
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
        if (attacker != null && !attacker.level().isClientSide && net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            int udav = CuriosCompat.countItem(attacker, "ring", GranatometMod.UDAV_RING.get());
            int yosyp = CuriosCompat.countItem(attacker, "ring", GranatometMod.YOSYP_RING.get());
            double multiplier = Math.pow(0.92D, udav) * Math.pow(1.07D, yosyp);
            event.setAmount((float)(event.getAmount() * multiplier));
        }
        if (event.getEntity() instanceof Mob mob) {
            double resistance = MagicResistance.get(mob);
            event.setAmount((float)(event.getAmount() * (1.0D - resistance)));
        }
    }
}
