package ru.example.granatomet;

import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Uses the exact station block geometry and texture for its BlockItem representation. */
public class BioethanolStationItemRenderer extends GeoItemRenderer<BioethanolStationItem> {
    public BioethanolStationItemRenderer() {
        super(new BioethanolStationItemModel());
    }
}
