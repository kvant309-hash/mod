package ru.example.granatomet;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PocketGlitchOverlay {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static int ticksRemaining;
    private static int combo;
    private static long triggerTime;

    private static TextureTarget shaderTarget;
    private static PostPass psychedelicPass;
    private static PostPass copyPass;
    private static ResourceManager shaderResourceManager;
    private static int targetWidth;
    private static int targetHeight;
    private static Uniform timeUniform;
    private static Uniform strengthUniform;
    private static Uniform comboUniform;
    private static Uniform resolutionUniform;

    private PocketGlitchOverlay() {
    }

    public static void trigger(int currentCombo) {
        combo = Math.max(combo, currentCombo);
        ticksRemaining = 100;
        triggerTime = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
        if (ticksRemaining == 0) {
            combo = 0;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof PocketBilliardsScreen)) {
            releasePipeline();
        }
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof PocketBilliardsScreen) || ticksRemaining <= 0) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        RenderTarget mainTarget = minecraft.getMainRenderTarget();
        if (!ensurePipeline(minecraft, mainTarget)) {
            return;
        }

        float elapsedSeconds = (System.currentTimeMillis() - triggerTime) / 1000.0F;
        float fade = Math.max(0.0F, Math.min(1.0F, ticksRemaining / 100.0F));
        float strength = Math.min(1.0F, 0.45F + Math.min(combo, 12) * 0.055F) * fade;
        float comboStrength = Math.min(1.0F, 0.2F + combo * 0.07F);

        try {
            timeUniform.set(elapsedSeconds);
            strengthUniform.set(strength);
            comboUniform.set(comboStrength);
            resolutionUniform.set((float) targetWidth, (float) targetHeight);

            psychedelicPass.process(event.getPartialTick());
            copyPass.process(event.getPartialTick());
        } catch (RuntimeException exception) {
            LOGGER.error("Не удалось применить психоделический шейдер кармана", exception);
            releasePipeline();
            ticksRemaining = 0;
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
        if (mainTarget.width <= 0 || mainTarget.height <= 0) {
            return false;
        }

        try {
            targetWidth = mainTarget.width;
            targetHeight = mainTarget.height;
            shaderResourceManager = currentResources;
            shaderTarget = new TextureTarget(targetWidth, targetHeight, false, false);
            psychedelicPass = new PostPass(currentResources, "granatomet:pocket_trip", mainTarget, shaderTarget);
            copyPass = new PostPass(currentResources, "blit", shaderTarget, mainTarget);

            timeUniform = psychedelicPass.getEffect().getUniform("Time");
            strengthUniform = psychedelicPass.getEffect().getUniform("Strength");
            comboUniform = psychedelicPass.getEffect().getUniform("Combo");
            resolutionUniform = psychedelicPass.getEffect().getUniform("Resolution");

            if (timeUniform == null || strengthUniform == null || comboUniform == null || resolutionUniform == null) {
                throw new IllegalStateException("В программе granatomet:pocket_trip отсутствует обязательный uniform");
            }
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Не удалось загрузить постобработку кармана", exception);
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
        comboUniform = null;
        resolutionUniform = null;
    }
}
