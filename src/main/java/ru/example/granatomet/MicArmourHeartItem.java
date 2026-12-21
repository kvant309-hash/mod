package ru.example.granatomet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import java.util.Locale;
public class MicArmourHeartItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
 private static final String PRESET_KEY="MicArmourHeartPreset";
 public MicArmourHeartItem(Properties properties){super(Tiers.IRON,2.0F,-2.4F,properties);}
 public static int getPreset(ItemStack stack){return Math.max(0,Math.min(2,stack.getOrCreateTag().getInt(PRESET_KEY)));}
 public static String getPresetTranslationKey(int preset){return switch(Math.max(0,Math.min(2,preset))){case 1->"tooltip.granatomet.mic.prince";case 2->"tooltip.granatomet.mic.vvaby";default->"tooltip.granatomet.mic.madkid";};}
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  ItemStack stack=player.getItemInHand(hand);
  if(player.isShiftKeyDown()){
   if(!level.isClientSide&&player instanceof ServerPlayer serverPlayer){int next=(getPreset(stack)+1)%3;stack.getOrCreateTag().putInt(PRESET_KEY,next);SusloNetwork.sendMicPresetToast(serverPlayer,next);}
   return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
  }
  player.startUsingItem(hand);return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
 }
 @Override public int getUseDuration(ItemStack stack){return 72000;}
 @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
 @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining){
  if(level.isClientSide||!(entity instanceof ServerPlayer player))return;
  int elapsed=getUseDuration(stack)-remaining;if(elapsed<=0)return;
  MicArmourHeartEvents.tickAbility(player,stack,MicArmourHeartEvents.getMicVolume(player),elapsed);
 }
 @Override public boolean isEnchantable(ItemStack stack){return true;}
 @Override public int getEnchantmentValue(){return 18;}
 @Override public boolean canApplyAtEnchantingTable(ItemStack stack,Enchantment enchantment){
  return enchantment.category.canEnchant(this)||enchantment==GranatometMod.ARCANE.get()||enchantment==GranatometMod.APEX.get()||enchantment==GranatometMod.SUSLOVAR.get();
 }
 @Override public void appendHoverText(ItemStack stack,Level level,List<Component> tooltip,TooltipFlag flag){
  super.appendHoverText(stack,level,tooltip,flag);int preset=getPreset(stack);
  tooltip.add(Component.literal("● ").withStyle(ChatFormatting.GREEN).append(Component.translatable("tooltip.granatomet.mic.preset",Component.translatable(getPresetTranslationKey(preset))).withStyle(ChatFormatting.GOLD)));
  tooltip.add(Component.translatable("tooltip.granatomet.mic.cost",String.format(Locale.ROOT,"%.1f",SusloManager.getEffectiveCost(30.0D,stack))).withStyle(ChatFormatting.DARK_GRAY));
  tooltip.add(Component.translatable("tooltip.granatomet.mic.use").withStyle(ChatFormatting.GRAY));
  String detail=switch(preset){case 1->"tooltip.granatomet.mic.prince.detail";case 2->"tooltip.granatomet.mic.vvaby.detail";default->"tooltip.granatomet.mic.madkid.detail";};
  tooltip.add(Component.translatable(detail).withStyle(ChatFormatting.DARK_GRAY));
  int arcane=EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(),stack);
  if(arcane>0){int percent=(int)Math.round((1.0D-SusloManager.getEffectiveCost(30.0D,stack)/30.0D)*100.0D);tooltip.add(Component.literal("Аркан: -"+percent+"% сусла").withStyle(ChatFormatting.DARK_PURPLE));}
 }
}
