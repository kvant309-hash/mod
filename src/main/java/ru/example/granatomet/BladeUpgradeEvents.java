package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class BladeUpgradeEvents {
    private BladeUpgradeEvents(){}
    @SubscribeEvent public static void onHurt(LivingHurtEvent event){
        if(!(event.getSource().getEntity() instanceof Player attacker)||attacker.level().isClientSide
                ||!(attacker.getMainHandItem().getItem() instanceof MegagandonItem)
                ||attacker.getPersistentData().getBoolean("MegaConeProcessing"))return;
        LivingEntity primary=event.getEntity();
        Vec3 direction=primary.position().subtract(attacker.position()).normalize();
        if(direction.lengthSqr()<0.001D)return;
        AABB area=primary.getBoundingBox().inflate(5.0D);
        attacker.getPersistentData().putBoolean("MegaConeProcessing",true);
        try{
            for(LivingEntity other:attacker.level().getEntitiesOfClass(LivingEntity.class,area,e->e!=attacker&&e!=primary&&e.isAlive())){
                Vec3 delta=other.position().subtract(primary.position());double dist=delta.length();
                if(dist<=5.0D&&dist>0.01D&&delta.normalize().dot(direction)>=0.8660254D){
                    other.invulnerableTime=0;
                    float damage=(float)(attacker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)*1.5D);
                    other.hurt(attacker.damageSources().playerAttack(attacker),damage);
                }
            }
        }finally{attacker.getPersistentData().remove("MegaConeProcessing");}
    }
    @SubscribeEvent public static void onPlayerTick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||event.player.level().isClientSide)return;
        Player player=event.player;long until=player.getPersistentData().getLong("MegaDashUntil");
        if(until<=player.level().getGameTime()||!(player.getMainHandItem().getItem() instanceof MegagandonItem))return;
        var data=player.getPersistentData();
        int id=data.getInt("MegaDashId");
        double px=data.getDouble("MegaDashPrevX"),py=data.getDouble("MegaDashPrevY"),pz=data.getDouble("MegaDashPrevZ");
        net.minecraft.world.phys.AABB previous=new net.minecraft.world.phys.AABB(px-0.3D,py,pz-0.3D,px+0.3D,py+player.getBbHeight(),pz+0.3D);
        net.minecraft.world.phys.AABB swept=player.getBoundingBox().minmax(previous).inflate(0.45D);
        if (player.level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getY() + 0.5D,
                    player.getZ(), 8, 0.18D, 0.18D, 0.18D, 0.02D);
        }
        for(LivingEntity target:player.level().getEntitiesOfClass(LivingEntity.class,swept,
                e->e!=player&&e.isAlive()&&(!e.getPersistentData().hasUUID("MegaLastDashOwner")
                        ||!e.getPersistentData().getUUID("MegaLastDashOwner").equals(player.getUUID())
                        ||e.getPersistentData().getInt("MegaLastDashId")!=id))){
            target.getPersistentData().putUUID("MegaLastDashOwner",player.getUUID());
            target.getPersistentData().putInt("MegaLastDashId",id);target.invulnerableTime=0;
            data.putBoolean("MegaConeProcessing",true);
            try { target.hurt(player.damageSources().playerAttack(player),
                    (float)player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)); }
            finally { data.remove("MegaConeProcessing"); }
        }
        data.putDouble("MegaDashPrevX",player.getX());
        data.putDouble("MegaDashPrevY",player.getY());
        data.putDouble("MegaDashPrevZ",player.getZ());
    }
}
