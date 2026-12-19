package ru.example.granatomet;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class BioethanolStationRenderer extends GeoBlockRenderer<BioethanolStationBlockEntity> {
    public BioethanolStationRenderer() {
        super(new BioethanolStationBlockModel());
    }

    @Override
    public boolean shouldRenderOffScreen(BioethanolStationBlockEntity entity) {
        return true;
    }
}
