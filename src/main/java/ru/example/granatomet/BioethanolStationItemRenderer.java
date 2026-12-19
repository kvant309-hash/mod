package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class BioethanolStationItemRenderer extends GeoItemRenderer<BioethanolStationItem> {
    public BioethanolStationItemRenderer() {
        super(new BioethanolStationItemModel());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        poseStack.pushPose();
        // The source Geo model is authored at block scale. Keep the item compact,
        // like a vanilla block item, while retaining the exact same geometry/texture.
        poseStack.scale(0.5F, 0.5F, 0.5F);
        super.renderByItem(stack, context, poseStack, bufferSource, packedLight, packedOverlay);
        poseStack.popPose();
    }
}