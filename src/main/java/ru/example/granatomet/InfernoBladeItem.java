package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public class InfernoBladeItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    public InfernoBladeItem(Properties properties) { super(Tiers.DIAMOND,5,-2.4F,properties.durability(2200)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public int getUseDuration(ItemStack stack){return 72000;}
    @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining) {
        if(level.isClientSide || !(entity instanceof Player player)) return;
        if(!SusloManager.trySpend(player,1.0D,stack)){player.stopUsingItem();return;}
        Vec3 direction=player.getLookAngle().normalize();
        Vec3 next=player.position().add(direction.scale(0.35D));
        AABB nextBox=player.getBoundingBox().move(next.subtract(player.position()));
        if(!level.noCollision(player,nextBox)){player.stopUsingItem();player.setDeltaMovement(Vec3.ZERO);return;}
        Vec3 old=player.position();
        player.setDeltaMovement(direction.scale(0.35D)); player.hasImpulse=true;
        player.fallDistance=0; player.setNoGravity(true);
        level.addParticle(ParticleTypes.FLAME,player.getX(),player.getY()+0.8,player.getZ(),0,0.02,0);
        level.addParticle(ParticleTypes.LAVA,player.getX(),player.getY()+0.8,player.getZ(),0,0,0);
        AABB swept=player.getBoundingBox().minmax(player.getBoundingBox().move(direction.scale(0.35D))).inflate(0.45D);
        for(LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,swept,e->e!=player&&e.isAlive())) {
            target.setSecondsOnFire(4);
            target.invulnerableTime=0;
            MagicDamage.hurt(target,level,player,player,2.0F);
        }
        player.getPersistentData().putDouble("InfernoPrevX",old.x);
        player.getPersistentData().putDouble("InfernoPrevY",old.y);
        player.getPersistentData().putDouble("InfernoPrevZ",old.z);
    }
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity entity,int timeLeft) {
        if(entity instanceof Player player) { player.setNoGravity(false); player.setDeltaMovement(player.getDeltaMovement().scale(0.15D)); }
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker) {
        if(!attacker.level().isClientSide) {
            target.setSecondsOnFire(6);
            int bx=target.blockPosition().getX(), by=target.blockPosition().getY(), bz=target.blockPosition().getZ();
            for(int dx=-1;dx<=0;dx++) for(int dz=-1;dz<=0;dz++) for(int dy=0;dy<4;dy++) {
                double px=bx+dx+0.5,pz=bz+dz+0.5,py=by+dy+0.5;
                attacker.level().addParticle(ParticleTypes.FLAME,px,py,pz,0,0.08,0);
                attacker.level().addParticle(ParticleTypes.LAVA,px,py,pz,0,0.02,0);
            }
            target.setDeltaMovement(target.getDeltaMovement().x,Math.max(target.getDeltaMovement().y,0.42D),target.getDeltaMovement().z);
            target.hurt(MagicDamage.source(attacker.level(),attacker,attacker),0.01F);
        }
        return super.hurtEnemy(stack,target,attacker);
    }
    @Override public void inventoryTick(ItemStack stack,Level level,net.minecraft.world.entity.Entity entity,int slot,boolean selected) {
        if(entity instanceof Player player && !player.isUsingItem() && player.getPersistentData().getBoolean("InfernoNoGravity")) {
            player.setNoGravity(false); player.getPersistentData().remove("InfernoNoGravity");
        }
        super.inventoryTick(stack,level,entity,slot,selected);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> tooltip,TooltipFlag flag) {
        super.appendHoverText(stack,level,tooltip,flag);
        tooltip.add(Component.literal("ПКМ: полёт облаком огня, 20 сусла/сек.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Удары создают огненные столпы 2×2×4.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Группа эволюции: адская.").withStyle(ChatFormatting.DARK_RED));
    }
}