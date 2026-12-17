package ru.example.granatomet;

import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Uses the animated GeoModel in GUI, first-person and third-person item contexts. */
public class FinskiyIceRenderer extends GeoItemRenderer<FinskiyIceItem> {
    public FinskiyIceRenderer() {
        super(new FinskiyIceModel());
        addRenderLayer(new FinskiyIceHandsLayer(this));
    }
}
