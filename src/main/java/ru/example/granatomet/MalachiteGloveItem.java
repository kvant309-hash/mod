package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

public class MalachiteGloveItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID DAMAGE_ID=UUID.fromString("6d3ac9f0-04e0-4b1b-9c31-7a4c1e111001");
    private static final UUID SPEED_ID=UUID.fromString("6d3ac9f0-04e0-4b1b-9c31-7a4c1e111002");
    public MalachiteGloveItem(Properties p){super(p.stacksTo(1));}
    @Override public Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot){
        if(slot!=EquipmentSlot.MAINHAND)return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute,AttributeModifier>b=ImmutableMultimap.builder();b.putAll(super.getDefaultAttributeModifiers(slot));
        b.put(Attributes.ATTACK_DAMAGE,new AttributeModifier(DAMAGE_ID,"Malachite glove damage",3.0D,AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED,new AttributeModifier(SPEED_ID,"Malachite glove speed",4.0D,AttributeModifier.Operation.ADDITION));return b.build();
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!(player instanceof ServerPlayer owner)||!(level instanceof ServerLevel server))return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        MalachiteDecoyEntity decoy=server.getEntitiesOfClass(MalachiteDecoyEntity.class,owner.getBoundingBox().inflate(128),
                e->owner.getUUID().equals(e.getOwnerUUID())).stream().findFirst().orElse(null);
        if(decoy!=null){
            owner.teleportTo(server,decoy.getX(),decoy.getY(),decoy.getZ(),decoy.getYRot(),decoy.getXRot());
            removeDecoy(server,decoy,owner,true);
            return InteractionResultHolder.sidedSuccess(stack,false);
        }
        if(CooldownToggle.isOnCooldown(owner,this)||!SusloManager.trySpend(owner,100.0D,stack))return InteractionResultHolder.fail(stack);
        MalachiteDecoyEntity copy=GranatometMod.MALACHITE_DECOY.get().create(server);
        if(copy==null)return InteractionResultHolder.fail(stack);
        copy.setOwner(owner);copy.setPos(owner.getX(),owner.getY(),owner.getZ());copy.setYRot(owner.getYRot());copy.setXRot(owner.getXRot());
        copy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(owner.getMaxHealth());copy.setHealth(owner.getHealth());
        for(EquipmentSlot s:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET})copy.setItemSlot(s,owner.getItemBySlot(s).copy());
        copy.setItemSlot(EquipmentSlot.OFFHAND,owner.getOffhandItem().copy());copy.setItemSlot(EquipmentSlot.MAINHAND,stack.copy());
        copy.getPersistentData().put("GloveStack",stack.save(new net.minecraft.nbt.CompoundTag()));
        server.addFreshEntity(copy);
        return InteractionResultHolder.sidedSuccess(stack,false);
    }
    static void removeDecoy(ServerLevel level,MalachiteDecoyEntity decoy,ServerPlayer owner,boolean cooldown){
        for(int i=0;i<18;i++){double y=decoy.getY()+decoy.getBbHeight()*i/17.0D;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,decoy.getX(),y,decoy.getZ(),2,.18,.04,.18,.01);}
        ItemStack glove=ItemStack.of(decoy.getPersistentData().getCompound("GloveStack"));decoy.discard();
        if(cooldown&&owner!=null&&owner.isAlive())CooldownToggle.addCooldown(owner,GranatometMod.MALACHITE_GLOVE.get(),SusloManager.getApexCooldownTicks(200,glove));
    }
    @Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID)
    public static final class Events{
        @SubscribeEvent public static void onDeath(LivingDeathEvent e){
            if(!(e.getEntity() instanceof MalachiteDecoyEntity d))return;e.setCanceled(true);
            ServerPlayer owner=d.getServer()==null?null:d.getServer().getPlayerList().getPlayer(d.getOwnerUUID());
            removeDecoy((ServerLevel)d.level(),d,owner,true);
        }
    }
    @Override public boolean isEnchantable(ItemStack s){return true;}
    @Override public int getEnchantmentValue(){return 18;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack s,Enchantment e){return e==GranatometMod.ARCANE.get()||e==GranatometMod.APEX.get()||e==GranatometMod.MEAT_MOUNTAIN.get()||e==GranatometMod.SUSLOVAR.get();}
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
        t.add(Component.literal("4 урона | скорость атаки ×2").withStyle(ChatFormatting.GRAY));
        t.add(Component.literal("ПКМ: копия на 8 сек. | 100 сусла").withStyle(ChatFormatting.GRAY));
        t.add(Component.literal("Повторный ПКМ: телепортация к копии").withStyle(ChatFormatting.GRAY));
    }
}