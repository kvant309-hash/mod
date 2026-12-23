package ru.example.granatomet;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class NuclearFirecrackerEvents {
    private NuclearFirecrackerEvents() {}
    @SubscribeEvent
    public static void onNuclearExplosion(ExplosionEvent.Detonate event) {
        Entity exploder = event.getExplosion().getExploder();
        if (exploder instanceof NuclearFirecrackerEntity
                || (exploder != null && exploder.getPersistentData().getBoolean("LivingFirecrackerCreeperBlast"))
                || (exploder instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity
                && exploder.getPersistentData().getBoolean("LivingFirecrackerVisualOnly")))
            event.getAffectedEntities().clear();
    }
}
