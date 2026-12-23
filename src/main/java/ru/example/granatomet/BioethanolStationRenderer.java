package ru.example.granatomet;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class BioethanolStationRenderer extends GeoBlockRenderer<BioethanolStationBlockEntity> {
    public BioethanolStationRenderer(BlockEntityRendererProvider.Context context) {
        super(new BioethanolStationBlockModel());
    }

    @Override
    public boolean shouldRenderOffScreen(BioethanolStationBlockEntity entity) {
        return true;
    }
}
