package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class StaffOfExtinctionModel extends GeoModel<StaffOfExtinctionItem> {
    private static final ResourceLocation MODEL = new ResourceLocation(GranatometMod.MOD_ID, "geo/staff_of_extinction.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation(GranatometMod.MOD_ID, "textures/item/staff_of_extinction.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation(GranatometMod.MOD_ID, "animations/staff_of_extinction.animation.json");
    @Override public ResourceLocation getModelResource(StaffOfExtinctionItem animatable) { return MODEL; }
    @Override public ResourceLocation getTextureResource(StaffOfExtinctionItem animatable) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(StaffOfExtinctionItem animatable) { return ANIMATION; }
}
