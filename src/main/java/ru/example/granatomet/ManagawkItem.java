package ru.example.granatomet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;
public class ManagawkItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
 public ManagawkItem(Properties p){super(Tiers.DIAMOND,11,-2.4F,p.durability(2280));}
 @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){ItemStack s=p.getItemInHand(h);p.startUsingItem(h);return InteractionResultHolder.consume(s);}
 @Override public int getUseDuration(ItemStack s){return 72000;}
 @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining){
  if(level.isClientSide||!(entity instanceof Player player))return;
  int elapsed=72000-remaining;
  int interval=SusloManager.getEffectiveCooldownTicks(4,stack,player);
  if(elapsed>0&&elapsed%interval==0){
   if(!SusloManager.trySpend(player,6.0D,stack)){player.stopUsingItem();return;}
   ThrownWeaponProjectile projectile=new ThrownWeaponProjectile(GranatometMod.THROWN_WEAPON.get(),level);
   projectile.setOwner(player);projectile.setMode(true);projectile.setDamage(8.0F);
   projectile.setPos(player.getX(),player.getEyeY()-0.1D,player.getZ());
   projectile.shootFromRotation(player,player.getXRot(),player.getYRot(),0.0F,1.0F,0.03F);
   level.addFreshEntity(projectile);
   if(level instanceof net.minecraft.server.level.ServerLevel server){
    var dust=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.66F,0.94F,0.66F),0.4F);
    server.sendParticles(dust,player.getX(),player.getEyeY()-0.1D,player.getZ(),8,0.12D,0.12D,0.12D,0.01D);
   }
   stack.hurtAndBreak(1,player,p->p.broadcastBreakEvent(hands(player)));
  }
 }
 private static InteractionHand hands(Player p){return p.getUsedItemHand();}
 @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
  target.addEffect(new MobEffectInstance(MobEffects.CONFUSION,80,0));
  target.addEffect(new MobEffectInstance(MobEffects.POISON,80,1));
  return super.hurtEnemy(stack,target,attacker);
 }
 @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
  super.appendHoverText(s,l,t,f);
  t.add(Component.literal("Урон ближней атаки: 12 · скорость атаки: как у меча").withStyle(ChatFormatting.GOLD));
  t.add(Component.literal("Удар: отравление II и тошнота на 4 сек.").withStyle(ChatFormatting.GRAY));
  t.add(Component.literal("ПКМ: топоры каждые 0,2 сек. · 8 магического урона · дальность 10 блоков.").withStyle(ChatFormatting.DARK_GREEN));
  t.add(Component.literal("Расход: 6 сусла за топор.").withStyle(ChatFormatting.GRAY));
 }
}
