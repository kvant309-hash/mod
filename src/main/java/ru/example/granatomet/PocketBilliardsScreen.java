package ru.example.granatomet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public class PocketBilliardsScreen extends AbstractContainerScreen<PocketMenu> {
    private static final ResourceLocation ROOM = new ResourceLocation(GranatometMod.MOD_ID, "textures/gui/pocket_room.png");
    private static final int DESIGN_WIDTH = 384;
    private static final int DESIGN_HEIGHT = 216;

    private final List<PocketBilliards.Ball> balls = PocketBilliards.createRack();
    private int activeTab;
    private int pottedCount;
    private double uiScale = 1.0D;
    private double originX;
    private double originY;
    private double aimX = 230.0D;
    private double aimY = 175.0D;
    private boolean charging;
    private long chargeStarted;

    public PocketBilliardsScreen(PocketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = DESIGN_WIDTH;
        this.imageHeight = DESIGN_HEIGHT;
        this.inventoryLabelY = 500;
    }

    @Override
    protected void init() {
        this.imageWidth = DESIGN_WIDTH;
        this.imageHeight = DESIGN_HEIGHT;
        super.init();
        this.uiScale = Math.min(1.0D, Math.min(this.width / (double) DESIGN_WIDTH, this.height / (double) DESIGN_HEIGHT));
        this.originX = (this.width - DESIGN_WIDTH * this.uiScale) * 0.5D;
        this.originY = (this.height - DESIGN_HEIGHT * this.uiScale) * 0.5D;
    }

    @Override
    public void tick() {
        super.tick();
        PocketBilliards.tick(balls, ball -> {
            if (!ball.isCue()) {
                pottedCount++;
                PocketGlitchOverlay.trigger(pottedCount);
            }
        });
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0.0D);
        graphics.pose().scale((float) uiScale, (float) uiScale, 1.0F);
        graphics.blit(ROOM, 0, 0, 0, 0, DESIGN_WIDTH, DESIGN_HEIGHT, DESIGN_WIDTH, DESIGN_HEIGHT);
        drawNavigation(graphics);
        if (activeTab == 0) {
            drawBilliards(graphics);
        } else if (activeTab == 1) {
            drawProcedures(graphics);
        } else {
            drawSupplies(graphics);
        }
        PocketGlitchOverlay.renderEffect(graphics, DESIGN_WIDTH, DESIGN_HEIGHT);
        graphics.pose().popPose();
    }

    private void drawNavigation(GuiGraphics graphics) {
        drawButton(graphics, 8, 7, 105, 20, "БИЛЬЯРД", activeTab == 0);
        drawButton(graphics, 119, 7, 125, 20, "ПРОЦЕДУРЫ", activeTab == 1);
        drawButton(graphics, 250, 7, 126, 20, "ИЗ КАРМАНА", activeTab == 2);
    }

    private void drawBilliards(GuiGraphics graphics) {
        graphics.drawString(this.font, "КАРМАННЫЙ БИЛЬЯРД // SAN ANDREAS", 12, 34, 0xFFFFD18B, false);
        graphics.drawString(this.font, "ЗАБИТО: " + pottedCount + " / 15", 12, 48, 0xFFE8E6EA, false);
        drawButton(graphics, 292, 31, 82, 19, "НОВАЯ ПАРТИЯ", false);
        graphics.drawString(this.font, "Зажми ЛКМ на столе, наведи кий и отпусти для удара.", 12, 128, 0xFFE8E6EA, false);
        graphics.drawString(this.font, "Сила удара", 12, 140, 0xFFFFD18B, false);

        long heldMillis = charging ? Math.max(0L, Util.getMillis() - chargeStarted) : 0L;
        float power = charging ? Math.min(1.0F, heldMillis / 1100.0F) : 0.0F;
        graphics.fill(91, 139, 280, 147, 0xFF17111D);
        graphics.fill(93, 141, 93 + (int) (185.0F * power), 145, 0xFFDD8D43);

        if (!PocketBilliards.isMoving(balls)) drawCue(graphics);
        for (PocketBilliards.Ball ball : balls) {
            if (!ball.isPotted()) drawBall(graphics, ball);
        }

        if (PocketBilliards.remainingObjectBalls(balls) == 0) {
            graphics.fill(76, 158, 308, 192, 0xCC100D22);
            graphics.drawCenteredString(this.font, "ВСЕ ШАРЫ ЗАБИТЫ", 192, 164, 0xFFFFD18B);
            graphics.drawCenteredString(this.font, "НАЧНИ НОВУЮ ПАРТИЮ", 192, 177, 0xFFFFFFFF);
        }
    }

    private void drawCue(GuiGraphics graphics) {
        PocketBilliards.Ball cue = PocketBilliards.cueBall(balls);
        if (cue == null) return;
        double dx = aimX - cue.getX();
        double dy = aimY - cue.getY();
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001D) return;
        dx /= length;
        dy /= length;
        for (int step = 10; step <= 42; step++) {
            int x = (int) Math.round(cue.getX() - dx * step);
            int y = (int) Math.round(cue.getY() - dy * step);
            graphics.fill(x, y, x + 2, y + 2, 0xFFE7C69A);
        }
    }

    private void drawBall(GuiGraphics graphics, PocketBilliards.Ball ball) {
        int centerX = (int) Math.round(ball.getX());
        int centerY = (int) Math.round(ball.getY());
        int radius = 4;
        for (int y = -radius; y <= radius; y++) {
            int halfWidth = (int) Math.floor(Math.sqrt(radius * radius - y * y));
            graphics.fill(centerX - halfWidth - 1, centerY + y - 1,
                    centerX + halfWidth + 2, centerY + y + 1, 0xFF09070D);
            graphics.fill(centerX - halfWidth, centerY + y,
                    centerX + halfWidth + 1, centerY + y + 1, ball.getColor());
        }
        graphics.fill(centerX - 2, centerY - 2, centerX, centerY, 0x99FFFFFF);
    }

    private void drawProcedures(GuiGraphics graphics) {
        graphics.fill(8, 32, 376, 208, 0xD90C1028);
        graphics.drawString(this.font, "SAN ANDREAS // 06:17 AM", 20, 42, 0xFFFFD18B, false);
        graphics.drawString(this.font, "ВОСХОД СОЛНЦА. ВОЗДУХ ПАХНЕТ БЕНЗИНОМ И СВОБОДОЙ.", 20, 56, 0xFFE6E2F0, false);
        drawButton(graphics, 20, 76, 344, 34, "РАЗМИНКА У ОКЕАНА  —  СКОРОСТЬ II + ПРЫЖОК II", false);
        drawButton(graphics, 20, 119, 344, 34, "ЗАВТРАК В ЗАКУСОЧНОЙ  —  РЕГЕНЕРАЦИЯ + АБСОРБЦИЯ", false);
        drawButton(graphics, 20, 162, 344, 34, "ВСТРЕЧА РАССВЕТА  —  СОПРОТИВЛЕНИЕ + ПАДЕНИЕ", false);
        graphics.drawString(this.font, "ИНСТРУКТОР НЕ ПРИНИМАЕТ ДВЕ ПРОЦЕДУРЫ ПОДРЯД.", 20, 199, 0xFFC9B8D5, false);
    }

    private void drawSupplies(GuiGraphics graphics) {
        graphics.fill(8, 32, 376, 208, 0xD90C1028);
        graphics.drawString(this.font, "ЧТО-ТО ЗАБРАТЬ ИЗ КАРМАНА", 20, 42, 0xFFFFD18B, false);
        graphics.fill(18, 67, 185, 190, 0xCC29203B);
        graphics.fill(199, 67, 366, 190, 0xCC29203B);
        graphics.renderItem(new ItemStack(GranatometMod.RED_BULL.get()), 31, 83);
        graphics.renderItem(new ItemStack(GranatometMod.GABAGOOL.get()), 212, 83);
        graphics.drawString(this.font, "RED BULL", 57, 84, 0xFFFFFFFF, false);
        graphics.drawString(this.font, "ЭНЕРГЕТИК", 57, 98, 0xFFBEB7CB, false);
        graphics.drawString(this.font, "ГАБАГУЛ", 238, 84, 0xFFFFFFFF, false);
        graphics.drawString(this.font, "МЯСО. КАКОЕ ИМЕННО — НЕИЗВЕСТНО.", 238, 98, 0xFFBEB7CB, false);
        drawButton(graphics, 29, 145, 145, 30, "ЗАБРАТЬ", false);
        drawButton(graphics, 210, 145, 145, 30, "ЗАБРАТЬ", false);
        graphics.drawString(this.font, "Предмет появится в инвентаре или упадёт рядом.", 20, 194, 0xFFE6E2F0, false);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height, String label, boolean selected) {
        int fill = selected ? 0xFF7546A0 : 0xFF302540;
        int border = selected ? 0xFFFFC76B : 0xFF9F78B8;
        graphics.fill(x, y, x + width, y + height, border);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
        graphics.drawCenteredString(this.font, label, x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        double x = (mouseX - originX) / uiScale;
        double y = (mouseY - originY) / uiScale;

        if (inside(x, y, 8, 7, 105, 20)) { activeTab = 0; return true; }
        if (inside(x, y, 119, 7, 125, 20)) { activeTab = 1; return true; }
        if (inside(x, y, 250, 7, 126, 20)) { activeTab = 2; return true; }

        if (activeTab == 0) {
            if (inside(x, y, 292, 31, 82, 19)) {
                balls.clear();
                balls.addAll(PocketBilliards.createRack());
                pottedCount = 0;
                charging = false;
                return true;
            }
            if (inside(x, y, 25, 153, 334, 48) && !PocketBilliards.isMoving(balls)
                    && PocketBilliards.remainingObjectBalls(balls) > 0) {
                charging = true;
                chargeStarted = Util.getMillis();
                aimX = x;
                aimY = y;
                return true;
            }
        } else if (activeTab == 1) {
            if (inside(x, y, 20, 76, 344, 34)) { sendMenuButton(3); return true; }
            if (inside(x, y, 20, 119, 344, 34)) { sendMenuButton(4); return true; }
            if (inside(x, y, 20, 162, 344, 34)) { sendMenuButton(5); return true; }
        } else {
            if (inside(x, y, 29, 145, 145, 30)) { sendMenuButton(1); return true; }
            if (inside(x, y, 210, 145, 145, 30)) { sendMenuButton(2); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && charging) {
            charging = false;
            aimX = (mouseX - originX) / uiScale;
            aimY = (mouseY - originY) / uiScale;
            shoot(Util.getMillis() - chargeStarted);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX, mouseY);
        if (activeTab == 0) {
            aimX = (mouseX - originX) / uiScale;
            aimY = (mouseY - originY) / uiScale;
        }
    }

    private void shoot(long heldMillis) {
        PocketBilliards.Ball cue = PocketBilliards.cueBall(balls);
        if (cue == null || PocketBilliards.isMoving(balls)) return;
        double dx = aimX - cue.getX();
        double dy = aimY - cue.getY();
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 5.0D) return;
        double power = 2.2D + Math.min(1.0D, Math.max(0.0D, heldMillis / 1100.0D)) * 7.0D;
        cue.setVelocity(dx / length * power, dy / length * power);
    }

    private void sendMenuButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
