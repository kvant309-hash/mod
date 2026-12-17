package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MalachiteWorkbenchScreen extends AbstractContainerScreen<MalachiteWorkbenchMenu> {
    public MalachiteWorkbenchScreen(MalachiteWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 230;
        imageHeight = 194;
        inventoryLabelY = 96;
    }

    private static final net.minecraft.resources.ResourceLocation TEXTURE =
            new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "textures/gui/malachite_workbench.png");

    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight, 230, 194);
        int gaz = menu.getGaz();
        int filled = Math.round(100 * gaz / 100.0F);
        g.fill(x + 189, y + 122 - filled, x + 195, y + 122, 0xFF20D8D0);
        g.drawCenteredString(font, gaz + "/100", x + 204, y + 61, 0xFFE5FFFF);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
