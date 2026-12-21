package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.awt.Color;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PocketGlitchOverlay {
    private static int ticksRemaining;
    private static int combo;
    private static long triggerTime;

    private PocketGlitchOverlay() {
    }

    public static void trigger(int currentCombo) {
        combo = Math.max(combo, currentCombo);
        ticksRemaining = 100;
        triggerTime = System.currentTimeMillis();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ticksRemaining > 0) ticksRemaining--;
        if (ticksRemaining == 0) combo = 0;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || ticksRemaining <= 0) return;
        renderEffect(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight());
    }

    public static void renderEffect(GuiGraphics graphics, int width, int height) {
        if (ticksRemaining <= 0 || width <= 0 || height <= 0) return;

        float fade = Math.min(1.0F, ticksRemaining / 18.0F);
        float strength = Math.min(1.0F, 0.26F + combo * 0.055F) * fade;
        long time = System.currentTimeMillis() - triggerTime;
        float pulse = (float) (0.5D + 0.5D * Math.sin(time / 53.0D));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        for (int y = 0; y < height; y += 2) {
            double wave = Math.sin(y * 0.087D + time / 67.0D) * 13.0D * strength;
            int offset = (int) Math.round(wave);
            float hue = (float) ((time / 1700.0D + y / (double) Math.max(1, height)) % 1.0D);
            int rgb = Color.HSBtoRGB(hue, 1.0F, 1.0F) & 0x00FFFFFF;
            int alpha = Math.min(110, (int) (18.0F + pulse * 48.0F * strength));
            graphics.fill(offset, y, width + offset, Math.min(height, y + 2), (alpha << 24) | rgb);
        }

        for (int band = 0; band < 5; band++) {
            long seed = time / 85L + band * 7919L;
            int y = Math.floorMod(seed * 37L, Math.max(1, height));
            int bandHeight = 2 + (int) Math.floorMod(seed * 13L, 7L);
            int shift = (int) Math.round(Math.sin(time / 41.0D + band) * 20.0D * strength);
            int alpha = Math.min(100, (int) (34.0F + 44.0F * strength));
            int tint = band % 2 == 0 ? 0x00FF284D : 0x0000E6FF;
            graphics.fill(shift, y, width + shift, Math.min(height, y + bandHeight),
                    (alpha << 24) | tint);
        }

        int flashAlpha = Math.min(50, (int) (9.0F + pulse * 23.0F * strength));
        graphics.fill(0, 0, width, height, (flashAlpha << 24) | 0x006C17B8);
        RenderSystem.disableBlend();
    }
}
