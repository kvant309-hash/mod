package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class SourRibbonsRenderer extends EntityRenderer<SourRibbonsEntity> {
    private static final ResourceLocation SEGMENT = new ResourceLocation("granatomet", "textures/entity/sour_ribbon_segment.png");
    private static final ResourceLocation HAND = new ResourceLocation("granatomet", "textures/entity/sour_ribbon_hand.png");
    public SourRibbonsRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ResourceLocation getTextureLocation(SourRibbonsEntity entity) { return SEGMENT; }

    @Override public void render(SourRibbonsEntity entity, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        Player owner = entity.owner();
        if (owner != null) {
            Vec3 start = owner.getPosition(partial).add(0, owner.getBbHeight() * 0.78D, 0).subtract(entity.getPosition(partial));
            Vec3 end = Vec3.ZERO;
            Vec3 delta = end.subtract(start);
            double length = delta.length();
            int segments = Math.max(2, (int)(length * 3.0D));
            Vec3 view = new Vec3(0, 0, 1);
            Vec3 side = delta.cross(view);
            if (side.lengthSqr() < 1.0E-5) side = delta.cross(new Vec3(1,0,0));
            side = side.normalize().scale(0.105D);
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(SEGMENT));
            Matrix4f matrix = pose.last().pose();
            for (int i=0;i<segments;i++) {
                double a=i/(double)segments, b=(i+1)/(double)segments;
                double waveA=Math.sin((entity.tickCount * 0.24D) - i*0.52D)*0.07D*(1-a);
                double waveB=Math.sin((entity.tickCount * 0.24D) - (i+1)*0.52D)*0.07D*(1-b);
                Vec3 p1=start.add(delta.scale(a)).add(side.scale(waveA*10));
                Vec3 p2=start.add(delta.scale(b)).add(side.scale(waveB*10));
                Vec3 s1=p1.add(side), s2=p2.add(side);
                quad(out,matrix,p1,s1,s2,p2,(float)a*(float)length,(float)b*(float)length,light);
            }
            var captured = entity.victim();
            if (captured != null) {
                Vec3 center = captured.position().add(0.0D, captured.getBbHeight() * 0.5D, 0.0D)
                        .subtract(entity.getPosition(partial));
                double rx = Math.max(0.34D, captured.getBbWidth() * 0.58D);
                double rz = rx;
                double halfHeight = Math.max(0.35D, captured.getBbHeight() * 0.43D);
                VertexConsumer coils = buffers.getBuffer(RenderType.entityCutout(SEGMENT));
                int steps = 48;
                for (int i = 0; i < steps; i++) {
                    double a = i / (double) steps * Math.PI * 6.0D;
                    double b = (i + 1) / (double) steps * Math.PI * 6.0D;
                    double ya = -halfHeight + (i / (double) steps) * halfHeight * 2.0D;
                    double yb = -halfHeight + ((i + 1) / (double) steps) * halfHeight * 2.0D;
                    Vec3 p1 = center.add(Math.cos(a) * rx, ya, Math.sin(a) * rz);
                    Vec3 p2 = center.add(Math.cos(b) * rx, yb, Math.sin(b) * rz);
                    Vec3 sideA = new Vec3(Math.cos(a), 0.0D, Math.sin(a)).scale(0.075D);
                    Vec3 sideB = new Vec3(Math.cos(b), 0.0D, Math.sin(b)).scale(0.075D);
                    quad(coils, matrix, p1, p1.add(sideA), p2.add(sideB), p2,
                            i / 8.0F, (i + 1) / 8.0F, light);
                }
            }
            VertexConsumer hand = buffers.getBuffer(RenderType.entityCutout(HAND));
            Vec3 c=end;
            Vec3 right=new Vec3(0.22,0,0), up=new Vec3(0,0.22,0);
            quad(hand,matrix,c.subtract(right).subtract(up),c.add(right).subtract(up),c.add(right).add(up),c.subtract(right).add(up),0,1,light);
        }
        super.render(entity,yaw,partial,pose,buffers,light);
    }
    private static void quad(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d,float u0,float u1,int light) {
        vertex(out,m,a,u0,1,light); vertex(out,m,b,u1,1,light); vertex(out,m,c,u1,0,light); vertex(out,m,d,u0,0,light);
    }
    private static void vertex(VertexConsumer out,Matrix4f m,Vec3 p,float u,float v,int light) {
        out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(255,255,255,255).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,1,0).endVertex();
    }
}