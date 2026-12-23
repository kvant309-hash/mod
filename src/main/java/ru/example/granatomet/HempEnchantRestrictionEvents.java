package ru.example.granatomet;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Set;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class HempEnchantRestrictionEvents {
 private HempEnchantRestrictionEvents(){}
 private static Set<Enchantment> family(){return Set.of(GranatometMod.SUSLYARI.get(),GranatometMod.ASUSLAN.get(),GranatometMod.SUSLOEMKOST.get());}
 @SubscribeEvent public static void onAnvil(AnvilUpdateEvent event){
  if(!(event.getLeft().getItem() instanceof ArmorItem))return;
  var left=EnchantmentHelper.getEnchantments(event.getLeft());
  var right=EnchantmentHelper.getEnchantments(event.getRight());
  var merged=new java.util.HashMap<>(left);
  right.forEach((e,l)->merged.merge(e,l,Math::max));
  long count=family().stream().filter(merged::containsKey).count();
  int limit=event.getLeft().getItem() instanceof HempArmorItem?2:1;
  if(count>limit)event.setCanceled(true);
 }
}
