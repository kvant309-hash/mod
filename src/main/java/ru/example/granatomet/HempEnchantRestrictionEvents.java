package ru.example.granatomet;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.enchanting.EnchantItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashSet;
import java.util.Set;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class HempEnchantRestrictionEvents {
 private HempEnchantRestrictionEvents(){}
 private static Set<Enchantment> family(){return Set.of(GranatometMod.SUSLYARI.get(),GranatometMod.ASUSLAN.get(),GranatometMod.SUSLOEMKOST.get());}
 @SubscribeEvent public static void onAnvil(AnvilUpdateEvent event){
  var left=EnchantmentHelper.getEnchantments(event.getLeft());
  var right=EnchantmentHelper.getEnchantments(event.getRight());
  boolean hasFamily=family().stream().anyMatch(e->left.containsKey(e)||right.containsKey(e));
  if(!hasFamily)return;
  if(!(event.getLeft().getItem() instanceof HempArmorItem)){event.setCanceled(true);return;}
  var merged=new java.util.HashMap<>(left);
  right.forEach((e,l)->merged.merge(e,l,Math::max));
  long count=family().stream().filter(merged::containsKey).count();
  if(count>2)event.setCanceled(true);
 }
 @SubscribeEvent public static void onEnchant(EnchantItemEvent event){
  if(!(event.getItem().getItem() instanceof HempArmorItem))return;
  Set<Enchantment> present=new HashSet<>(EnchantmentHelper.getEnchantments(event.getItem()).keySet());
  present.addAll(event.getEnchantsToAdd().keySet());
  if(family().stream().filter(present::contains).count()>2)event.setCanceled(true);
 }
}
