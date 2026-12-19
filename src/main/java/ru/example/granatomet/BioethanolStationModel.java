package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BioethanolStationModel extends GeoModel<BioethanolStationBlockEntity> {
    @Override
    public ResourceLocation getModelResource(BioethanolStationBlockEntity animatable) {
        return new ResourceLocation(GranatometMod.MOD_ID, "geo/bioethanol_station.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BioethanolStationBlockEntity animatable) {
        return new ResourceLocation(GranatometMod.MOD_ID, "textures/block/bioethanol.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BioethanolStationBlockEntity animatable) {
        return null;
    }
}