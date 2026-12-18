package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public class EndDaggerItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID SPEED=UUID.fromString("9b78c2d1-1ef0-4d40-88d2-8c8a9b120001");
    public EndDaggerItem(Properties p){super(Tiers.NETHERITE,4,-1.92F,p);}
    @Override public Component getName(ItemStack stack){return super.getName(stack).copy().withStyle(ChatFormatting.RED);}
    @Override public Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot){
        if(slot!=EquipmentSlot.MAINHAND)return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute,AttributeModifier>b=ImmutableMultimap.builder();b.putAll(super.getDefaultAttributeModifiers(slot));
        b.put(Attributes.ATTACK_SPEED,new AttributeModifier(SPEED,"End dagger attack speed",0.48D,AttributeModifier.Operation.ADDITION));return b.build();
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);if(level.isClientSide)return InteractionResultHolder.sidedSuccess(stack,true);
        if(CooldownToggle.isOnCooldown(player,this)||!SusloManager.trySpend(player,50,stack))return InteractionResultHolder.fail(stack);
        Vec3 start=player.getEyePosition(),look=player.getLookAngle().normalize(),end=start.add(look.scale(24));
        BlockHitResult block=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        double max=block.getType()==HitResult.Type.MISS?24:start.distanceTo(block.getLocation());
        LivingEntity target=level.getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().expandTowards(look.scale(max)).inflate(1),
                e->e!=player&&e.isAlive()&&(e instanceof Player||e instanceof net.minecraft.world.entity.Mob))
                .stream().filter(e->e.getBoundingBox().inflate(.25).clip(start,end).isPresent()&&start.distanceTo(e.position())<=max)
                .min(Comparator.comparingDouble(e->start.distanceToSqr(e.position()))).orElse(null);
        if(target!=null){Vec3 facing=target.getLookAngle();Vec3 behind=target.position().subtract(new Vec3(facing.x,0,facing.z).normalize().scale(1.35));
            Vec3 initial=player.position();
            if(level.noCollision(player,player.getBoundingBox().move(behind.subtract(player.position())))){
                player.teleportTo(behind.x,behind.y,behind.z);
                Vec3 finish=player.position(),line=finish.subtract(initial);
                if(level instanceof ServerLevel server){
                    int steps=Math.max(2,(int)Math.ceil(line.length()*9.0D));
                    for(int i=0;i<=steps;i++){
                        Vec3 point=initial.add(line.scale(i/(double)steps));
                        server.sendParticles(ParticleTypes.PORTAL,point.x,point.y+0.9D,point.z,2,0.025D,0.025D,0.025D,0.015D);
                    }
                }
            }}
        CooldownToggle.addCooldown(player,this,SusloManager.getApexCooldownTicks(200,stack));
        return InteractionResultHolder.sidedSuccess(stack,false);
    }
    @Override public boolean isEnchantable(ItemStack s){return true;}
    @Override public int getEnchantmentValue(){return 18;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack s,Enchantment e){return e.category.canEnchant(this)||e==GranatometMod.ARCANE.get()||e==GranatometMod.APEX.get()||e==GranatometMod.SUSLOVAR.get()||e==GranatometMod.MEAT_MOUNTAIN.get();}
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){super.appendHoverText(s,l,t,f);t.add(Component.literal("4 сердца урона | скорость атаки ×1,3").withStyle(ChatFormatting.DARK_GRAY));t.add(Component.literal("Приседание: скрытность и усиленный удар").withStyle(ChatFormatting.DARK_PURPLE));t.add(Component.literal("ПКМ: телепортация за спину | 50 сусла | 10 сек.").withStyle(ChatFormatting.DARK_GRAY));}
}