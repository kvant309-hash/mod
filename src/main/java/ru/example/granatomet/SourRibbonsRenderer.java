package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.WeakHashMap;
import java.util.Map;

public class SourRibbonsRenderer extends EntityRenderer<SourRibbonsEntity> {
    private static final ResourceLocation SEGMENT = new ResourceLocation("granatomet", "textures/entity/sour_ribbon_segment.png");
    private static final ResourceLocation HAND = new ResourceLocation("granatomet", "textures/entity/sour_ribbon_hand.png");
    private static final int ROPE_SEGMENTS = 24;
    private static final int SOLVER_ITERATIONS = 7;
    private static final Map<SourRibbonsEntity, RopeState> ROPE_STATES = new WeakHashMap<>();

    private static final class RopeState {
        final Vec3[] points = new Vec3[ROPE_SEGMENTS + 1];
        final Vec3[] previous = new Vec3[ROPE_SEGMENTS + 1];
        int lastTick = Integer.MIN_VALUE;
        RopeState(Vec3 start, Vec3 end) {
            for (int i = 0; i <= ROPE_SEGMENTS; i++) {
                Vec3 p = start.lerp(end, i / (double) ROPE_SEGMENTS);
                points[i] = p;
                previous[i] = p;
            }
        }
        void step(Vec3 start, Vec3 end, double ropeLength) {
            points[0] = start;
            points[ROPE_SEGMENTS] = end;
            for (int i = 1; i < ROPE_SEGMENTS; i++) {
                Vec3 current = points[i];
                Vec3 velocity = current.subtract(previous[i]).scale(0.965D);
                previous[i] = current;
                points[i] = current.add(velocity).add(0.0D, -0.018D, 0.0D);
            }
            double restLength = Math.max(1.0D, Math.min(12.0D, ropeLength)) / ROPE_SEGMENTS;
            for (int iteration = 0; iteration < SOLVER_ITERATIONS; iteration++) {
                points[0] = start;
                points[ROPE_SEGMENTS] = end;
                for (int i = 0; i < ROPE_SEGMENTS; i++) {
                    Vec3 delta = points[i + 1].subtract(points[i]);
                    double distance = delta.length();
                    if (distance < 1.0E-6D) continue;
                    Vec3 correction = delta.scale((distance - restLength) / distance);
                    if (i == 0) points[i + 1] = points[i + 1].subtract(correction);
                    else if (i + 1 == ROPE_SEGMENTS) points[i] = points[i].add(correction);
                    else {
                        points[i] = points[i].add(correction.scale(0.5D));
                        points[i + 1] = points[i + 1].subtract(correction.scale(0.5D));
                    }
                }
            }
            points[0] = start;
            points[ROPE_SEGMENTS] = end;
        }
    }

    public SourRibbonsRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ResourceLocation getTextureLocation(SourRibbonsEntity entity) { return SEGMENT; }

    @Override public void render(SourRibbonsEntity entity, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        Player owner = entity.owner();
        if (owner != null) {
            Vec3 start = owner.getPosition(partial).add(0, owner.getBbHeight() * 0.78D, 0);
            Vec3 end = entity.getPosition(partial);
            RopeState rope = ROPE_STATES.computeIfAbsent(entity, key -> new RopeState(start, end));
            if (rope.lastTick != entity.tickCount) {
                rope.step(start, end, entity.ropeLength());
                rope.lastTick = entity.tickCount;
            }
            rope.points[0] = start;
            rope.points[ROPE_SEGMENTS] = end;
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(SEGMENT));
            Matrix4f matrix = pose.last().pose();
            for (int i = 0; i < ROPE_SEGMENTS; i++) {
                Vec3 p1 = rope.points[i].subtract(entity.getPosition(partial));
                Vec3 p2 = rope.points[i + 1].subtract(entity.getPosition(partial));
                Vec3 direction = p2.subtract(p1).normalize();
                Vec3 side = direction.cross(new Vec3(0, 0, 1));
                if (side.lengthSqr() < 1.0E-5D) side = direction.cross(new Vec3(1, 0, 0));
                side = side.normalize().scale(0.105D);
                // Every physical segment receives the complete same texture; UVs never shrink or drift along the rope.
                quad(out, matrix, p1.subtract(side), p1.add(side), p2.add(side), p2.subtract(side), 0.0F, 1.0F, light);
            }

            var captured = entity.victim();
            if (captured != null) {
                Vec3 center = captured.position().add(0.0D, captured.getBbHeight() * 0.5D, 0.0D)
                        .subtract(entity.getPosition(partial));
                double rx = Math.max(0.34D, captured.getBbWidth() * 0.58D);
                double rz = rx;
                double halfHeight = Math.max(0.35D, captured.getBbHeight() * 0.43D);
                VertexConsumer coils = buffers.getBuffer(RenderType.entityCutoutNoCull(SEGMENT));
                int steps = 48;
                for (int i = 0; i < steps; i++) {
                    double a = i / (double) steps * Math.PI * 6.0D;
                    double b = (i + 1) / (double) steps * Math.PI * 6.0D;
                    double ya = -halfHeight + (i / (double) steps) * halfHeight * 2.0D;
                    double yb = -halfHeight + ((i + 1) / (double) steps) * halfHeight * 2.0D;
                    Vec3 p1 = center.add(Math.cos(a) * rx, ya, Math.sin(a) * rz);
                    Vec3 p2 = center.add(Math.cos(b) * rx, yb, Math.sin(b) * rz);
                    Vec3 sideA = new Vec3(Math.cos(a), 0.0D, Math.sin(a)).scale(0.075D);
                    Vec3 sideB = new Vec3(Math.cos(b), 0.0D, Math.sin(b)).scale(0.075D);
                    quad(coils, matrix, p1, p1.add(sideA), p2.add(sideB), p2, 0.0F, 1.0F, light);
                }
            }
            VertexConsumer hand = buffers.getBuffer(RenderType.entityCutout(HAND));
            Vec3 c = Vec3.ZERO;
            Vec3 right = new Vec3(0.22, 0, 0), up = new Vec3(0, 0.22, 0);
            quad(hand, matrix, c.subtract(right).subtract(up), c.add(right).subtract(up),
                    c.add(right).add(up), c.subtract(right).add(up), 0, 1, light);
        }
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static void quad(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             float u0, float u1, int light) {
        vertex(out, m, a, u0, 1, light); vertex(out, m, b, u1, 1, light);
        vertex(out, m, c, u1, 0, light); vertex(out, m, d, u0, 0, light);
    }
    private static void vertex(VertexConsumer out, Matrix4f m, Vec3 p, float u, float v, int light) {
        out.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(255,255,255,255).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0,1,0).endVertex();
    }
}