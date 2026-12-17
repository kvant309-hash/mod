package ru.example.granatomet;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.item.ItemStack;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class IntelligentBladeHud {
    private IntelligentBladeHud() {}

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof IntelligentBladeItem)) stack = mc.player.getOffhandItem();
        if (!(stack.getItem() instanceof IntelligentBladeItem) || !stack.hasTag()) return;

        CompoundTag tag = stack.getTag();
        if (tag.getInt("KillHudTicks") <= 0) return;

        int centerX = event.getWindow().getGuiScaledWidth() / 2;
        int baseY = event.getWindow().getGuiScaledHeight() - 58;
        int row = 0;
        if (tag.getInt("DesertGroupKills") > 0) {
            String text = "Пустынная группа: " + tag.getInt("DesertGroupKills") + "/100";
            event.getGuiGraphics().drawString(mc.font, text, centerX - mc.font.width(text) / 2, baseY + row++ * 11, 0xFFFFD83D, true);
        }
        if (tag.getInt("RoyalGroupKills") > 0) {
            String text = "Королевская группа: " + tag.getInt("RoyalGroupKills") + "/100";
            event.getGuiGraphics().drawString(mc.font, text, centerX - mc.font.width(text) / 2, baseY + row++ * 11, 0xFFFFFFFF, true);
        }
        if (tag.getInt("PurebloodGroupKills") > 0) {
            String text = "Чистокровная группа: " + tag.getInt("PurebloodGroupKills") + "/100";
            event.getGuiGraphics().drawString(mc.font, text, centerX - mc.font.width(text) / 2, baseY + row * 11, 0xFFFF3333, true);
        }
    }
}
