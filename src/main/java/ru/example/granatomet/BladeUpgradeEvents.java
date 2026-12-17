package ru.example.granatomet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
            for(LivingEntity other:attacker.level().getEntitiesOfClass(LivingEntity.class,area,e->e!=attacker&&e!=primary&&e.isAlive()&&!e.isAlliedTo(attacker))){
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
        int id=player.getPersistentData().getInt("MegaDashId");
        for(LivingEntity target:player.level().getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().inflate(0.8D),
                e->e!=player&&e.isAlive()&&!e.isAlliedTo(player)&&e.getPersistentData().getInt("MegaLastDashId")!=id)){
            target.getPersistentData().putInt("MegaLastDashId",id);target.invulnerableTime=0;
            player.getPersistentData().putBoolean("MegaConeProcessing",true);
            try { target.hurt(player.damageSources().playerAttack(player),
                    (float)player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)); }
            finally { player.getPersistentData().remove("MegaConeProcessing"); }
        }
    }
}
