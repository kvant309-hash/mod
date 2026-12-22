package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final String GUI = "textures/gui/bioethanol_station/";
    private static ResourceLocation texture(String name) {
        return new ResourceLocation(GranatometMod.MOD_ID, GUI + name + ".png");
    }

    private static final ResourceLocation BACKGROUND = texture("background");
    private static final ResourceLocation GRID = texture("crafting_grid");
    private static final ResourceLocation FUEL = texture("fuel_slot");
    private static final ResourceLocation RESULT = texture("result_slot");
    private static final ResourceLocation GAUGE_EMPTY = texture("gauge_empty");
    private static final ResourceLocation GAUGE_FILL = texture("gauge_fill");
    private static final ResourceLocation HEART_UP = texture("heart_up");
    private static final ResourceLocation HEART_DOWN = texture("heart_down");
    private static final ResourceLocation[] ARROWS = {
            texture("arrow_1"), texture("arrow_2"), texture("arrow_3"),
            texture("arrow_4"), texture("arrow_5")
    };

    private boolean heartPressed;

    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 190;
        titleLabelX = 8;
        titleLabelY = 1000;
        inventoryLabelY = 1000;
    }

    private void blit(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h) {
        g.blit(texture, x, y, 0, 0, w, h, w, h);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Layer order: background, crafting grid, fuel slot, progress arrow,
        // result slot, empty gauge, moving gauge fill, live target, heart button.
        g.blit(BACKGROUND, x - 26, y - 28, 0, 0, 228, 246, 228, 246);
        blit(g, GRID, x + 7, y + 21, 58, 58);
        blit(g, FUEL, x + 80, y + 22, 18, 18);

        int arrowStage = Math.min(4, Math.max(0, menu.getCraftProgress()) / 20);
        blit(g, ARROWS[arrowStage], x + 81, y + 41, 16, 14);

        blit(g, RESULT, x + 80, y + 58, 18, 18);
        int gx = x + 117;
        int gy = y + 22;
        blit(g, GAUGE_EMPTY, gx, gy, 40, 36);

        int position = Math.max(0, Math.min(1000, menu.getQtePosition()));
        int fillHeight = Math.round(32.0F * position / 1000.0F);
        if (fillHeight > 0) {
            int sourceY = 32 - fillHeight;
            g.blit(GAUGE_FILL, gx + 2, gy + 2 + sourceY, 0, sourceY,
                    36, fillHeight, 36, 32);
        }

        // Target window is deliberately drawn over the moving fill.
        int target = Math.max(0, Math.min(800, menu.getQteTarget()));
        int targetTop = gy + 35 - Math.round(32.0F * (target + 200) / 1000.0F);
        int targetBottom = gy + 35 - Math.round(32.0F * target / 1000.0F);
        g.fill(gx + 1, targetTop, gx + 39, Math.max(targetTop + 1, targetBottom), 0xAA70C98B);
        g.fill(gx + 1, targetTop, gx + 39, targetTop + 1, 0xFFD8F6D8);
        g.fill(gx + 1, Math.max(targetTop + 1, targetBottom - 1), gx + 39, targetBottom, 0xFFD8F6D8);

        blit(g, heartPressed ? HEART_DOWN : HEART_UP, gx + 11, y + 58, 18, 18);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= leftPos + 128 && mouseX < leftPos + 146
                && mouseY >= topPos + 58 && mouseY < topPos + 76) {
            heartPressed = true;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) heartPressed = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
