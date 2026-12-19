package ru.example.granatomet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;
public class MalachiteAxeItem extends AxeItem implements CooldownEnchantedItem {
 public MalachiteAxeItem(Properties p){super(Tiers.DIAMOND,9.0F,-3.1F,p.durability(1561));}
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  ItemStack stack=player.getItemInHand(hand);
  if(player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
  player.getCooldowns().addCooldown(this,SusloManager.getEffectiveCooldownTicks(60,stack,player));
  if(!level.isClientSide){
   ThrownWeaponProjectile projectile=new ThrownWeaponProjectile(GranatometMod.THROWN_WEAPON.get(),level);
   projectile.setOwner(player);projectile.setMode(false);projectile.setDamage(10.0F);
   projectile.setPos(player.getX(),player.getEyeY()-0.1D,player.getZ());
   projectile.shootFromRotation(player,player.getXRot(),player.getYRot(),0.0F,0.75F,0.04F);
   level.addFreshEntity(projectile);
  }
  return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
 }
 @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
  super.appendHoverText(s,l,t,f);
  t.add(Component.literal("Урон ближней атаки: 10 · скорость атаки: как у топора").withStyle(ChatFormatting.GOLD));
  t.add(Component.literal("ПКМ: бросок на 4 блока, 10 магического урона · перезарядка 3 сек.").withStyle(ChatFormatting.GRAY));
  t.add(Component.literal("Повторные попадания по одной цели: +2% урона, максимум +50%.").withStyle(ChatFormatting.GRAY));
 }
}
