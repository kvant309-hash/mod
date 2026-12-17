package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class MeatHookRenderer extends EntityRenderer<MeatHookProjectile> {
    public MeatHookRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(MeatHookProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(MeatHookProjectile hook, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90.0F - hook.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(hook.getXRot()));
        // Lay the item model flat so its plane is parallel to the ground while flying.
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        // Flip the hook model around its own axis and enlarge it by 20%.
        pose.mulPose(Axis.ZP.rotationDegrees(290.0F));
        pose.scale(-0.90F, 0.90F, 0.90F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                new net.minecraft.world.item.ItemStack(GranatometMod.MEAT_HOOK.get()),
                ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY,
                pose, buffers, hook.level(), hook.getId());
        pose.popPose();

        Player owner = hook.getOwnerPlayer();
        if (owner != null) {
            Vec3 from = new Vec3(0, 0, 0);
            Vec3 to = owner.getPosition(partialTick).add(0.0D, owner.getBbHeight() * 0.72D, 0.0D)
                    .subtract(hook.getPosition(partialTick));
            drawChain(pose, buffers, from, to, packedLight);
        }
        super.render(hook, yaw, partialTick, pose, buffers, packedLight);
    }

    private static void drawChain(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, int light) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        int links = Math.max(2, (int)(length * 2.2D));
        Vec3 side = delta.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 0.001D) side = delta.cross(new Vec3(1, 0, 0));
        side = side.normalize().scale(0.035D);
        Vec3 direction = delta.normalize();
        for (int i = 0; i < links; i++) {
            double a = i / (double) links;
            double b = Math.min(1.0D, a + 0.72D / links);
            Vec3 offset = (i % 2 == 0) ? side : side.scale(-1.0D);
            Vec3 p1 = from.add(delta.scale(a)).add(offset);
            Vec3 p2 = from.add(delta.scale(b)).subtract(offset);
            vertex(consumer, matrix, normal, p1, 135, 145, 150, light, direction);
            vertex(consumer, matrix, normal, p2, 135, 145, 150, light, direction);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, Vec3 p,
                               int r, int g, int b, int light, Vec3 direction) {
        out.vertex(matrix, (float)p.x, (float)p.y, (float)p.z)
                .color(r, g, b, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(normal, (float)direction.x, (float)direction.y, (float)direction.z).endVertex();
    }
}
