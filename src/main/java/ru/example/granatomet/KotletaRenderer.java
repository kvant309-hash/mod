package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class KotletaRenderer extends EntityRenderer<KotletaEntity> {
    private final KotletaModel<KotletaEntity> model;
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GranatometMod.MOD_ID, "textures/item/kotleto.png");

    public KotletaRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new KotletaModel<>(context.bakeLayer(KotletaModel.LAYER_LOCATION));
    }

    @Override
    public void render(KotletaEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        float scale = Math.max(0.001F, entity.getVisualScale());
        pose.pushPose();
        pose.translate(0.0D, 1.2D, 0.0D);
        pose.scale(scale, scale, scale);
        model.setupAnim(entity, 0, 0, entity.tickCount + partialTick, 0, 0);
        model.renderToBuffer(pose, buffer.getBuffer(model.renderType(TEXTURE)), packedLight,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, packedLight);
    }

    @Override public ResourceLocation getTextureLocation(KotletaEntity entity) { return TEXTURE; }
}
