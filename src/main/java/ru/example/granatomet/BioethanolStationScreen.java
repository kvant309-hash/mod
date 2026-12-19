package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BioethanolStationScreen extends AbstractContainerScreen<BioethanolStationMenu> {
    private static final int OUTER = 0xFF171513;
    private static final int PANEL = 0xFF34302B;
    private static final int SLOT_EDGE = 0xFF8A8177;
    private static final int SLOT_DARK = 0xFF171513;

    public BioethanolStationScreen(BioethanolStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 190;
        titleLabelX = 8;
        titleLabelY = 1000;
        inventoryLabelY = 1000;
    }

    private void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, SLOT_EDGE);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF37332F);
        g.fill(x + 2, y + 2, x + 16, y + 16, SLOT_DARK);
        g.fill(x + 2, y + 2, x + 16, y + 3, 0xFF504940);
        g.fill(x + 2, y + 2, x + 3, y + 16, 0xFF504940);
    }

    private void arrow(GuiGraphics g, int x, int y, int progress) {
        int[][] widths = {{6,10},{5,11},{4,12},{3,13},{2,14},{1,15},{0,16},
                {0,16},{1,15},{2,14},{3,13},{4,12},{5,11},{6,10}};
        for (int row = 0; row < widths.length; row++)
            g.fill(x + widths[row][0], y + row, x + widths[row][1], y + row + 1, 0xFF554E45);
        int filledRows = Math.round(widths.length * Math.max(0, Math.min(100, progress)) / 100.0F);
        for (int row = 0; row < filledRows; row++)
            g.fill(x + widths[row][0], y + row, x + widths[row][1], y + row + 1, 0xFFE5B84D);
    }

    private void heart(GuiGraphics g, int x, int y) {
        // Pixel heart fills the entire 18x18 button area; no gap under the gauge.
        g.fill(x + 2, y + 2, x + 8, y + 7, 0xFFB93442);
        g.fill(x + 10, y + 2, x + 16, y + 7, 0xFFB93442);
        g.fill(x + 1, y + 5, x + 17, y + 11, 0xFFB93442);
        g.fill(x + 3, y + 10, x + 15, y + 14, 0xFFB93442);
        g.fill(x + 6, y + 13, x + 12, y + 16, 0xFFB93442);
        g.fill(x + 4, y + 4, x + 7, y + 6, 0xFFFF8C91);
    }

    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Two equal-height regions: station above, player inventory below.
        g.fill(x, y, x + imageWidth, y + 94, OUTER);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 93, PANEL);
        g.fill(x, y + 96, x + imageWidth, y + imageHeight, OUTER);
        g.fill(x + 1, y + 97, x + imageWidth - 1, y + imageHeight - 1, PANEL);
        g.fill(x + 1, y + 94, x + imageWidth - 1, y + 96, 0xFF171513);

        // 3x3 crafting grid on the left, standard 18x18 slots.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) slot(g, x + 8 + col * 18, y + 22 + row * 18);
        }

        // Fuel and result share one central vertical axis; arrow sits between them.
        slot(g, x + 80, y + 22);
        arrow(g, x + 81, y + 41, menu.getCraftProgress());
        slot(g, x + 80, y + 58);

        // Vertical QTE gauge. The heart button is directly joined to its lower edge.
        int gx = x + 117;
        int gy = y + 22;
        int gw = 40;
        int gh = 36;
        g.fill(gx, gy, gx + gw, gy + gh, 0xFF100F0E);
        g.fill(gx + 1, gy + 1, gx + gw - 1, gy + gh - 1, 0xFF61594F);

        int target = Math.max(0, Math.min(800, menu.getQteTarget()));
        int targetTop = gy + gh - 1 - Math.round((gh - 2) * (target + 200) / 1000.0F);
        int targetBottom = gy + gh - 1 - Math.round((gh - 2) * target / 1000.0F);

        int position = Math.max(0, Math.min(1000, menu.getQtePosition()));
        int fillTop = gy + gh - 1 - Math.round((gh - 2) * position / 1000.0F);
        g.fill(gx + 2, fillTop, gx + gw - 2, gy + gh - 1, 0xFFB94A43);
        g.fill(gx + 1, fillTop - 1, gx + gw - 1, fillTop + 1, 0xFFFFE6B0);

        // Draw the target window last so it stays visible above the moving fill.
        g.fill(gx + 1, targetTop, gx + gw - 1, Math.max(targetTop + 1, targetBottom), 0xAA70C98B);
        g.fill(gx + 1, targetTop, gx + gw - 1, targetTop + 1, 0xFFD8F6D8);
        g.fill(gx + 1, Math.max(targetTop + 1, targetBottom - 1), gx + gw - 1, targetBottom, 0xFFD8F6D8);

        heart(g, gx + 11, y + 58);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= leftPos + 128 && mouseX < leftPos + 146
                && mouseY >= topPos + 58 && mouseY < topPos + 76) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}