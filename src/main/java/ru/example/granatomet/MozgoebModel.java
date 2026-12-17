package ru.example.granatomet;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
public class MozgoebModel extends GeoModel<MozgoebEntity>{
 @Override public ResourceLocation getModelResource(MozgoebEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"geo/mozgoeb.geo.json");}
 @Override public ResourceLocation getTextureResource(MozgoebEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"textures/entity/mozgoeb.png");}
 @Override public ResourceLocation getAnimationResource(MozgoebEntity e){return new ResourceLocation(GranatometMod.MOD_ID,"animations/mozgoeb.animation.json");}
}
