package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.awt.Color;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PsyTerrorOverlay {
    private static final ResourceLocation[] VISIONS = new ResourceLocation[] {
            new ResourceLocation(GranatometMod.MOD_ID, "textures/gui/psy_vision_1.png"),
            new ResourceLocation(GranatometMod.MOD_ID, "textures/gui/psy_vision_2.png"),
            new ResourceLocation(GranatometMod.MOD_ID, "textures/gui/psy_vision_3.png"),
            new ResourceLocation(GranatometMod.MOD_ID, "textures/gui/psy_vision_4.png")
    };

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.hasEffect(GranatometMod.PSY_TERROR.get())) return;

        long time = System.currentTimeMillis();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        var gui = event.getGuiGraphics();
        float pulse = (float)(0.5D + 0.5D * Math.sin(time / 105.0D));

        // Strong chromatic interference across the whole screen.
        RenderSystem.enableBlend();
        for (int y = 0; y < height; y += 3) {
            float hue = (float)((time / 1700.0D + y / (double)Math.max(1, height)) % 1.0D);
            int rgb = Color.HSBtoRGB(hue, 1.0F, 1.0F);
            int alpha = 18 + (int)(pulse * 38.0F);
            int wave = (int)(Math.sin(y * 0.075D + time / 95.0D) * 18.0D);
            gui.fill(wave, y, width + wave, Math.min(height, y + 3), (alpha << 24) | (rgb & 0x00FFFFFF));
        }
        int flashAlpha = 12 + (int)(pulse * 24.0F);
        gui.fill(0, 0, width, height, (flashAlpha << 24) | 0x00A020FF);

        // Each vision flashes in at a pseudo-random interval, fills the screen, then fades away.
        // The gaps and durations vary so the sequence does not look like a slideshow.
        long cycle = time / 1450L;
        long local = time % 1450L;
        long seed = cycle * 1103515245L + 12345L;
        int delay = 100 + (int)(Math.abs(seed >> 8) % 360L);
        int duration = 420 + (int)(Math.abs(seed >> 16) % 430L);
        if (local >= delay && local <= delay + duration) {
            int index = (int)(Math.abs(seed >> 24) % VISIONS.length);
            int elapsed = (int)(local - delay);
            int fadeIn = Math.min(1, elapsed / 110.0F) == 1 ? 255 : (int)(elapsed / 110.0F * 255.0F);
            int remaining = (int)(delay + duration - local);
            int fadeOut = remaining < 240 ? Math.max(0, (int)(remaining / 240.0F * 255.0F)) : 255;
            int alpha = Math.min(fadeIn, fadeOut);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha / 255.0F);
            gui.blit(VISIONS[index], 0, 0, 0, 0, width, height, 128, 128);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.disableBlend();
    }

}
