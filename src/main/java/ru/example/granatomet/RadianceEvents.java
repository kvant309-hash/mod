package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
public final class RadianceEvents {
    private static final Map<ServerLevel,Map<BlockPos,Long>> LIGHTS=new WeakHashMap<>();
    private RadianceEvents(){}
    @SubscribeEvent public static void onHurt(LivingHurtEvent event){
        if(event.getSource().getEntity() instanceof Player p
                && (p.getMainHandItem().getItem() instanceof RadianceItem || p.getOffhandItem().getItem() instanceof RadianceItem)
                && event.getEntity().getMobType()==MobType.UNDEAD)event.setAmount(event.getAmount()*1.5F);
    }
    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player.level() instanceof ServerLevel level))return;
        Player player=event.player;
        ItemStackCheck:
        {
            var stack=player.getMainHandItem().getItem() instanceof RadianceItem ? player.getMainHandItem() : player.getOffhandItem();
            if(!(stack.getItem() instanceof RadianceItem)||!stack.getOrCreateTag().getBoolean("RadianceActive"))break ItemStackCheck;
            double drainPerSecond = SusloManager.getRegeneration(player) + 2.0D;
            if (!SusloManager.trySpend(player, drainPerSecond / 20.0D, stack)) {
                stack.getOrCreateTag().putBoolean("RadianceActive", false);
                break ItemStackCheck;
            }
            long time=level.getGameTime();
            long pulseStart=stack.getOrCreateTag().getLong("RadiancePulseStart");
            if(pulseStart<=0L)pulseStart=time;
            if(time-pulseStart>=20L){pulseStart=time;stack.getOrCreateTag().putLong("RadiancePulseStart",pulseStart);}
            int phase=(int)(time-pulseStart);
            double radius=1.0D+11.0D*phase/19.0D;
            AABBScan:
            {
                var area=player.getBoundingBox().inflate(13.0D);
                for(LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,area,e->e!=player&&e.isAlive())){
                    double dx=target.getX()-player.getX(),dz=target.getZ()-player.getZ();
                    double distance=Math.sqrt(dx*dx+dz*dz);
                    if(Math.abs(distance-radius)<=0.55D&&target.getY()>=player.getY()-0.5D&&target.getY()<=player.getY()+3.0D){
                        if(target instanceof Monster)target.setSecondsOnFire(3);
                        if(target.getMobType()==MobType.UNDEAD){
                            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,1));
                            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,60,0));
                        }
                    }
                }
            }
            placeRingLights(level,player,radius);
            // Visible fire ring follows the same expanding radius as damage and light.
            for (int i = 0; i < 64; i++) {
                double angle = Math.PI * 2.0D * i / 64.0D;
                double x = player.getX() + Math.cos(angle) * radius;
                double z = player.getZ() + Math.sin(angle) * radius;
                level.sendParticles(ParticleTypes.FLAME, x, player.getY() + 0.12D, z,
                        1, 0.0D, 0.04D, 0.0D, 0.0D);
            }
        }
        cleanupLights(level);
    }
    private static void placeRingLights(ServerLevel level,Player player,double radius){
        Map<BlockPos,Long> map=LIGHTS.computeIfAbsent(level,k->new HashMap<>());
        for(int i=0;i<48;i++){
            double a=Math.PI*2.0D*i/48.0D;
            BlockPos pos=BlockPos.containing(player.getX()+Math.cos(a)*radius,player.getY()+1.0D,player.getZ()+Math.sin(a)*radius);
            if(level.getBlockState(pos).isAir()){
                level.setBlock(pos,Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,15),3);
                map.put(pos.immutable(),level.getGameTime()+2L);
            }
        }
    }
    private static void cleanupLights(ServerLevel level){
        Map<BlockPos,Long> map=LIGHTS.get(level);if(map==null)return;
        Iterator<Map.Entry<BlockPos,Long>> it=map.entrySet().iterator();
        while(it.hasNext()){var e=it.next();if(e.getValue()<=level.getGameTime()){
            if(level.getBlockState(e.getKey()).is(Blocks.LIGHT))level.removeBlock(e.getKey(),false);
            it.remove();
        }}
    }
}
