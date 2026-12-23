package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = Dist.CLIENT)
public final class SerumRenderer {
    private static float visibility;
    private static float previousVisibility;
    private static float phase;
    private static int soundTicks;

    private SerumRenderer() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        previousVisibility = visibility;
        boolean active = minecraft.player != null && minecraft.screen == null
                && minecraft.player.getMainHandItem().getItem() instanceof SerumItem
                && minecraft.options.keyAttack.isDown();
        visibility = active ? Math.min(1.0F, visibility + 1.0F / 6.0F)
                : Math.max(0.0F, visibility - 1.0F / 6.0F);
        if (active) {
            phase += 0.075F;
            soundTicks++;
            var stack = minecraft.player.getMainHandItem();
            if (!SerumItem.isMuted(stack) && soundTicks >= 8) {
                soundTicks = 0;
                float pitch = 0.65F + (SerumItem.getOctave(stack) + 2) * 0.16F
                        + (SerumItem.getWave(stack) == 1 ? 0.22F : 0.0F);
                minecraft.player.level().playLocalSound(minecraft.player.getX(), minecraft.player.getY(),
                        minecraft.player.getZ(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.10F, pitch, false);
            }
        } else {
            soundTicks = 0;
        }
    }

    @SubscribeEvent
    public static void renderBeam(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || visibility <= 0.0F) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof SerumItem)) return;
        float alphaProgress = previousVisibility
                + (visibility - previousVisibility) * event.getPartialTick();
        if (alphaProgress <= 0.0F) return;

        Vec3 camera = event.getCamera().getPosition();
        Vec3 start = minecraft.player.getEyePosition(event.getPartialTick()).subtract(camera);
        Vec3 direction = minecraft.player.getViewVector(event.getPartialTick()).normalize();
        Vec3 side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 1.0E-5D) side = direction.cross(new Vec3(1.0D, 0.0D, 0.0D));
        side = side.normalize();
        Vec3 vertical = side.cross(direction).normalize();
        ItemSettings settings = ItemSettings.read(minecraft.player.getMainHandItem());
        double length = settings.wave == 0 ? 24.0D : 8.0D;
        int strands = (settings.unison + 4) * 3;
        int segments = 96;
        PoseStack poseStack = event.getPoseStack();
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());

        for (int strand = 0; strand < strands; strand++) {
            Vec3 previous = point(start, direction, side, vertical, strand, strands, 0.0D,
                    length, settings.wave, settings.amplitude);
            for (int segment = 1; segment <= segments; segment++) {
                double t = segment / (double) segments;
                Vec3 current = point(start, direction, side, vertical, strand, strands, t,
                        length, settings.wave, settings.amplitude);
                double envelope = Math.pow(Math.sin(Math.PI * t), 0.45D);
                int alpha = (int)Math.round(255.0D * alphaProgress * envelope);
                int green = settings.wave == 0 ? 245 : 210;
                int blue = 255;
                emit(consumer, pose, normal, previous, current, green, blue, alpha);
                previous = current;
            }
        }

        if (settings.wave == 0 && settings.unison > 1) {
            for (int jump = 1; jump <= settings.unison; jump++) {
                double t = 0.18D + jump * 0.19D;
                Vec3 forkStart = point(start, direction, side, vertical, 0, strands, t,
                        length, settings.wave, settings.amplitude);
                Vec3 forkEnd = forkStart.add(side.scale((jump % 2 == 0 ? 1.0D : -1.0D) * (0.25D + jump * 0.14D)))
                        .add(vertical.scale(0.12D + jump * 0.05D))
                        .add(direction.scale(1.1D));
                emit(consumer, pose, normal, forkStart, forkEnd, 255, 255,
                        (int)(220.0F * alphaProgress));
            }
        }
        buffers.endBatch(RenderType.lines());
    }

    private static Vec3 point(Vec3 start, Vec3 direction, Vec3 side, Vec3 vertical,
                              int strand, int strands, double t, double length,
                              int wave, int amplitude) {
        double offset = (strand - (strands - 1) * 0.5D) * 0.035D;
        double envelope = Math.sin(Math.PI * t);
        double displacement;
        if (wave == 0) {
            double cycle = t * (2.0D + amplitude * 0.16D) + phase * 0.35D + strand * 0.13D;
            displacement = (2.0D * (cycle - Math.floor(cycle + 0.5D))) * 0.11D * envelope;
        } else {
            displacement = Math.sin(t * Math.PI * 4.0D + phase + strand * 0.2D)
                    * 0.18D * envelope;
        }
        return start.add(direction.scale(length * t))
                .add(side.scale(displacement + offset))
                .add(vertical.scale(Math.sin(t * Math.PI * 6.0D + phase) * 0.035D * envelope));
    }

    private static void emit(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                             Vec3 start, Vec3 end, int green, int blue, int alpha) {
        Vec3 direction = end.subtract(start).normalize();
        vertex(consumer, pose, normal, start, direction, green, blue, alpha);
        vertex(consumer, pose, normal, end, direction, green, blue, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                               Vec3 point, Vec3 direction, int green, int blue, int alpha) {
        consumer.vertex(pose, (float)point.x, (float)point.y, (float)point.z)
                .color(30, green, blue, Math.max(0, Math.min(255, alpha)))
                .normal(normal, (float)direction.x, (float)direction.y, (float)direction.z)
                .endVertex();
    }

    private static final class ItemSettings {
        private final int wave;
        private final int amplitude;
        private final int unison;

        private ItemSettings(int wave, int amplitude, int unison) {
            this.wave = wave;
            this.amplitude = amplitude;
            this.unison = unison;
        }

        private static ItemSettings read(net.minecraft.world.item.ItemStack stack) {
            return new ItemSettings(SerumItem.getWave(stack), SerumItem.getAmplitude(stack),
                    SerumItem.getUnison(stack));
        }
    }
}
