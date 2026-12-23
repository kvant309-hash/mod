package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class DagonBeamRenderer extends EntityRenderer<DagonBeamEntity> {
    private static final ResourceLocation REQUIRED_RENDERER_TEXTURE =
            new ResourceLocation(GranatometMod.MOD_ID, "textures/item/dagon.png");
    private static final float REVEAL_TICKS = 3.0F;
    private static final int CORE_RING_COUNT = 24;

    public DagonBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DagonBeamEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return true;
    }

    @Override
    public void render(DagonBeamEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 axis = entity.getEndOffset();
        double length = axis.length();
        if (length < 0.05D) {
            return;
        }

        double revealProgress = Math.min(1.0D,
                Math.max(0.0D, (entity.tickCount + partialTick) / REVEAL_TICKS));
        if (revealProgress <= 0.0D) {
            return;
        }

        Vec3 direction = axis.normalize();
        Vec3 side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-5D) {
            side = direction.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        Vec3 vertical = side.cross(direction).normalize();

        float phase = entity.getPhase() + (entity.tickCount + partialTick) * 0.045F;
        int segments = Math.max(120, (int) Math.ceil(length * 18.0D));
        VertexConsumer consumer = buffer.getBuffer(RenderType.lines());
        Matrix4f positionMatrix = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();

        for (int strand = 0; strand < DagonBeamEntity.THREAD_COUNT; strand++) {
            Vec3 previous = DagonBeamEntity.getThreadPoint(axis, side, vertical, strand, phase, 0.0D);
            for (int segment = 1; segment <= segments; segment++) {
                double progress = segment / (double) segments;
                if (progress > revealProgress) {
                    break;
                }

                Vec3 current = DagonBeamEntity.getThreadPoint(
                        axis, side, vertical, strand, phase, progress);
                Vec3 lineDirection = current.subtract(previous).normalize();
                double fade = Math.pow(Math.sin(Math.PI * progress), 0.38D);
                int[] color = colorAt(progress, strand, phase);
                int alpha = (int) Math.round(255.0D * fade);

                emitLine(consumer, positionMatrix, normalMatrix, previous, current,
                        lineDirection, color[0], color[1], color[2], alpha);
                previous = current;
            }
        }

        renderTriangularCore(consumer, positionMatrix, normalMatrix,
                axis, side, vertical, phase, revealProgress);
    }

    private static void renderTriangularCore(VertexConsumer consumer,
                                             Matrix4f positionMatrix,
                                             Matrix3f normalMatrix,
                                             Vec3 axis, Vec3 side, Vec3 vertical,
                                             float phase, double revealProgress) {
        Vec3[] previousRing = null;

        for (int ringIndex = 0; ringIndex <= CORE_RING_COUNT; ringIndex++) {
            double progress = ringIndex / (double) CORE_RING_COUNT;
            if (progress > revealProgress) {
                break;
            }

            double envelope = Math.pow(Math.sin(Math.PI * progress), 0.42D);
            double radius = 0.018D + envelope * 0.047D;
            double rotation = phase * 0.72D + progress * Math.PI * 5.0D;
            Vec3 center = axis.scale(progress);
            Vec3[] ring = new Vec3[3];

            for (int vertexIndex = 0; vertexIndex < 3; vertexIndex++) {
                double angle = rotation + Math.PI * 2.0D * vertexIndex / 3.0D;
                ring[vertexIndex] = center
                        .add(side.scale(Math.cos(angle) * radius))
                        .add(vertical.scale(Math.sin(angle) * radius));
            }

            double fade = Math.pow(Math.sin(Math.PI * progress), 0.28D);
            int red = 255;
            int green = (int) Math.round(246.0D - 142.0D * progress);
            int blue = (int) Math.round(112.0D * (1.0D - progress));
            int alpha = (int) Math.round(245.0D * fade);

            for (int vertexIndex = 0; vertexIndex < 3; vertexIndex++) {
                Vec3 start = ring[vertexIndex];
                Vec3 end = ring[(vertexIndex + 1) % 3];
                emitCoreEdge(consumer, positionMatrix, normalMatrix, start, end,
                        red, green, blue, alpha);

                if (previousRing != null) {
                    emitCoreEdge(consumer, positionMatrix, normalMatrix,
                            previousRing[vertexIndex], start, red, green, blue, alpha);
                }
            }

            previousRing = ring;
        }
    }

    private static int[] colorAt(double progress, int strand, float phase) {
        double flicker = 0.5D + 0.5D * Math.sin(strand * 2.399963229728653D
                + phase * 0.8D + progress * 9.0D);
        int red = 255;
        int green = (int) Math.round(232.0D - 148.0D * progress + 18.0D * flicker);
        int blue = (int) Math.round(150.0D * (1.0D - progress) * (1.0D - progress)
                + 7.0D + 18.0D * flicker);

        if (strand % 4 == 0) {
            green = Math.min(255, green + (int) Math.round(18.0D * (1.0D - progress)));
            blue = Math.min(255, blue + (int) Math.round(24.0D * (1.0D - progress)));
        }

        return new int[]{red, Math.max(0, Math.min(255, green)), Math.max(0, Math.min(255, blue))};
    }

    private static void emitCoreEdge(VertexConsumer consumer,
                                     Matrix4f positionMatrix,
                                     Matrix3f normalMatrix,
                                     Vec3 start, Vec3 end,
                                     int red, int green, int blue, int alpha) {
        Vec3 difference = end.subtract(start);
        if (difference.lengthSqr() < 1.0E-10D) {
            return;
        }
        emitLine(consumer, positionMatrix, normalMatrix, start, end,
                difference.normalize(), red, green, blue, alpha);
    }

    private static void emitLine(VertexConsumer consumer, Matrix4f positionMatrix, Matrix3f normalMatrix,
                                 Vec3 start, Vec3 end, Vec3 direction,
                                 int red, int green, int blue, int alpha) {
        vertex(consumer, positionMatrix, normalMatrix, start, direction, red, green, blue, alpha);
        vertex(consumer, positionMatrix, normalMatrix, end, direction, red, green, blue, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f positionMatrix, Matrix3f normalMatrix,
                               Vec3 point, Vec3 direction,
                               int red, int green, int blue, int alpha) {
        consumer.vertex(positionMatrix, (float) point.x, (float) point.y, (float) point.z)
                .color(red, green, blue, alpha)
                .normal(normalMatrix, (float) direction.x, (float) direction.y, (float) direction.z)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(DagonBeamEntity entity) {
        return REQUIRED_RENDERER_TEXTURE;
    }
}
