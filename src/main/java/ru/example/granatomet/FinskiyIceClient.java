package ru.example.granatomet;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class FinskiyIceClient {
    // scoped means zoom/overlay/first-person hand hiding are active.
    private static boolean scoped;
    private static boolean enteringScope;
    private static boolean leavingScope;
    private static int zoom = 0;
    private static final int[] LEVELS = {8,16,32};
    private static int transitionEndsAt = Integer.MAX_VALUE;
    private static boolean renderingScreen;
    public static boolean isRenderingScreen() { return renderingScreen; }

    @SubscribeEvent public static void onScreenRenderPre(ScreenEvent.Render.Pre event) { renderingScreen = true; }
    @SubscribeEvent public static void onScreenRenderPost(ScreenEvent.Render.Post event) { renderingScreen = false; }

    private FinskiyIceClient() {}
    public static boolean isScoped() { return scoped; }

    public static void setScoped(boolean value) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            scoped = false;
            enteringScope = false;
            leavingScope = false;
            transitionEndsAt = Integer.MAX_VALUE;
            return;
        }
        if (value) {
            // Start the authored scope animation with the rifle still visible.
            scoped = false;
            enteringScope = true;
            leavingScope = false;
            transitionEndsAt = mc.player.tickCount + 5; // scope animation is 0.25 s
        } else if (scoped || enteringScope) {
            // Zoom and overlay are removed immediately as unscope starts. The rifle
            // becomes visible at once so the authored unscope animation can play.
            scoped = false;
            enteringScope = false;
            leavingScope = true;
            transitionEndsAt = mc.player.tickCount + 5;
        } else {
            scoped = false;
            enteringScope = false;
            leavingScope = false;
            transitionEndsAt = Integer.MAX_VALUE;
        }
    }

    private static boolean isScopeOverlayReady(Minecraft mc) {
        return scoped && !enteringScope && !leavingScope && mc.player != null;
    }

    @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack offhand = mc.player.getOffhandItem();
            boolean rifleInMainHand = mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem;
            boolean rifleInOffhand = offhand.getItem() instanceof FinskiyIceItem;
            if ((rifleInMainHand && !offhand.isEmpty()) || rifleInOffhand) {
                ItemStack blocked = offhand.copy();
                mc.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
                if (!blocked.isEmpty()) mc.player.getInventory().add(blocked);
            }
        }
        if (mc.player == null || !mc.player.getMainHandItem().is(GranatometMod.FINSKIY_ICE.get())) {
            scoped = false;
            enteringScope = false;
            leavingScope = false;
            transitionEndsAt = Integer.MAX_VALUE;
            return;
        }
        if (transitionEndsAt != Integer.MAX_VALUE && mc.player.tickCount >= transitionEndsAt) {
            if (enteringScope) scoped = true;
            if (leavingScope) scoped = false;
            enteringScope = false;
            leavingScope = false;
            transitionEndsAt = Integer.MAX_VALUE;
        }
    }

    @SubscribeEvent public static void onFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (isScopeOverlayReady(mc) && mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem)
            event.setFOV(event.getFOV() / LEVELS[zoom]);
    }

    @SubscribeEvent public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !isScopeOverlayReady(mc) || !(mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem)) return;
        zoom = Math.floorMod(zoom + (event.getScrollDelta() > 0 ? 1 : -1), LEVELS.length);
        event.setCanceled(true);
    }

    @SubscribeEvent public static void renderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type() || !isScopeOverlayReady(mc)
                || mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem)) return;
        int w = event.getWindow().getGuiScaledWidth(), h = event.getWindow().getGuiScaledHeight();
        var g = event.getGuiGraphics();
        int cx = w / 2, cy = h / 2;
        g.blit(new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "textures/gui/finskiy_scope.png"),
                0, 0, w, h, 0, 0, 512, 288, 512, 288);
        g.drawString(mc.font, "X" + LEVELS[zoom], cx + 8, cy + 8, 0xFFFFFFFF, true);
    }

    @SubscribeEvent
    public static void blockOffhandSwapInScreens(ScreenEvent.KeyPressed.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem)) return;
        if (mc.options.keySwapOffhand.isActiveAndMatches(InputConstants.getKey(event.getKeyCode(), event.getScanCode()))) {
            event.setCanceled(true);
            mc.options.keySwapOffhand.setDown(false);
        }
    }

    @SubscribeEvent
    public static void blockOffhandSwap(InputEvent.Key event) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||!(mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem))return;
        if(mc.options.keySwapOffhand.isActiveAndMatches(InputConstants.getKey(event.getKey(),event.getScanCode()))){event.setCanceled(true);mc.options.keySwapOffhand.setDown(false);}
    }

    @SubscribeEvent public static void hideHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND && mc.player != null
                && mc.player.getOffhandItem().getItem() instanceof FinskiyIceItem) {
            event.setCanceled(true);
            return;
        }
        // Hide the vanilla first-person hand only after scope animation completes.
        // As soon as unscope begins, scoped becomes false and the rifle is visible.
        if (scoped && !enteringScope && !leavingScope && mc.player != null
                && mc.player.getMainHandItem().getItem() instanceof FinskiyIceItem) event.setCanceled(true);
    }
}
