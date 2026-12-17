package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public class MegagandonItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID SPEED_ID=UUID.fromString("f1e4c9d1-7b11-4c12-9a00-000000000101");
    private static final UUID REACH_ID=UUID.fromString("f1e4c9d1-7b11-4c12-9a00-000000000102");
    private static final UUID SWIM_SPEED_ID=UUID.fromString("f1e4c9d1-7b11-4c12-9a00-000000000103");
    private static final AttributeModifier SWIM_SPEED=new AttributeModifier(SWIM_SPEED_ID,"Megagandon swimming speed",0.30D,AttributeModifier.Operation.MULTIPLY_TOTAL);
    public MegagandonItem(Properties p){super(Tiers.NETHERITE,6,-3.02F,p.stacksTo(1).durability(2031));}

    @SubscribeEvent
    public static void onPlayerSwim(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var player = event.player;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SWIM_SPEED_ID);
        boolean holding = player.getMainHandItem().is(GranatometMod.MEGAGANDON.get())
                || player.getOffhandItem().is(GranatometMod.MEGAGANDON.get());
        if (holding && player.isInWater() && player.isSwimming()) speed.addTransientModifier(SWIM_SPEED);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!level.isClientSide && !CooldownToggle.isOnCooldown(player,this) && SusloManager.trySpend(player,30.0D,stack)){
            Vec3 motion=player.getLookAngle().normalize().scale(1.7D);
            player.setDeltaMovement(motion);player.hasImpulse=true;player.hurtMarked=true;player.fallDistance=0;
            player.getPersistentData().putLong("MegaDashUntil",level.getGameTime()+8L);
            player.getPersistentData().putDouble("MegaDashPrevX",player.getX());
            player.getPersistentData().putDouble("MegaDashPrevY",player.getY());
            player.getPersistentData().putDouble("MegaDashPrevZ",player.getZ());
            int id=player.getPersistentData().getInt("MegaDashId")+1;
            player.getPersistentData().putInt("MegaDashId",id);
            CooldownToggle.addCooldown(player,this,SusloManager.getApexCooldownTicks(20,stack));
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public Component getName(ItemStack stack){return super.getName(stack).copy().withStyle(ChatFormatting.RED);}
    @Override public boolean isEnchantable(ItemStack s){return true;}
    @Override public int getEnchantmentValue(){return 18;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack s,Enchantment e){return e.category.canEnchant(this)||e==GranatometMod.ARCANE.get()||e==GranatometMod.APEX.get()||e==GranatometMod.SUSLOVAR.get();}
    @Override public Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot){
        if(slot!=EquipmentSlot.MAINHAND)return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute,AttributeModifier>b=ImmutableMultimap.builder();b.putAll(super.getDefaultAttributeModifiers(slot));
        b.put(ForgeMod.ENTITY_REACH.get(),new AttributeModifier(REACH_ID,"Megagandon reach",0.0D,AttributeModifier.Operation.ADDITION));return b.build();
    }
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
        super.appendHoverText(s,l,t,f);int cd=SusloManager.getApexCooldownTicks(20,s);
        double cost=SusloManager.getEffectiveCost(30.0D,s);
        t.add(Component.literal("12 урона | конус за целью: 1.5x урона | +30% скорость плавания").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.literal(String.format(java.util.Locale.ROOT,"ПКМ: рывок | расход: %.1f сусла",cost)).withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.literal(String.format(java.util.Locale.ROOT,"Перезарядка рывка: %.1f сек.",cd/20.0D)).withStyle(ChatFormatting.DARK_GRAY));
        int arcane=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(),s);
        int apex=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(),s);
        if(arcane>0)t.add(Component.literal("Аркан: снижение затрат сусла "+Math.round((1.0D-cost/30.0D)*100.0D)+"%").withStyle(ChatFormatting.DARK_PURPLE));
        if(apex>0)t.add(Component.literal("Апекс: снижение перезарядки "+Math.round((1.0D-cd/20.0D)*100.0D)+"%").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
