package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GranatometMod.MOD_ID,value=net.minecraftforge.api.distmarker.Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class IntelligentBladeHud {
    private IntelligentBladeHud(){}
    @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event){
        if(event.getOverlay()!=VanillaGuiOverlay.HOTBAR.type())return;
        Minecraft mc=Minecraft.getInstance();if(mc.player==null)return;
        ItemStack stack=mc.player.getMainHandItem();
        if(!stack.hasTag()||(stack.getTag().getInt("KillHudTicks")<=0&&stack.getTag().getInt("EvolutionMessageTicks")<=0))
            stack=mc.player.getOffhandItem();
        if(!stack.hasTag())return;
        var tag=stack.getTag();
        int centerX=event.getWindow().getGuiScaledWidth()/2;
        int baseY=event.getWindow().getGuiScaledHeight()-58;
        int row=0;
        if(tag.getInt("DesertGroupKills")>0)row=drawCount(event,mc,tag.getInt("DesertGroupKills")+"/100",ChatFormatting.GOLD,centerX,baseY,row);
        if(tag.getInt("RoyalGroupKills")>0)row=drawCount(event,mc,tag.getInt("RoyalGroupKills")+"/100",ChatFormatting.WHITE,centerX,baseY,row);
        if(tag.getInt("PurebloodGroupKills")>0)row=drawCount(event,mc,tag.getInt("PurebloodGroupKills")+"/100",ChatFormatting.RED,centerX,baseY,row);
        if(tag.getInt("SeaGroupKills")>0)row=drawCount(event,mc,tag.getInt("SeaGroupKills")+"/100",ChatFormatting.BLUE,centerX,baseY,row);
        if(tag.getInt("ZombifiedGroupKills")>0)row=drawCount(event,mc,tag.getInt("ZombifiedGroupKills")+"/100",ChatFormatting.GREEN,centerX,baseY,row);
        if(tag.getInt("EnderGroupKills")>0)row=drawCount(event,mc,tag.getInt("EnderGroupKills")+"/100",ChatFormatting.LIGHT_PURPLE,centerX,baseY,row);
        if(tag.getInt("InfernalGroupKills")>0)row=drawCount(event,mc,tag.getInt("InfernalGroupKills")+"/100",ChatFormatting.GOLD,centerX,baseY,row);
        if(tag.getInt("EvolutionMessageTicks")>0){
            String group=tag.getString("EvolutionMessageGroup");
            String message;ChatFormatting color;
            switch(group){
                case "pureblood"->{message="клинок вспомнил то, чего не должен был";color=ChatFormatting.RED;}
                case "desert"->{message="клинок вспомнил ограбления караванов";color=ChatFormatting.GOLD;}
                case "royal"->{message="клинок вспомнил войны королевств";color=ChatFormatting.WHITE;}
                case "sea"->{message="клинок вспомнил трофейного карася 2.5кг";color=ChatFormatting.BLUE;}
                case "zombified"->{message="клинок вспомнил восстание нежити";color=ChatFormatting.GREEN;}
                case "ender"->{message="клинок вспомнил пустоту Энда";color=ChatFormatting.LIGHT_PURPLE;}
                case "infernal"->{message="клинок вспомнил пламя Нижнего мира";color=ChatFormatting.GOLD;}
                default->{return;}
            }
            Component text=Component.literal(message).withStyle(color);
            int x=(event.getWindow().getGuiScaledWidth()-mc.font.width(text))/2;
            int y=event.getWindow().getGuiScaledHeight()-70-row*11;
            event.getGuiGraphics().drawString(mc.font,text,x,y,0xFFFFFF,true);
        }
    }
    private static int drawCount(RenderGuiOverlayEvent.Post event,Minecraft mc,String value,ChatFormatting color,int centerX,int baseY,int row){
        Component text=Component.literal(value).withStyle(color);
        int x=centerX-mc.font.width(text)/2;
        event.getGuiGraphics().drawString(mc.font,text,x,baseY+row*11,0xFFFFFF,true);
        return row+1;
    }
}
