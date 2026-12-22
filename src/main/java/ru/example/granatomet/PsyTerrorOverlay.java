package ru.example.granatomet;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import java.io.IOException;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PsyTerrorOverlay {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static TextureTarget shaderTarget;
    private static PostPass psychedelicPass;
    private static PostPass copyPass;
    private static ResourceManager shaderResourceManager;
    private static int targetWidth;
    private static int targetHeight;
    private static Uniform timeUniform;
    private static Uniform strengthUniform;
    private static Uniform resolutionUniform;
    private static long activationTime;

    private PsyTerrorOverlay() {
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null
                || !minecraft.player.hasEffect(GranatometMod.PSY_TERROR.get())) {
            releasePipeline();
            return;
        }

        RenderTarget mainTarget = minecraft.getMainRenderTarget();
        if (!ensurePipeline(minecraft, mainTarget)) return;

        long now = System.nanoTime();
        if (activationTime == 0L) activationTime = now;
        float elapsedSeconds = (now - activationTime) / 1_000_000_000.0F;
        var effect = minecraft.player.getEffect(GranatometMod.PSY_TERROR.get());
        float durationPulse = effect == null ? 0.0F
                : Math.min(1.0F, effect.getDuration() / 100.0F);
        float strength = 0.72F + 0.18F * durationPulse;

        try {
            timeUniform.set(elapsedSeconds);
            strengthUniform.set(strength);
            resolutionUniform.set((float) targetWidth, (float) targetHeight);
            psychedelicPass.process(event.getPartialTick());
            copyPass.process(event.getPartialTick());
        } catch (RuntimeException exception) {
            LOGGER.error("Не удалось применить постобработку PSI-излучения", exception);
            releasePipeline();
        } finally {
            mainTarget.bindWrite(true);
        }
    }

    private static boolean ensurePipeline(Minecraft minecraft, RenderTarget mainTarget) {
        ResourceManager currentResources = minecraft.getResourceManager();
        if (psychedelicPass != null && copyPass != null && shaderTarget != null
                && shaderResourceManager == currentResources
                && targetWidth == mainTarget.width && targetHeight == mainTarget.height) {
            return true;
        }

        releasePipeline();
        if (mainTarget.width <= 0 || mainTarget.height <= 0) return false;

        try {
            targetWidth = mainTarget.width;
            targetHeight = mainTarget.height;
            shaderResourceManager = currentResources;
            shaderTarget = new TextureTarget(targetWidth, targetHeight, false, false);
            psychedelicPass = new PostPass(currentResources, "granatomet:psi_turbulence", mainTarget, shaderTarget);
            copyPass = new PostPass(currentResources, "blit", shaderTarget, mainTarget);

            timeUniform = psychedelicPass.getEffect().getUniform("Time");
            strengthUniform = psychedelicPass.getEffect().getUniform("Strength");
            resolutionUniform = psychedelicPass.getEffect().getUniform("Resolution");
            if (timeUniform == null || strengthUniform == null || resolutionUniform == null) {
                throw new IllegalStateException("В программе granatomet:psi_turbulence отсутствует обязательный uniform");
            }
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Не удалось загрузить постобработку PSI-излучения", exception);
            releasePipeline();
            return false;
        }
    }

    private static void releasePipeline() {
        if (psychedelicPass != null) {
            psychedelicPass.close();
            psychedelicPass = null;
        }
        if (copyPass != null) {
            copyPass.close();
            copyPass = null;
        }
        if (shaderTarget != null) {
            shaderTarget.destroyBuffers();
            shaderTarget = null;
        }
        shaderResourceManager = null;
        targetWidth = 0;
        targetHeight = 0;
        timeUniform = null;
        strengthUniform = null;
        resolutionUniform = null;
        activationTime = 0L;
    }
}
