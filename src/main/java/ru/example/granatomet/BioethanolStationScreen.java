package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu,inventory,title); imageWidth=238; imageHeight=218; inventoryLabelY=121;
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY) {
        int x=(width-imageWidth)/2, y=(height-imageHeight)/2;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xFFE0DDD5);
        g.fill(x+5,y+5,x+imageWidth-5,y+imageHeight-5,0xFFB8B3AA);
        g.fill(x+8,y+8,x+imageWidth-8,y+imageHeight-8,0xFFE8E5DC);
        // crafting grid and central fuel/result panels
        g.fill(x+17,y+17,x+77,y+77,0xFF514D49);
        g.fill(x+18,y+18,x+76,y+76,0xFFAAA49A);
        g.fill(x+101,y+14,x+143,y+56,0xFF4A4642);
        g.fill(x+101,y+76,x+143,y+118,0xFF4A4642);
        // Arrow fill reflects QTE completion.
        int h=43*menu.getCraftProgress()/100;
        g.fill(x+119,y+59,x+125,y+59+h,0xFFB73535);
        g.fill(x+118,y+58,x+126,y+110,0xFF3B3532);
        if(h>0) g.fill(x+120,y+109-h,x+124,y+109,0xFFB73535);
        // meat meter, bouncing from bottom to top and back
        int meterX=x+175, meterY=y+15, meterW=38, meterH=130;
        g.fill(meterX,meterY,meterX+meterW,meterY+meterH,0xFF4A3531);
        g.fill(meterX+3,meterY+3,meterX+meterW-3,meterY+meterH-3,0xFF251E1C);
        int pos=menu.getQtePosition();
        int fill=(meterH-6)*pos/1000;
        g.fill(meterX+4,meterY+meterH-3-fill,meterX+meterW-4,meterY+meterH-3,0xFFB32632);
        int targetTop=meterY+meterH-3-(meterH-6)*(menu.getQteTarget()+200)/1000;
        int targetBottom=meterY+meterH-3-(meterH-6)*menu.getQteTarget()/1000;
        g.fill(meterX+1,targetTop,meterX+meterW-1,targetBottom,0x66F4D6A0);
        // realistic-ish pixel heart button
        int hx=x+184, hy=y+158;
        g.fill(hx+5,hy+2,hx+14,hy+7,0xFF8F1721);
        g.fill(hx+17,hy+2,hx+26,hy+7,0xFF8F1721);
        g.fill(hx+2,hy+6,hx+29,hy+19,menu.getCraftProgress()>=100?0xFF6D6260:0xFFB51F32);
        g.fill(hx+5,hy+18,hx+26,hy+25,0xFFB51F32);
        g.fill(hx+10,hy+24,hx+21,hy+29,0xFF7E1422);
        g.fill(hx+7,hy+5,hx+11,hy+10,0xFFFF9A9F);
        g.fill(hx+19,hy+5,hx+23,hy+10,0xFFFF9A9F);
        g.drawCenteredString(font,menu.getCraftProgress()+"%",x+122,y+121,0xFF402C29);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        renderBackground(g); super.render(g,mouseX,mouseY,partialTick); renderTooltip(g,mouseX,mouseY);
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        int x=(width-imageWidth)/2, y=(height-imageHeight)/2;
        if(button==0 && mouseX>=x+178 && mouseX<=x+218 && mouseY>=y+154 && mouseY<=y+194) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
            return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
}
