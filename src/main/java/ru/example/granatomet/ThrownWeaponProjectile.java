package ru.example.granatomet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;
public class ThrownWeaponProjectile extends Entity {
 private static final EntityDataAccessor<Boolean> MANAGAWK=SynchedEntityData.defineId(ThrownWeaponProjectile.class,EntityDataSerializers.BOOLEAN);
 private UUID ownerId;private float damage=10.0F;private int age;
 public ThrownWeaponProjectile(EntityType<? extends ThrownWeaponProjectile> t,Level l){super(t,l);}
 @Override protected void defineSynchedData(){entityData.define(MANAGAWK,false);}
 public void shootFromRotation(Entity shooter,float pitch,float yaw,float roll,float velocity,float inaccuracy){
  float yawRad=yaw*(float)(Math.PI/180.0D),pitchRad=pitch*(float)(Math.PI/180.0D);
  Vec3 direction=new Vec3(-Math.sin(yawRad)*Math.cos(pitchRad),-Math.sin(pitchRad),Math.cos(yawRad)*Math.cos(pitchRad)).normalize();
  Vec3 spread=new Vec3(level().random.nextGaussian()*0.0075D*inaccuracy*10.0D,level().random.nextGaussian()*0.0075D*inaccuracy*10.0D,level().random.nextGaussian()*0.0075D*inaccuracy*10.0D);
  setDeltaMovement(direction.scale(velocity).add(spread));
  setYRot(yaw);setXRot(pitch);yRotO=yaw;xRotO=pitch;
 }
 public void setOwner(Player p){ownerId=p.getUUID();}
 public void setMode(boolean v){entityData.set(MANAGAWK,v);}
 public void setDamage(float v){damage=v;}
 public boolean isManagawk(){return entityData.get(MANAGAWK);}
 public Player owner(){return ownerId==null?null:level().getPlayerByUUID(ownerId);}
 @Override protected void defineSynchedData(){}
 @Override public void tick(){
  super.tick();age++;Vec3 start=position(),velocity=getDeltaMovement(),end=start.add(velocity);
  if(!level().isClientSide){
   BlockHitResult block=level().clip(new net.minecraft.world.level.ClipContext(start,end,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this));
   if(block.getType()==HitResult.Type.BLOCK){discard();return;}
   Player owner=owner();
   LivingEntity hit=level().getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(0.28D),e->e!=owner&&e.isAlive()&&e.getBoundingBox().inflate(0.12D).clip(start,end).isPresent()).stream().min((a,b)->Double.compare(a.distanceToSqr(start),b.distanceToSqr(start))).orElse(null);
   if(hit!=null){MagicDamage.hurt(hit,level(),owner,this,damage);if(isManagawk())hit.addEffect(new MobEffectInstance(MobEffects.POISON,60,1));discard();return;}
  }
  setPos(end.x,end.y,end.z);double gravity=isManagawk()?0.03D:0.10D;
  setDeltaMovement(velocity.x*0.99D,(velocity.y-gravity)*0.99D,velocity.z*0.99D);
  if(isManagawk()&&level() instanceof ServerLevel server){
   var dust=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.66F,0.94F,0.66F),0.4F);
   Vec3 direction=getDeltaMovement().normalize();
   for(int i=0;i<40;i++){Vec3 point=position().subtract(direction.scale(i*0.05D));server.sendParticles(dust,point.x,point.y,point.z,1,0.0D,0.0D,0.0D,0.0D);}
  }
  if(age>40)discard();
 }
 @Override protected void addAdditionalSaveData(CompoundTag t){if(ownerId!=null)t.putUUID("Owner",ownerId);t.putBoolean("Managawk",isManagawk());t.putFloat("Damage",damage);t.putInt("Age",age);}
 @Override protected void readAdditionalSaveData(CompoundTag t){if(t.hasUUID("Owner"))ownerId=t.getUUID("Owner");entityData.set(MANAGAWK,t.getBoolean("Managawk"));damage=t.getFloat("Damage");age=t.getInt("Age");}
 @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
