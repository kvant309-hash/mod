package ru.example.granatomet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public class DagonUpgradeEffects {
 @SubscribeEvent public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
   if (!(event.getCrafting().getItem() instanceof DagonItem)) return;
   int tier = DagonItem.getLevel(event.getCrafting());
   if (!(event.getEntity().level() instanceof ServerLevel level)) return;
   var p = event.getEntity();
   if (tier <= 3) {
     level.sendParticles(ParticleTypes.FLAME,p.getX(),p.getY()+1,p.getZ(),180,1.2,1.0,1.2,0.04);
     level.sendParticles(ParticleTypes.LAVA,p.getX(),p.getY()+1,p.getZ(),35,0.8,0.8,0.8,0.02);
   } else {
     level.sendParticles(ParticleTypes.FLAME,p.getX(),p.getY()+1,p.getZ(),220,1.3,1.0,1.3,0.04);
     level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,p.getX(),p.getY()+1,p.getZ(),90,0.8,1.0,0.8,0.02);
     LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
     if (bolt != null) { bolt.moveTo(p.getX(),p.getY(),p.getZ()); bolt.setVisualOnly(true); level.addFreshEntity(bolt); }
   }
 }
}
