package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import java.util.Optional;
import java.util.UUID;

public class MalachiteDecoyEntity extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(MalachiteDecoyEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private int lifetime=160, wander=0;
    private float wanderAngle=0.0F;
    public MalachiteDecoyEntity(EntityType<? extends PathfinderMob> type, Level level){super(type,level);setNoAi(true);setPersistenceRequired();}
    public static AttributeSupplier.Builder createAttributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20.0D).add(Attributes.MOVEMENT_SPEED,0.25D);}
    public static void registerAttributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent event){event.put(GranatometMod.MALACHITE_DECOY.get(),createAttributes().build());}
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(OWNER,Optional.empty());}
    public void setOwner(Player player){entityData.set(OWNER,Optional.of(player.getUUID()));}
    public UUID getOwnerUUID(){return entityData.get(OWNER).orElse(new UUID(0L,0L));}
    @Override public void tick(){
        super.tick();
        if(level().isClientSide)return;
        if(--lifetime<=0){removeCopy();return;}
        Player owner=level().getPlayerByUUID(getOwnerUUID());
        if(owner==null||!owner.isAlive()){removeCopy();return;}
        setShiftKeyDown(owner.isCrouching());setSprinting(owner.isSprinting());setSwimming(owner.isSwimming());
        for(Mob mob:level().getEntitiesOfClass(Mob.class,getBoundingBox().inflate(40.0D)))if(mob.getTarget()==owner)mob.setTarget(this);
        if(++wander%8==0)wanderAngle=random.nextFloat()*(float)(Math.PI*2.0D);
        setDeltaMovement(Math.cos(wanderAngle)*0.16D,getDeltaMovement().y,Math.sin(wanderAngle)*0.16D);
        setYRot((float)Math.toDegrees(-wanderAngle));
        if(onGround()&&random.nextFloat()<0.08F)setDeltaMovement(getDeltaMovement().x,0.42D,getDeltaMovement().z);
        hasImpulse=true;
    }
    private void removeCopy(){
        ServerLevel level=(ServerLevel)level();
        net.minecraft.server.level.ServerPlayer owner=getServer()==null?null:getServer().getPlayerList().getPlayer(getOwnerUUID());
        MalachiteGloveItem.removeDecoy(level,this,owner,true);
    }
    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount){return false;}
    @Override public boolean isPushable(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override protected void dropAllDeathLoot(net.minecraft.world.damagesource.DamageSource source){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("Life",lifetime);tag.putInt("Wander",wander);tag.putFloat("WanderAngle",wanderAngle);tag.putUUID("Owner",getOwnerUUID());}
    @Override protected void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);lifetime=tag.getInt("Life");wander=tag.getInt("Wander");wanderAngle=tag.getFloat("WanderAngle");if(tag.hasUUID("Owner"))entityData.set(OWNER,Optional.of(tag.getUUID("Owner")));}
}