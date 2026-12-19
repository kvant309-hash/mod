package ru.example.granatomet;

import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Uses the station's world GeoModel for GUI, inventory and hand rendering. */
public class BioethanolStationItemRenderer extends GeoItemRenderer<BioethanolStationItem> {
    public BioethanolStationItemRenderer() {
        super(new BioethanolStationItemModel());
    }
}