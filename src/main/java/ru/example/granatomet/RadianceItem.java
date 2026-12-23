package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;

public class RadianceItem extends SwordItem {
    private static final UUID REACH_ID=UUID.fromString("f1e4c9d1-7b11-4c12-9a00-000000000103");
    public RadianceItem(Properties p){super(Tiers.NETHERITE,5,-2.4F,p.stacksTo(1).durability(Tiers.NETHERITE.getUses()).fireResistant());}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!level.isClientSide){boolean active=!stack.getOrCreateTag().getBoolean("RadianceActive");stack.getOrCreateTag().putBoolean("RadianceActive",active);
            if(active)stack.getOrCreateTag().putLong("RadiancePulseStart",level.getGameTime());
            player.displayClientMessage(Component.literal(active?"Лучезарность активирована":"Лучезарность отключена").withStyle(ChatFormatting.GOLD),true);}
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public Component getName(ItemStack stack){return super.getName(stack).copy().withStyle(ChatFormatting.RED);}
    @Override public boolean isEnchantable(ItemStack s){return true;}
    @Override public int getEnchantmentValue(){return 18;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack s,Enchantment e){return e.category.canEnchant(this);}
    @Override public Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot){
        if(slot!=EquipmentSlot.MAINHAND)return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute,AttributeModifier>b=ImmutableMultimap.builder();b.putAll(super.getDefaultAttributeModifiers(slot));
        b.put(ForgeMod.ENTITY_REACH.get(),new AttributeModifier(REACH_ID,"Radiance reach",0.0D,AttributeModifier.Operation.ADDITION));return b.build();
    }
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
        super.appendHoverText(s,l,t,f);t.add(Component.literal("9 урона | 13.5 по нежити").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.literal("ПКМ: включить/выключить расширяющееся огненное кольцо").withStyle(ChatFormatting.DARK_GRAY));
    }
}
