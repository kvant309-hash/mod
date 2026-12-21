package ru.example.granatomet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
public class SourRibbonsHitboxRenderer extends EntityRenderer<SourRibbonsHitbox> {
 private static final ResourceLocation TEX=new ResourceLocation("granatomet","textures/entity/sour_ribbon_hitbox.png");
 public SourRibbonsHitboxRenderer(EntityRendererProvider.Context c){super(c);}
 @Override public ResourceLocation getTextureLocation(SourRibbonsHitbox e){return TEX;}
 @Override public void render(SourRibbonsHitbox e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
  pose.pushPose(); pose.mulPose(entityRenderDispatcher.cameraOrientation()); pose.scale(0.55F,0.55F,0.55F);
  VertexConsumer out=buffers.getBuffer(RenderType.entityCutout(TEX)); var m=pose.last().pose();
  out.vertex(m,-0.5F,-0.5F,0).color(255,255,255,255).uv(0,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,0,1).endVertex();
  out.vertex(m,0.5F,-0.5F,0).color(255,255,255,255).uv(1,1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,0,1).endVertex();
  out.vertex(m,0.5F,0.5F,0).color(255,255,255,255).uv(1,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,0,1).endVertex();
  out.vertex(m,-0.5F,0.5F,0).color(255,255,255,255).uv(0,0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,0,1).endVertex();
  pose.popPose(); super.render(e,yaw,partial,pose,buffers,light);
 }
}