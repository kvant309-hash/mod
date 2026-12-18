package ru.example.granatomet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class EndDaggerEvents {
    private static final String CD="EndDaggerStealthUntil", ACTIVE="EndDaggerStealthed";
    private EndDaggerEvents(){}
    private static boolean hasDagger(Player p){return p.getMainHandItem().getItem() instanceof EndDaggerItem||p.getOffhandItem().getItem() instanceof EndDaggerItem;}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||e.player.level().isClientSide)return;
        Player p=e.player;boolean active=hasDagger(p)&&p.isCrouching()&&p.level().getGameTime()>=p.getPersistentData().getLong(CD);
        if(active){p.getPersistentData().putBoolean(ACTIVE,true);p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,3,0,true,false,false));
            if(p.level() instanceof net.minecraft.server.level.ServerLevel l){for(Mob m:l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(32),m->m.getTarget()==p))m.setTarget(null);
                for(int i=0;i<6;i++){double a=i*Math.PI/3+p.tickCount*.12;l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,p.getX()+Math.cos(a)*.7,p.getY()+.25+(i%3)*.4,p.getZ()+Math.sin(a)*.7,1,.04,.05,.04,.002);}}
        }else if(p.getPersistentData().getBoolean(ACTIVE)){p.getPersistentData().remove(ACTIVE);p.removeEffect(MobEffects.INVISIBILITY);}
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e){
        if(!(e.getSource().getEntity() instanceof Player p)||e.getSource().getDirectEntity()!=p||p.level().isClientSide||!hasDagger(p)||!p.isCrouching()||!p.getPersistentData().getBoolean(ACTIVE))return;
        float boosted=e.getAmount()*2.5F;
        if(e.getEntity().getHealth()<=boosted)e.getEntity().getPersistentData().putUUID("EndDaggerStealthKiller",p.getUUID());
        e.setAmount(boosted);
        p.getPersistentData().putLong(CD,p.level().getGameTime()+200);p.getPersistentData().remove(ACTIVE);p.removeEffect(MobEffects.INVISIBILITY);
    }
    @SubscribeEvent public static void xp(LivingExperienceDropEvent e){
        if(e.getAttackingPlayer()!=null&&e.getEntity().getPersistentData().hasUUID("EndDaggerStealthKiller")
                &&e.getEntity().getPersistentData().getUUID("EndDaggerStealthKiller").equals(e.getAttackingPlayer().getUUID())){
            e.setDroppedExperience(e.getDroppedExperience()*2);e.getEntity().getPersistentData().remove("EndDaggerStealthKiller");
        }
    }
}