package ru.example.granatomet;

import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class BioethanolStationRenderer extends GeoBlockRenderer<BioethanolStationBlockEntity> {
    public BioethanolStationRenderer() {
        super(new BioethanolStationBlockModel());
    }
}