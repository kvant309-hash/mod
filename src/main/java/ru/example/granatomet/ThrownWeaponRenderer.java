package ru.example.granatomet;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
public class ThrownWeaponRenderer extends EntityRenderer<ThrownWeaponProjectile>{
 public ThrownWeaponRenderer(EntityRendererProvider.Context c){super(c);}
 @Override public ResourceLocation getTextureLocation(ThrownWeaponProjectile e){return TextureAtlas.LOCATION_BLOCKS;}
 @Override public void render(ThrownWeaponProjectile e,float yaw,float pt,PoseStack p,MultiBufferSource b,int light){
  p.pushPose();p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90.0F-e.getYRot()));p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(e.getXRot()));p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));p.scale(0.85F,0.85F,0.85F);
  ItemStack item=new ItemStack(e.isManagawk()?GranatometMod.MANAGAWK_THROWN_AXE.get():GranatometMod.MALACHITE_AXE.get());
  Minecraft.getInstance().getItemRenderer().renderStatic(item,ItemDisplayContext.GROUND,light,OverlayTexture.NO_OVERLAY,p,b,e.level(),e.getId());
  p.popPose();super.render(e,yaw,pt,p,b,light);
 }
}
