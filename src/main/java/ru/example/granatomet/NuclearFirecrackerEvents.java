package ru.example.granatomet;

import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class NuclearFirecrackerEvents {
    private NuclearFirecrackerEvents() {}
    @SubscribeEvent
    public static void onNuclearExplosion(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getExploder() instanceof NuclearFirecrackerEntity)
            event.getAffectedEntities().clear();
    }
}
