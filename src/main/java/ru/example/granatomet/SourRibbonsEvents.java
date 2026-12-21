package ru.example.granatomet;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class SourRibbonsEvents {
 private SourRibbonsEvents(){}
 @SubscribeEvent public static void onAttack(AttackEntityEvent event){
  var player=event.getEntity();
  if(player.level().isClientSide)return;
  SourRibbonsEntity tentacle=SourRibbonsEntity.findOwned(player.level(),player);
  if(tentacle!=null && tentacle.isHoldingTarget() && event.getTarget()==tentacle.victim()){
   event.setCanceled(true); tentacle.pullTarget();
  }
 }
}