package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class FinskiyBulletRenderer extends EntityRenderer<FinskiyBulletEntity> {
    private static final ResourceLocation MAIN_TEXTURE = new ResourceLocation(GranatometMod.MOD_ID, "textures/item/finskiy_bullet.png");
    private static final ResourceLocation SMALL_TEXTURE = new ResourceLocation(GranatometMod.MOD_ID, "textures/item/finskiy_bullet_small.png");

    public FinskiyBulletRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public void render(FinskiyBulletEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        float scale = entity.isSmall() ? 0.15F : 0.30F;
        pose.scale(scale, scale, scale);
        ResourceLocation texture = entity.isSmall() ? SMALL_TEXTURE : MAIN_TEXTURE;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        var matrix = pose.last().pose();
        int light = packedLight;
        // Camera-facing textured quad. Both projectile classes have independent replaceable PNGs.
        vertex(consumer, matrix, -0.5F, -0.5F, 0, 0, 1, light);
        vertex(consumer, matrix,  0.5F, -0.5F, 0, 1, 1, light);
        vertex(consumer, matrix,  0.5F,  0.5F, 0, 1, 0, light);
        vertex(consumer, matrix, -0.5F,  0.5F, 0, 0, 0, light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, packedLight);
    }

    private static void vertex(VertexConsumer consumer, org.joml.Matrix4f matrix,
                               float x, float y, float z, float u, float v, int light) {
        consumer.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(0)
                .uv2(light)
                .normal(0, 0, 1)
                .endVertex();
    }

    @Override protected int getBlockLightLevel(FinskiyBulletEntity entity, net.minecraft.core.BlockPos pos) {
        return entity.isSmall() ? 4 : super.getBlockLightLevel(entity, pos);
    }
    @Override public ResourceLocation getTextureLocation(FinskiyBulletEntity entity) {
        return entity.isSmall() ? SMALL_TEXTURE : MAIN_TEXTURE;
    }
}
