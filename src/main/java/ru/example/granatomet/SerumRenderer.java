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
    private static final int WAVE_SEGMENTS = 144;
    private static final double WAVE_CYCLES = 3.0D;
    private static final double TWO_PI = Math.PI * 2.0D;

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
            phase += 0.2F;
            soundTicks++;
            var stack = minecraft.player.getMainHandItem();
            if (!SerumItem.isMuted(stack) && soundTicks >= 8) {
                soundTicks = 0;
                float pitch = 0.65F + (SerumItem.getOctave(stack) + 2) * 0.16F
                        + (SerumItem.getWave(stack) == 1 ? 0.22F : 0.0F);
                minecraft.player.level().playLocalSound(minecraft.player.getX(), minecraft.player.getY(),
                        minecraft.player.getZ(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.value(),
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
        Vec3 horizontalDirection = new Vec3(direction.x, 0.0D, direction.z);
        Vec3 horizontalSide = new Vec3(horizontalDirection.z, 0.0D, -horizontalDirection.x);
        if (horizontalSide.lengthSqr() < 1.0E-5D) {
            double yaw = Math.toRadians(minecraft.player.getYRot());
            horizontalSide = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        } else {
            horizontalSide = horizontalSide.normalize();
        }

        ItemSettings settings = ItemSettings.read(minecraft.player.getMainHandItem());
        double length = settings.wave == 0 ? 24.0D : 8.0D;
        double amplitudeScale = settings.amplitude * 0.025D;
        PoseStack poseStack = event.getPoseStack();
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());

        for (int waveIndex = 0; waveIndex < settings.unison; waveIndex++) {
            double laneOffset = (waveIndex - (settings.unison - 1) * 0.5D) * 0.09D;
            Vec3 previous = point(start, direction, horizontalSide, 0.0D, laneOffset,
                    length, settings.wave, amplitudeScale);
            double previousWaveValue = waveValue(0.0D, settings.wave);

            for (int segment = 1; segment <= WAVE_SEGMENTS; segment++) {
                double t = segment / (double)WAVE_SEGMENTS;
                Vec3 current = point(start, direction, horizontalSide, t, laneOffset,
                        length, settings.wave, amplitudeScale);
                double currentWaveValue = waveValue(t, settings.wave);

                // A sawtooth has a real discontinuity at its reset point. Do not
                // draw a diagonal connector across that reset.
                boolean sawReset = settings.wave == 0
                        && currentWaveValue - previousWaveValue < -1.0D;
                if (!sawReset) {
                    double envelope = Math.pow(Math.sin(Math.PI * t), 0.45D);
                    int alpha = (int)Math.round(255.0D * alphaProgress * envelope);
                    emit(consumer, pose, normal, previous, current, 245, 255, alpha);
                }

                previous = current;
                previousWaveValue = currentWaveValue;
            }
        }

        buffers.endBatch(RenderType.lines());
    }

    private static Vec3 point(Vec3 start, Vec3 direction, Vec3 horizontalSide, double t,
                              double laneOffset, double length, int wave, double amplitudeScale) {
        double envelope = Math.sin(Math.PI * t);
        double lateralOffset = (waveValue(t, wave) * amplitudeScale + laneOffset) * envelope;
        return start.add(direction.scale(length * t)).add(horizontalSide.scale(lateralOffset));
    }

    private static double waveValue(double t, int wave) {
        double spatialPhase = TWO_PI * WAVE_CYCLES * t - phase;
        if (wave == 0) {
            double cycle = spatialPhase / TWO_PI;
            return 2.0D * (cycle - Math.floor(cycle + 0.5D));
        }
        return Math.sin(spatialPhase);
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
