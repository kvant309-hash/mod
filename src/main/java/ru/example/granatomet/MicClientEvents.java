package ru.example.granatomet;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID,value=Dist.CLIENT)
public final class MicClientEvents {
 private static volatile float microphoneLevel;private static float shakeStrength;private static int toastTicks;private static int shownPreset;private static boolean firecrackerToast;private static int shownFirecrackerMode;private static int tickCounter;
 private MicClientEvents(){}
 public static void setMicLevel(float level){microphoneLevel=Math.max(0.0F,Math.min(1.0F,level));}
 public static void showPreset(int preset){firecrackerToast=false;shownPreset=Math.max(0,Math.min(2,preset));toastTicks=40;}
 public static void showFirecrackersMode(int mode){firecrackerToast=true;shownFirecrackerMode=Math.max(0,Math.min(2,mode));toastTicks=40;}
 public static void setShake(float intensity){shakeStrength=Math.max(shakeStrength,Math.max(0.0F,Math.min(9.0F,intensity)));}
 @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event){
  if(event.phase!=TickEvent.Phase.END)return;tickCounter++;if(toastTicks>0)toastTicks--;shakeStrength*=0.88F;if(shakeStrength<0.015F)shakeStrength=0.0F;
  Minecraft mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
  if(tickCounter%2==0&&mc.player.isUsingItem()&&mc.player.getUseItem().getItem() instanceof MicArmourHeartItem)
   SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.MicVolumePacket(microphoneLevel));
 }
 @SubscribeEvent public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event){
  if(shakeStrength<=0.01F)return;Minecraft mc=Minecraft.getInstance();float phase=(mc.player==null?tickCounter:mc.player.tickCount)*2.35F;float s=shakeStrength;
  event.setPitch(event.getPitch()+(float)Math.sin(phase)*s);event.setYaw(event.getYaw()+(float)Math.cos(phase*0.83F)*s*0.72F);event.setRoll(event.getRoll()+(float)Math.sin(phase*1.37F)*s*0.9F);
 }
 @SubscribeEvent public static void onHud(RenderGuiOverlayEvent.Post event){
  if(toastTicks<=0||event.getOverlay()!=VanillaGuiOverlay.HOTBAR.type())return;Minecraft mc=Minecraft.getInstance();if(mc.player==null)return;
  Component line=firecrackerToast?Component.translatable("tooltip.granatomet.firecrackers.mode",Component.translatable("tooltip.granatomet.firecrackers.mode."+shownFirecrackerMode)):Component.translatable("tooltip.granatomet.mic.preset",Component.translatable(MicArmourHeartItem.getPresetTranslationKey(shownPreset)));
  event.getGuiGraphics().drawCenteredString(mc.font,line,mc.getWindow().getGuiScaledWidth()/2,mc.getWindow().getGuiScaledHeight()-62,0xFFFFD56A);
 }
}
