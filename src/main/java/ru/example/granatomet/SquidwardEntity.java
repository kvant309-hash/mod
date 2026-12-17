package ru.example.granatomet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SquidwardEntity extends WaterAnimal implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANIM=SynchedEntityData.defineId(SquidwardEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE=SynchedEntityData.defineId(SquidwardEntity.class,EntityDataSerializers.FLOAT);
    private static final int IDLE=0,SWIM=1;
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private int waitTicks=30, dashTicks;
    private Vec3 dashDirection=Vec3.ZERO;
    private int fleeTicks;

    public SquidwardEntity(EntityType<? extends WaterAnimal> type,Level level){super(type,level);xpReward=3;}
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level){return new WaterBoundPathNavigation(this,level);}
    public static AttributeSupplier.Builder createAttributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,12.0D).add(Attributes.MOVEMENT_SPEED,0.20D).add(Attributes.FOLLOW_RANGE,20.0D);}
    @Override protected void registerGoals(){goalSelector.addGoal(1,new RandomSwimmingGoal(this,0.7D,80));goalSelector.addGoal(2,new RandomLookAroundGoal(this));}
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                                   @Nullable SpawnGroupData spawnData, @Nullable CompoundTag tag) {
        SpawnGroupData data=super.finalizeSpawn(level,difficulty,reason,spawnData,tag);
        String biomePath=level.getBiome(blockPosition()).unwrapKey().map(key->key.location().getPath()).orElse("");
        boolean cold=biomePath.contains("cold")||biomePath.contains("frozen");
        setScaleFactor(cold?1.0F+random.nextFloat():0.7F+random.nextFloat()*0.6F);
        return data;
    }
    public void setScaleFactor(float value){entityData.set(SCALE,value);refreshDimensions();}
    public float getScaleFactor(){return entityData.get(SCALE);}
    @Override public EntityDimensions getDimensions(Pose pose){return super.getDimensions(pose).scale(getScaleFactor());}
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(ANIM,IDLE);entityData.define(SCALE,1.0F);}
    @Override public void tick(){
        super.tick(); if(level().isClientSide)return;
        if(dashTicks>0){
            dashTicks--;setDeltaMovement(dashDirection.scale(1.0D));hasImpulse=true;
            if(level() instanceof net.minecraft.server.level.ServerLevel server && tickCount%1==0)
                server.sendParticles(ParticleTypes.BUBBLE,getX(),getY()+getBbHeight()*0.5D,getZ(),3,0.12D,0.12D,0.12D,0.01D);
            if(dashTicks==0){setDeltaMovement(Vec3.ZERO);waitTicks=30+random.nextInt(50);entityData.set(ANIM,IDLE);}
            return;
        }
        if(fleeTicks>0) fleeTicks--;
        if(waitTicks>0){waitTicks--;entityData.set(ANIM,IDLE);setDeltaMovement(getDeltaMovement().scale(0.75D));return;}
        waitTicks=35+random.nextInt(55);
        entityData.set(ANIM,SWIM);
        float yaw=getYRot()+(random.nextFloat()-0.5F)*110.0F;
        float pitch=(random.nextFloat()-0.5F)*40.0F;
        if(fleeTicks>0){yaw=getYRot();pitch=getXRot();}
        setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);setXRot(pitch);
        dashDirection=Vec3.directionFromRotation(pitch,yaw).normalize();
        dashTicks=4;
    }
    @Override public boolean hurt(DamageSource source,float amount){
        boolean hurt=super.hurt(source,amount);
        if(hurt && !level().isClientSide && source.getEntity()!=null){
            Vec3 away=position().subtract(source.getEntity().position()).normalize();
            if(away.lengthSqr()<0.001D)away=new Vec3(0,0,1);
            float yaw=(float)(Math.toDegrees(Math.atan2(-away.x,away.z)));
            float pitch=(float)(-Math.toDegrees(Math.asin(away.y)));
            setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);setXRot(pitch);
            dashDirection=away;dashTicks=4;fleeTicks=100;waitTicks=0;entityData.set(ANIM,SWIM);
        }
        return hurt;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putFloat("ScaleFactor",getScaleFactor());tag.putInt("WaitTicks",waitTicks);}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);setScaleFactor(tag.contains("ScaleFactor")?tag.getFloat("ScaleFactor"):1.0F);waitTicks=tag.getInt("WaitTicks");}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<>(this,"controller",0,state->state.setAndContinue(
                entityData.get(ANIM)==SWIM?RawAnimation.begin().thenLoop("swim"):RawAnimation.begin().thenLoop("idle"))));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
