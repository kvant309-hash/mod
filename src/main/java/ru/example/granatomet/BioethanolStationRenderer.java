package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class BioethanolStationRenderer extends GeoBlockRenderer<BioethanolStationBlockEntity> {
    public BioethanolStationRenderer(BlockEntityRendererProvider.Context context) {
        super(new BioethanolStationBlockModel());
    }

    @Override
    public void render(BioethanolStationBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        super.render(entity, partialTick, poseStack, bufferSource, LightTexture.FULL_BRIGHT, packedOverlay);
    }
}
