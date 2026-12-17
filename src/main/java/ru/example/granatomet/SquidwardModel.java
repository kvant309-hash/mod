package ru.example.granatomet;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
public class SquidwardModel extends GeoModel<SquidwardEntity>{
 @Override public ResourceLocation getModelResource(SquidwardEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"geo/squidward.geo.json");}
 @Override public ResourceLocation getTextureResource(SquidwardEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"textures/entity/squidward.png");}
 @Override public ResourceLocation getAnimationResource(SquidwardEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"animations/squidward.animation.json");}
 @Override public void setCustomAnimations(SquidwardEntity e,long id,AnimationState<SquidwardEntity> state){
  super.setCustomAnimations(e,id,state);
  getBone("all").ifPresent(b->{
   float s=e.getScaleFactor();
   b.setScaleX(s);b.setScaleY(s);b.setScaleZ(s);
   // GeckoLib's entity renderer applies yaw, but not the full swimming pitch.
   // Rotate the complete authored model so the squid points along its lunge vector.
   b.setRotX((float)Math.toRadians(e.getXRot()));
  });
 }
}
