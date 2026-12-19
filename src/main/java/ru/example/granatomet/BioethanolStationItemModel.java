package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BioethanolStationItemModel extends GeoModel<BioethanolStationItem> {
    @Override public ResourceLocation getModelResource(BioethanolStationItem animatable) {
        return new ResourceLocation(GranatometMod.MOD_ID, "geo/bioethanol_station.geo.json");
    }
    @Override public ResourceLocation getTextureResource(BioethanolStationItem animatable) {
        return new ResourceLocation(GranatometMod.MOD_ID, "textures/block/bioethanol.png");
    }
    @Override public ResourceLocation getAnimationResource(BioethanolStationItem animatable) {
        return new ResourceLocation(GranatometMod.MOD_ID, "animations/bioethanol_station.animation.json");
    }
}