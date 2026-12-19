package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final int OUTER=0xFF171514, FRAME=0xFF786B5B, PANEL=0xFF302A25, INNER=0xFF211D1A;
    private static final int SLOT=0xFF11100F, TEXT=0xFFE5D7C2, MUTED=0xFFB9A58B;
    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu,inventory,title);
        imageWidth=256; imageHeight=250; inventoryLabelY=144; titleLabelX=10; titleLabelY=8;
    }
    private void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,FRAME); g.fill(x+1,y+1,x+w-1,y+h-1,PANEL);
        g.fill(x+3,y+3,x+w-3,y+h-3,INNER);
        g.fill(x+3,y+3,x+w-3,y+4,0xFF625447);
    }
    private void slot(GuiGraphics g,int x,int y) {
        g.fill(x-1,y-1,x+17,y+17,0xFF796B5A);
        g.fill(x,y,x+16,y+16,SLOT);
        g.fill(x+1,y+1,x+15,y+2,0xFF39312B);
        g.fill(x+1,y+1,x+2,y+15,0xFF39312B);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,OUTER);
        panel(g,x+3,y+3,250,244);
        panel(g,x+10,y+14,78,78);
        panel(g,x+97,y+14,48,108);
        panel(g,x+153,y+14,91,128);
        for(int r=0;r<3;r++) for(int c=0;c<3;c++) slot(g,x+21+c*18,y+21+r*18);
        slot(g,x+110,y+21); slot(g,x+110,y+82);
        // Progress channel, aligned between fuel and output slots.
        g.fill(x+116,y+42,x+132,y+75,0xFF0D0C0B);
        g.fill(x+118,y+44,x+130,y+73,0xFF4A4036);
        int progress=Math.max(0,Math.min(100,menu.getCraftProgress()));
        int h=27*progress/100;
        if(h>0) g.fill(x+120,y+71-h,x+128,y+71,0xFFB85B3D);
        g.fill(x+120,y+72,x+128,y+74,0xFFB85B3D);
        g.fill(x+118,y+69,x+130,y+72,0xFFB85B3D);
        g.drawCenteredString(font,progress+"%",x+121,y+94,TEXT);
        // Meat gauge with a highlighted target band and a readable moving marker.
        int gaugeTop=y+25,gaugeBottom=y+99,gaugeHeight=gaugeBottom-gaugeTop;
        g.fill(x+183,gaugeTop,x+215,gaugeBottom,0xFF090807);
        g.fill(x+185,gaugeTop+2,x+213,gaugeBottom-2,0xFF493A2E);
        int pos=Math.max(0,Math.min(1000,menu.getQtePosition()));
        int target=Math.max(0,Math.min(800,menu.getQteTarget()));
        int targetTop=gaugeBottom-gaugeHeight*(target+200)/1000;
        int targetBottom=gaugeBottom-gaugeHeight*target/1000;
        g.fill(x+185,targetTop,x+213,targetBottom,0xFF8A563A);
        int marker=gaugeBottom-gaugeHeight*pos/1000;
        g.fill(x+180,marker-2,x+218,marker+2,0xFFFFC46B);
        // Pixel heart button with a small highlight and a clear hit target.
        int hx=x+184,hy=y+105;
        g.fill(hx+5,hy+1,hx+13,hy+7,0xFFB93442); g.fill(hx+17,hy+1,hx+25,hy+7,0xFFB93442);
        g.fill(hx+2,hy+6,hx+28,hy+16,0xFFB93442); g.fill(hx+5,hy+15,hx+25,hy+22,0xFFB93442);
        g.fill(hx+10,hy+21,hx+20,hy+26,0xFFB93442);
        g.fill(hx+7,hy+4,hx+11,hy+7,0xFFFFA8A0);
        g.drawCenteredString(font,"МЯСО",x+198,y+3,MUTED);
        g.drawCenteredString(font,"СОЗДАНИЕ",x+49,y+3,TEXT);
        g.drawCenteredString(font,"ТОПЛИВО",x+121,y+3,MUTED);
        g.drawCenteredString(font,"РЕЗУЛЬТАТ",x+121,y+74,MUTED);
        g.drawCenteredString(font,"НАЖМИ НА СЕРДЦЕ",x+198,y+96,MUTED);
        g.drawString(font,"ИНВЕНТАРЬ",x+10,y+144,MUTED,false);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        renderBackground(g); super.render(g,mouseX,mouseY,partialTick); renderTooltip(g,mouseX,mouseY);
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if(button==0 && mouseX>=leftPos+181 && mouseX<=leftPos+220
                && mouseY>=topPos+103 && mouseY<=topPos+139) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0); return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
}
