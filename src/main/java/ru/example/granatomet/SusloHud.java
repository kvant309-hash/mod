package ru.example.granatomet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SusloHud {
    private static double value = SusloManager.MAX_SUSLO;
    private static long showUntilNanos = 0L;
    private static long fadeStartNanos = 0L;
    private static long redUntilNanos = 0L;
    private SusloHud() {}

    public static void update(double newValue, boolean show, boolean insufficient) {
        value = Math.max(0.0D, newValue);
        if (show) {
            fadeStartNanos = System.nanoTime();
            showUntilNanos = fadeStartNanos + 2_000_000_000L;
        }
        if (insufficient) redUntilNanos = System.nanoTime() + 650_000_000L;
    }

    private static boolean holdsSusloItem(net.minecraft.world.entity.player.Player player) {
        for (net.minecraft.world.item.ItemStack stack : new net.minecraft.world.item.ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof DagonItem || stack.getItem() instanceof MeatHookItem
                    || stack.getItem() instanceof PsiAmuletItem || stack.getItem() instanceof WitherStaffItem
                    || stack.getItem() instanceof StaffOfExtinctionItem || stack.getItem() instanceof ArterItem
                    || stack.getItem() instanceof DuneSabreItem || stack.getItem() instanceof IntelligentBladeItem
                    || stack.getItem() instanceof SerenadeItem || stack.getItem() instanceof RadianceItem) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onInventoryRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = Math.max(2, screen.getGuiLeft() - width - 12);
        int y = screen.getGuiTop() + 8;
        int width = 72, height = 6;
        double max = SusloManager.getMax(mc.player);
        double current = Math.max(0.0D, Math.min(max, value));
        int fill = (int)Math.round(width * current / Math.max(1.0D, max));
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xDD101018);
        g.fill(x, y, x + width, y + height, 0xFF404048);
        g.fill(x, y, x + fill, y + height, 0xFF38D8C8);
        String amount = String.format(java.util.Locale.ROOT, "%.1f/%.1f", current, max);
        String regen = String.format(java.util.Locale.ROOT, "+%.1f сусла/с", SusloManager.getRegeneration(mc.player));
        g.drawString(mc.font, amount, x, y + 9, 0xFFFFFFFF, true);
        g.drawString(mc.font, regen, x, y + 19, 0xFFB8FFF0, true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(new net.minecraft.resources.ResourceLocation("minecraft", "hotbar"))) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean holdingSusloItem = holdsSusloItem(mc.player);
        long now = System.nanoTime();
        if (!holdingSusloItem && now > showUntilNanos) return;
        // While a suslo-consuming item is held, keep the meter fully visible and steady.
        float alpha = holdingSusloItem ? 1.0F : Math.min(1.0F, (now - fadeStartNanos) / 100_000_000.0F);
        long fadeOutStart = showUntilNanos - 200_000_000L;
        if (!holdingSusloItem && now > fadeOutStart) alpha *= Math.max(0.0F, (showUntilNanos - now) / 200_000_000.0F);
        if (alpha <= 0) return;
        int a = Math.round(alpha * 220.0F);
        GuiGraphics g = event.getGuiGraphics();
        int x = event.getWindow().getGuiScaledWidth() / 2 - 91 - 52;
        int y = event.getWindow().getGuiScaledHeight() - 24;
        int width = 44, height = 6;
        double maxSuslo = SusloManager.getMax(mc.player);
        double fillRatio = Math.max(0.0D, Math.min(1.0D, value / maxSuslo));
        boolean red = now < redUntilNanos;
        int bg = (a << 24) | 0x00101018;
        int fillRgb = red ? 0xD83040 : 0x0038D8C8;
        int edgeRgb = red ? 0xFFFF6870 : 0x0098FFF0;
        int fill = (a << 24) | fillRgb;
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, bg);
        g.fill(x, y, x + width, y + height, (a << 24) | 0x00404048);
        g.fill(x, y, x + (int)(width * fillRatio), y + height, fill);
        g.fill(x, y, x + (int)(width * fillRatio), y + 1, (a << 24) | edgeRgb);
    }
}
