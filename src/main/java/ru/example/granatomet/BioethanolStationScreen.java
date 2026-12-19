package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final int PANEL=0xFF252321, EDGE=0xFF514A42, INSET=0xFF171615, SLOT=0xFF090909;
    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu,inventory,title);
        imageWidth=256; imageHeight=222; inventoryLabelY=128;
        titleLabelX=10; titleLabelY=8;
    }
    private void frame(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,EDGE); g.fill(x+1,y+1,x+w-1,y+h-1,PANEL);
        g.fill(x+3,y+3,x+w-3,y+h-3,INSET);
        g.fill(x+3,y+3,x+w-3,y+4,0xFF74685A);
    }
    private void slot(GuiGraphics g,int x,int y) {
        g.fill(x-1,y-1,x+17,y+17,0xFF62594F);
        g.fill(x,y,x+16,y+16,SLOT);
        g.fill(x+1,y+1,x+15,y+2,0xFF39332D);
        g.fill(x+1,y+1,x+2,y+15,0xFF39332D);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xFF100F0E);
        frame(g,x+3,y+3,250,216);
        g.fill(x+8,y+20,x+248,y+21,0xFF62594F);
        frame(g,x+10,y+28,76,76);
        for(int r=0;r<3;r++) for(int c=0;c<3;c++) slot(g,x+19+c*22,y+37+r*22);
        frame(g,x+98,y+28,47,112);
        slot(g,x+113,y+38); slot(g,x+113,y+111);
        // A clear, vertical progress channel between fuel and output.
        g.fill(x+119,y+59,x+135,y+104,0xFF080808);
        g.fill(x+121,y+61,x+133,y+102,0xFF34302B);
        int progress=Math.max(0,Math.min(100,menu.getCraftProgress()));
        int h=40*progress/100;
        if(h>0) g.fill(x+123,y+101-h,x+131,y+101,0xFFB44B32);
        g.fill(x+124,y+62,x+130,y+100-h,0xFF211E1B);
        frame(g,x+158,y+28,83,112);
        g.fill(x+181,y+36,x+218,y+128,0xFF090909);
        g.fill(x+184,y+39,x+215,y+125,0xFF292321);
        int pos=Math.max(0,Math.min(1000,menu.getQtePosition()));
        int target=Math.max(0,Math.min(800,menu.getQteTarget()));
        int scale=86;
        int targetTop=y+125-(scale*(target+200)/1000);
        int targetBottom=y+125-(scale*target/1000);
        g.fill(x+181,targetTop,x+218,targetBottom,0xFF80623E);
        int marker=y+125-scale*pos/1000;
        g.fill(x+179,marker-2,x+220,marker+2,0xFFE4B65F);
        // Heart button: restrained pixel-art silhouette, not a flat red rectangle.
        int hx=x+184,hy=y+151;
        int heart=progress>=100?0xFF6D625B:0xFFB62F3C;
        g.fill(hx+4,hy+1,hx+13,hy+8,heart); g.fill(hx+17,hy+1,hx+26,hy+8,heart);
        g.fill(hx+1,hy+6,hx+29,hy+18,heart); g.fill(hx+4,hy+16,hx+26,hy+23,heart);
        g.fill(hx+9,hy+22,hx+21,hy+27,heart); g.fill(hx+13,hy+26,hx+17,hy+29,heart);
        g.fill(hx+6,hy+4,hx+10,hy+8,0xFFFFA6A2);
        g.drawCenteredString(font,progress+"%",x+121,y+145,0xFFE8D9C2);
        g.drawCenteredString(font,"QTE",x+199,y+18,0xFFD8B98D);
        g.drawString(font,"СОЗДАНИЕ",x+12,y+12,0xFFE4D5BE,false);
        g.drawString(font,"ТОПЛИВО",x+101,y+18,0xFFBDAF9B,false);
        g.drawString(font,"РЕЗУЛЬТАТ",x+101,y+94,0xFFBDAF9B,false);
        g.drawString(font,"ИНВЕНТАРЬ",x+10,y+116,0xFFBDAF9B,false);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        renderBackground(g); super.render(g,mouseX,mouseY,partialTick); renderTooltip(g,mouseX,mouseY);
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if(button==0 && mouseX>=leftPos+181 && mouseX<=leftPos+220
                && mouseY>=topPos+148 && mouseY<=topPos+184) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0); return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
}