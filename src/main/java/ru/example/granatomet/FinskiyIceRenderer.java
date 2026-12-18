package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Animated rifle in-world; a separate static placeholder icon in inventory/hotbar GUI. */
public class FinskiyIceRenderer extends GeoItemRenderer<FinskiyIceItem> {
    public FinskiyIceRenderer() {
        super(new FinskiyIceModel());
        addRenderLayer(new FinskiyIceHandsLayer(this));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        super.renderByItem(stack, context, poseStack, bufferSource, packedLight, packedOverlay);
    }

    @Override
    protected void renderInGui(ItemDisplayContext context, PoseStack poseStack,
                               MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        setupLightingForGuiRender();
        poseStack.pushPose();
        poseStack.translate(8.0F / 16.0F, -18.0F / 16.0F, 0.0F);
        ItemStack icon = new ItemStack(GranatometMod.FINSKIY_ICE_GUI_ICON.get());
        mc.getItemRenderer().renderStatic(icon, ItemDisplayContext.NONE, packedLight, packedOverlay,
                poseStack, bufferSource, mc.level, 0);
        poseStack.popPose();
    }
}