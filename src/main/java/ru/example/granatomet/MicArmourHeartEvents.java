package ru.example.granatomet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class MicArmourHeartEvents {
 public static final String VOLUME_KEY="GranatometMicVolume";public static final String VOLUME_TICK_KEY="GranatometMicVolumeTick";
 private MicArmourHeartEvents(){}
 public static float getMicVolume(ServerPlayer player){long last=player.getPersistentData().getLong(VOLUME_TICK_KEY);if(player.level().getGameTime()-last>10L)return 0.0F;return Math.max(0.0F,Math.min(1.0F,player.getPersistentData().getFloat(VOLUME_KEY)));}
 public static void tickAbility(ServerPlayer player,ItemStack stack,float volume,int elapsed){
  if(elapsed%20==0){if(!SusloManager.trySpend(player,30.0D,stack)){player.stopUsingItem();return;}stack.hurtAndBreak(2,player,p->p.broadcastBreakEvent(player.getUsedItemHand()));}
  switch(MicArmourHeartItem.getPreset(stack)){case 1->tickEarthquake(player,volume,elapsed);case 2->tickHealing(player,volume,elapsed);default->tickMadkid(player,volume,elapsed);}
  // Each one-second ability pulse consumes the loudest sample accumulated since the previous pulse.
  if(elapsed%20==0)player.getPersistentData().putFloat(VOLUME_KEY,0.0F);
 }
 private static void tickMadkid(ServerPlayer player,float volume,int elapsed){
  double radius=1.0D+31.0D*volume;float dps=1.0F+9.0F*volume;ServerLevel level=(ServerLevel)player.level();
  for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
          entity -> entity != player && entity.isAlive()
                  && (entity instanceof Enemy || (entity instanceof Mob mob && mob.getTarget() == player)))) {
   if(target.distanceToSqr(player)>radius*radius)continue;
   if(elapsed%10==0)target.addEffect(new MobEffectInstance(MobEffects.CONFUSION,40,4,true,true,true));
   if(elapsed%20==0)MagicDamage.hurt(target,level,player,player,target.getType()==EntityType.WARDEN?dps*2.0F:dps);
  }
 }
 private static void tickEarthquake(ServerPlayer player,float volume,int elapsed){
  ServerLevel level=(ServerLevel)player.level();double radius=1.0D+15.0D*volume;float dps=1.0F+14.0F*volume;
  double waveRadius=1.0D+(radius-1.0D)*((elapsed%60)/60.0D);
  for(LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().inflate(radius),e->e!=player&&e.isAlive())){
   double distance=target.distanceTo(player);if(distance<0.75D||distance>radius)continue;
   if(elapsed%20==0)MagicDamage.hurt(target,level,player,player,dps);
   if(target instanceof Mob mob&&elapsed%4==0&&Math.abs(distance-waveRadius)<1.1D){var motion=mob.getDeltaMovement();mob.setDeltaMovement(motion.x,0.12D+volume*0.95D,motion.z);mob.hasImpulse=true;mob.hurtMarked=true;}
  }
  if(elapsed%2==0){
   emitEarthquakeWave(level,player,volume,waveRadius);float shake=0.08F+volume*8.4F;double view=radius+3.0D;
   for(ServerPlayer viewer:level.players())if(viewer.distanceToSqr(player)<=view*view)SusloNetwork.sendMicShake(viewer,shake);
  }
 }
 private static void emitEarthquakeWave(ServerLevel level,ServerPlayer player,float volume,double radius){
  BlockPos center=player.blockPosition();double phase=player.tickCount*0.19D;
  for(int i=0;i<8;i++){
   double angle=phase+Math.PI*2.0D*i/8.0D;int x=net.minecraft.util.Mth.floor(player.getX()+Math.cos(angle)*radius);int z=net.minecraft.util.Mth.floor(player.getZ()+Math.sin(angle)*radius);
   if(x==center.getX()&&z==center.getZ())continue;
   BlockPos pos=null;
   for(int dy=1;dy<=4;dy++){
    BlockPos candidate=new BlockPos(x,center.getY()-dy,z);
    BlockState candidateState=level.getBlockState(candidate);
    if(!candidateState.isAir()&&candidateState.getFluidState().isEmpty()){pos=candidate;break;}
   }
   if(pos==null||level.getBlockEntity(pos)!=null)continue;
   BlockState state=level.getBlockState(pos);
   level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,state),x+0.5D,pos.getY()+0.8D,z+0.5D,3,0.08D,0.05D,0.08D,0.15D+volume*2.65D);
  }
  level.sendParticles(ParticleTypes.CLOUD,player.getX(),player.getY()+0.08D,player.getZ(),2,radius*0.35D,0.02D,radius*0.35D,0.02D+volume*0.15D);
 }
 private static void tickHealing(ServerPlayer player,float volume,int elapsed){
  double radius=1.0D+19.0D*volume;float heal=1.0F+5.0F*volume;ServerLevel level=(ServerLevel)player.level();
  for(LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().inflate(radius),LivingEntity::isAlive)){
   if(target.distanceToSqr(player)>radius*radius)continue;
   if(elapsed%10==0)target.addEffect(new MobEffectInstance(GranatometMod.EUPHORIA.get(),45,9,true,true,true));
   if(elapsed%20==0)target.heal(heal);
  }
 }
 @SubscribeEvent public static void onMicMelee(LivingHurtEvent event){
  if(event.getEntity().level().isClientSide||MagicDamage.isMagic(event.getSource()))return;
  if(!(event.getSource().getEntity() instanceof Player attacker)||!(attacker.getMainHandItem().getItem() instanceof MicArmourHeartItem))return;
  event.setCanceled(true);MagicDamage.hurt(event.getEntity(),event.getEntity().level(),attacker,attacker,4.0F);
 }
 @SubscribeEvent public static void onNauseatedTick(LivingEvent.LivingTickEvent event){
  LivingEntity entity=event.getEntity();if(entity.level().isClientSide||!(entity.level() instanceof ServerLevel level)||entity.tickCount%2!=0)return;
  MobEffectInstance nausea=entity.getEffect(MobEffects.CONFUSION);if(nausea==null)return;int amp=Math.max(0,nausea.getAmplifier());
  int count=2+amp*2;double spread=0.018D+Math.min(9,amp)*0.004D;
  Vec3 look=entity.getLookAngle().normalize();
  double x=entity.getX()+look.x*0.28D,y=entity.getY()+entity.getBbHeight()*0.88D+look.y*0.28D,z=entity.getZ()+look.z*0.28D;
  // Slime-ball item particles are visibly green; their normal particle physics adds downward gravity.
  level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(Items.SLIME_BALL)),x,y,z,count,
          look.x*0.22D-spread,look.y*0.22D-0.025D-spread,look.z*0.22D-spread,0.72D+Math.min(9,amp)*0.035D);
 }
}
