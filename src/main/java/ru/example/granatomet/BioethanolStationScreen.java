package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final int FRAME=0xFF786B5B, PANEL=0xFF302A25, INNER=0xFF211D1A, SLOT=0xFF11100F;

    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth=300;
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

    private void slot(GuiGraphics g,int x,int y) {
        g.fill(x-1,y-1,x+17,y+17,0xFF796B5A);
        g.fill(x,y,x+16,y+16,SLOT);
        g.fill(x+1,y+1,x+15,y+2,0xFF39312B);
        g.fill(x+1,y+1,x+2,y+15,0xFF39312B);
    }

    private void largeCell(GuiGraphics g,int x,int y) {
        g.fill(x,y,x+36,y+36,0xFF796B5A);
        g.fill(x+1,y+1,x+35,y+35,SLOT);
        g.fill(x+2,y+2,x+34,y+3,0xFF39312B);
        g.fill(x+2,y+2,x+3,y+34,0xFF39312B);
    }

    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xFFBEBAB3);
        panel(g,x+3,y+3,294,244);

        // Large 3x3 crafting grid on the left, with the real menu slots centered in each cell.
        panel(g,x+10,y+14,130,128);
        for(int row=0;row<3;row++) for(int col=0;col<3;col++) {
            int cx=x+18+col*36, cy=y+22+row*36;
            largeCell(g,cx,cy);
        }

        // Fuel above the output in the central column.
        panel(g,x+148,y+14,48,108);
        slot(g,x+164,y+22);
        g.fill(x+171,y+48,x+185,y+51,0xFF393633);
        g.fill(x+177,y+51,x+179,y+65,0xFF393633);
        g.fill(x+171,y+62,x+185,y+65,0xFF393633);
        g.fill(x+171,y+62,x+173,y+68,0xFF393633);
        g.fill(x+183,y+62,x+185,y+68,0xFF393633);
        slot(g,x+164,y+83);

        // Four QTE tracks on the right, with the heart button underneath.
        panel(g,x+204,y+14,86,128);
        int qx=x+214,qy=y+30,qw=66;
        int pos=Math.max(0,Math.min(1000,menu.getQtePosition()));
        int target=Math.max(0,Math.min(800,menu.getQteTarget()));
        int marker=qx+Math.round((qw-8)*pos/1000.0F);
        int targetX=qx+Math.round((qw-8)*target/1000.0F);
        for(int i=0;i<4;i++) {
            int yy=qy+i*14;
            g.fill(qx,yy,qx+qw,yy+3,0xFF7C756D);
            g.fill(qx+2,yy+1,qx+qw-2,yy+2,0xFFECE7DE);
            g.fill(targetX,yy-2,targetX+8,yy+5,0xFF668E70);
            g.fill(marker,yy-3,marker+5,yy+6,0xFFB83F45);
        }
        int hx=x+232,hy=y+94;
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
        if(button==0&&mouseX>=leftPos+229&&mouseX<=leftPos+268&&mouseY>=topPos+103&&mouseY<=topPos+139) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
            return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
}