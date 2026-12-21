package ru.example.granatomet;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
public class SourRibbonsHitboxRenderer extends EntityRenderer<SourRibbonsHitbox> {
 private static final ResourceLocation TEX=new ResourceLocation("granatomet","textures/entity/sour_ribbon_hitbox.png");
 public SourRibbonsHitboxRenderer(EntityRendererProvider.Context c){super(c);}
 @Override public ResourceLocation getTextureLocation(SourRibbonsHitbox e){return TEX;}
 @Override public void render(SourRibbonsHitbox e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
  pose.pushPose(); pose.scale(0.28F,0.28F,0.28F);
  Minecraft.getInstance().getItemRenderer().renderStatic(new net.minecraft.world.item.ItemStack(GranatometMod.SOUR_RIBBONS.get()),ItemDisplayContext.GROUND,light,OverlayTexture.NO_OVERLAY,pose,buffers,e.level(),e.getId());
  pose.popPose(); super.render(e,yaw,partial,pose,buffers,light);
 }
}