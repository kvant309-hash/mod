package ru.example.granatomet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class MalachiteWeaponEvents{
 private MalachiteWeaponEvents(){}
 @SubscribeEvent public static void onAxeHit(LivingHurtEvent e){
  if(!(e.getSource().getEntity() instanceof Player p)||p.level().isClientSide)return;
  ItemStack s=p.getMainHandItem();if(!(s.getItem() instanceof MalachiteAxeItem))return;
  var tag=s.getOrCreateTag();String id=e.getEntity().getStringUUID();
  int streak=tag.getString("MalachiteAxeLastTarget").equals(id)?tag.getInt("MalachiteAxeStreak")+1:0;
  streak=Math.min(25,streak);tag.putString("MalachiteAxeLastTarget",id);tag.putInt("MalachiteAxeStreak",streak);
  e.setAmount(e.getAmount()*(1.0F+0.02F*streak));
 }
}
