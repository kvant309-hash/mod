package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;

public class FirecrackerEntityRenderer<T extends Entity> extends EntityRenderer<T> {
    private final ItemStack display;
    public FirecrackerEntityRenderer(EntityRendererProvider.Context context, ItemStack display) {
        super(context);
        this.display = display;
        this.shadowRadius = 0.35F;
    }
    @Override public void render(T entity, float yaw, float partialTick, PoseStack pose,
                                 MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.translate(0.0D, 0.15D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(1.5F, 1.5F, 1.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(display, ItemDisplayContext.GROUND,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }
    @Override public ResourceLocation getTextureLocation(T entity) {
        return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;
    }
}
