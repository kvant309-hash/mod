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
        if(!stack.hasTag()||stack.getTag().getInt("KillHudTicks")<=0)stack=mc.player.getOffhandItem();
        if(!stack.hasTag())return;
        String group=stack.getTag().getString("KillHudGroup");
        String message;ChatFormatting color;
        switch(group){
            case "pureblood"->{message="клинок вспомнил то, чего не должен был";color=ChatFormatting.RED;}
            case "desert"->{message="клинок вспомнил ограбления караванов";color=ChatFormatting.GOLD;}
            case "royal"->{message="клинок вспомнил войны королевств";color=ChatFormatting.WHITE;}
            case "sea"->{message="клинок вспомнил трофеного карася 2.5кг";color=ChatFormatting.BLUE;}
            case "zombified"->{message="клинок вспомнил восстание нежити";color=ChatFormatting.GREEN;}
            default->{return;}
        }
        Component text=Component.literal(message).withStyle(color);
        int x=(event.getWindow().getGuiScaledWidth()-mc.font.width(text))/2;
        int y=event.getWindow().getGuiScaledHeight()-68;
        event.getGuiGraphics().drawString(mc.font,text,x,y,0xFFFFFF,true);
    }
}
