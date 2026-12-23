package ru.example.granatomet;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class QuestMapScreen extends Screen {
    private static final int NODE_SIZE = 34;
    private static final int INK = 0xFF493321;
    private double panX, panY, lastMouseX, lastMouseY;
    private boolean dragging;

    public QuestMapScreen() { super(Component.literal("Карта путешествия")); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int pw=Math.min(430,this.width-28), ph=Math.min(310,this.height-24);
        int left=(this.width-pw)/2, top=(this.height-ph)/2;
        g.fill(left-3,top-3,left+pw+3,top+ph+3,0xFF302116);
        g.fill(left,top,left+pw,top+ph,0xFFE0C99B);
        g.fill(left+5,top+5,left+pw-5,top+ph-5,0xFFF0DDB6);
        g.fill(left+8,top+8,left+pw-8,top+9,0xFFB99A6B);
        g.fill(left+8,top+ph-9,left+pw-8,top+ph-8,0xFFB99A6B);
        g.drawCenteredString(this.font,Component.literal("ПУТЕВОЙ АРХИВ"),this.width/2,top+15,INK);
        g.drawCenteredString(this.font,Component.literal("ЗАЖМИТЕ ПКМ И ДВИГАЙТЕ МЫШЬ"),this.width/2,top+29,0xFF806345);
        int vl=left+13, vt=top+45, vr=left+pw-13, vb=top+ph-14;
        g.enableScissor(vl,vt,vr,vb);
        g.fill(vl,vt,vr,vb,0xFFDDC79C);
        for(int i=0;i<12;i++){int y=vt+18+i*31+(int)panY;if(y<vb&&y>vt)g.fill(vl+18,y,vr-18,y+1,0x337A5D3C);}
        int center=(vl+vr)/2+(int)panX, nx=center-NODE_SIZE/2, ny=vb-48+(int)panY;
        g.fill(center-1,vt,center+1,vb,0x22815D38);
        g.fill(nx-3,ny-3,nx+NODE_SIZE+3,ny+NODE_SIZE+3,0xFF765438);
        g.fill(nx,ny,nx+NODE_SIZE,ny+NODE_SIZE,0xFFF5E7C8);
        g.fill(nx+2,ny+2,nx+NODE_SIZE-2,ny+NODE_SIZE-2,0xFFB99A6B);
        g.renderItem(new ItemStack(Items.LEATHER),nx+9,ny+9);
        g.disableScissor();
        if(mouseX>=nx&&mouseX<nx+NODE_SIZE&&mouseY>=ny&&mouseY<ny+NODE_SIZE&&mouseX>=vl&&mouseX<vr&&mouseY>=vt&&mouseY<vb)
            g.renderTooltip(this.font,Component.literal("Начало"),mouseX,mouseY);
        super.render(g,mouseX,mouseY,partialTick);
    }

    @Override
    public boolean mouseClicked(double mx,double my,int button) {
        int pw=Math.min(430,this.width-28),ph=Math.min(310,this.height-24),left=(this.width-pw)/2,top=(this.height-ph)/2;
        int vl=left+13,vt=top+45,vr=left+pw-13,vb=top+ph-14,center=(vl+vr)/2+(int)panX,nx=center-NODE_SIZE/2,ny=vb-48+(int)panY;
        if(button==1&&mx>=vl&&mx<vr&&my>=vt&&my<vb){dragging=true;lastMouseX=mx;lastMouseY=my;return true;}
        if(button==0&&mx>=nx&&mx<nx+NODE_SIZE&&my>=ny&&my<ny+NODE_SIZE&&mx>=vl&&mx<vr&&my>=vt&&my<vb){this.minecraft.setScreen(new QuestEntryScreen(this));return true;}
        return super.mouseClicked(mx,my,button);
    }

    @Override
    public boolean mouseDragged(double mx,double my,int button,double dx,double dy) {
        if(dragging&&button==1){panX+=mx-lastMouseX;panY+=my-lastMouseY;lastMouseX=mx;lastMouseY=my;return true;}
        return super.mouseDragged(mx,my,button,dx,dy);
    }

    @Override
    public boolean mouseReleased(double mx,double my,int button) {
        if(button==1&&dragging){dragging=false;return true;}
        return super.mouseReleased(mx,my,button);
    }

    @Override public boolean isPauseScreen(){return false;}

    private static final class QuestEntryScreen extends Screen {
        private static final String ENTRY="Пизда, отрубился на бурмалдачке, очухался где то в кубах ебаных. Еще и обоссался...\n\nПоходу мне не следует больше заедать водку говном.";
        private final Screen parent;
        private QuestEntryScreen(Screen parent){super(Component.literal("Начало"));this.parent=parent;}

        @Override
        public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
            renderBackground(g);
            int pw=Math.min(276,this.width-24),ph=Math.min(180,this.height-24),left=(this.width-pw)/2,top=(this.height-ph)/2;
            g.fill(left-3,top-3,left+pw+3,top+ph+3,0xFF302116);
            g.fill(left,top,left+pw,top+ph,0xFFE0C99B);
            g.fill(left+5,top+5,left+pw-5,top+ph-5,0xFFF0DDB6);
            g.drawString(this.font,Component.literal("НАЧАЛО"),left+16,top+17,INK,false);
            int cx=left+pw-24,cy=top+10;
            g.fill(cx,cy,cx+15,cy+15,0xFF765438);
            g.drawCenteredString(this.font,Component.literal("×"),cx+7,cy+2,0xFFFFE9C4);
            List<FormattedCharSequence> lines=this.font.split(Component.literal(ENTRY),pw-32);
            int y=top+48;
            for(FormattedCharSequence line:lines){g.drawString(this.font,line,left+16,y,INK,false);y+=12;}
            super.render(g,mouseX,mouseY,partialTick);
        }

        @Override
        public boolean mouseClicked(double mx,double my,int button) {
            if(button==0){int pw=Math.min(276,this.width-24),ph=Math.min(180,this.height-24),left=(this.width-pw)/2,top=(this.height-ph)/2;
                if(mx>=left+pw-24&&mx<left+pw-9&&my>=top+10&&my<top+25){this.minecraft.setScreen(parent);return true;}}
            return super.mouseClicked(mx,my,button);
        }
        @Override public boolean isPauseScreen(){return false;}
    }
}
