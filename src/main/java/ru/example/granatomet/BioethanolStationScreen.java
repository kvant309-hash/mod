package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final int FRAME=0xFF786B5B, PANEL=0xFF302A25, INNER=0xFF211D1A;

    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth=250;
        imageHeight=250;
        inventoryLabelY=144;
        titleLabelX=10;
        titleLabelY=8;
    }

    private void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,FRAME);
        g.fill(x+1,y+1,x+w-1,y+h-1,PANEL);
        g.fill(x+3,y+3,x+w-3,y+h-3,INNER);
        g.fill(x+3,y+3,x+w-3,y+4,0xFF625447);
    }

    private void slotFrame(GuiGraphics g,int x,int y) {
        // Vanilla-sized 18x18 slot, with a 16x16 item area.
        g.fill(x,y,x+18,y+18,0xFF8A8177);
        g.fill(x+1,y+1,x+17,y+17,0xFF37332F);
        g.fill(x+2,y+2,x+16,y+16,0xFF171513);
        g.fill(x+2,y+2,x+16,y+3,0xFF504940);
        g.fill(x+2,y+2,x+3,y+16,0xFF504940);
    }

    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xFFBEBAB3);
        panel(g,x+3,y+3,244,244);

        // 3x3 recipe grid on the left. Slots use the same coordinates and size as Menu.
        panel(g,x+10,y+14,76,76);
        for(int row=0;row<3;row++) for(int col=0;col<3;col++)
            slotFrame(g,x+18+col*18,y+22+row*18);

        // Fuel slot, arrow and output in the central column.
        panel(g,x+101,y+14,52,108);
        slotFrame(g,x+110,y+22);
        g.fill(x+116,y+49,x+137,y+53,0xFF5C554C);
        g.fill(x+133,y+46,x+138,y+56,0xFF5C554C);
        g.fill(x+117,y+58,x+137,y+62,0xFF5C554C);
        slotFrame(g,x+110,y+83);

        // One animated horizontal QTE gauge: moving fill and highlighted hit window.
        panel(g,x+164,y+14,76,108);
        int qx=x+171,qy=y+45,qw=62,qh=12;
        int pos=Math.max(0,Math.min(1000,menu.getQtePosition()));
        int target=Math.max(0,Math.min(800,menu.getQteTarget()));
        g.fill(qx,qy,qx+qw,qy+qh,0xFF11100F);
        g.fill(qx+1,qy+1,qx+qw-1,qy+qh-1,0xFF625B52);
        int fill=qx+1+Math.round((qw-2)*pos/1000.0F);
        g.fill(qx+1,qy+1,fill,qy+qh-1,0xFFB94A43);
        int hitStart=qx+1+Math.round((qw-2)*target/1000.0F);
        int hitEnd=qx+1+Math.round((qw-2)*Math.min(1000,target+200)/1000.0F);
        g.fill(hitStart,qy,Math.max(hitStart+1,hitEnd),qy+qh,0x886FC68A);
        g.fill(fill-1,qy-3,fill+1,qy+qh+3,0xFFFFE6B0);

        // Heart button below the gauge.
        int hx=x+188,hy=y+78;
        g.fill(hx+5,hy+1,hx+13,hy+7,0xFFB93442);
        g.fill(hx+17,hy+1,hx+25,hy+7,0xFFB93442);
        g.fill(hx+2,hy+6,hx+28,hy+16,0xFFB93442);
        g.fill(hx+5,hy+15,hx+25,hy+22,0xFFB93442);
        g.fill(hx+10,hy+21,hx+20,hy+26,0xFFB93442);
        g.drawString(font,"ИНВЕНТАРЬ",x+10,y+144,0xFFB9A58B,false);
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        renderBackground(g);
        super.render(g,mouseX,mouseY,partialTick);
        renderTooltip(g,mouseX,mouseY);
    }

    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if(button==0&&mouseX>=leftPos+186&&mouseX<=leftPos+218&&mouseY>=topPos+79&&mouseY<=topPos+108) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
            return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
}