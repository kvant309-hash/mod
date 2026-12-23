package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class SerumScreen extends Screen {
    private static final int KNOB_NONE = 0;
    private static final int KNOB_AMPLITUDE = 1;
    private static final int KNOB_OCTAVE = 2;
    private static final int KNOB_UNISON = 3;
    private static final int KNOB_DRAG_PIXELS_PER_STEP = 6;

    private final InteractionHand hand;
    private int wave;
    private int amplitude;
    private int octave;
    private int unison;
    private boolean muted;
    private int left;
    private int top;
    private int draggingKnob = KNOB_NONE;
    private double dragStartY;
    private int dragStartValue;

    public SerumScreen(InteractionHand hand) {
        super(Component.literal("СЫВОРОТКА"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        ItemStack stack = minecraft.player.getItemInHand(hand);
        wave = SerumItem.getWave(stack);
        amplitude = SerumItem.getAmplitude(stack);
        octave = SerumItem.getOctave(stack);
        unison = SerumItem.getUnison(stack);
        muted = SerumItem.isMuted(stack);
        left = (width - 360) / 2;
        top = (height - 205) / 2;
        draggingKnob = KNOB_NONE;
    }

    private void save() {
        if (minecraft == null || minecraft.player == null) return;
        ItemStack stack = minecraft.player.getItemInHand(hand);
        if (stack.getItem() instanceof SerumItem) {
            SerumItem.setSettings(stack, wave, amplitude, octave, unison, muted);
            SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.SerumControlPacket(false, hand,
                    wave, amplitude, octave, unison, muted));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        RenderSystem.enableBlend();
        graphics.fill(left, top, left + 360, top + 205, 0xF018202A);
        graphics.fill(left, top, left + 360, top + 24, 0xFF10151D);
        graphics.drawString(font, "СЫВОРОТКА  /  OSCILLATOR", left + 10, top + 8, 0xFFB7F8FF);

        graphics.fill(left + 10, top + 30, left + 190, top + 49, 0xFF1E2B36);
        graphics.drawString(font, "WAVE  ◀  " + (wave == 0 ? "SAWTOOTH" : "SINE") + "  ▶",
                left + 17, top + 36, 0xFF7DEBFA);
        graphics.fill(left + 10, top + 54, left + 190, top + 145, 0xFF07141D);
        drawWaveform(graphics, left + 15, top + 61, 170, 76);

        drawKnob(graphics, left + 200, top + 36, "AMPLITUDE", amplitude + "/10", (amplitude - 1) / 9.0D);
        drawKnob(graphics, left + 200, top + 76, "OCTAVE", (octave > 0 ? "+" : "") + octave, (octave + 2) / 4.0D);
        drawKnob(graphics, left + 200, top + 116, "UNISON", Integer.toString(unison), (unison - 1) / 2.0D);

        double cost = (amplitude * 5.0D + (octave + 2) * 10.0D)
                * (unison == 1 ? 1.0D : unison == 2 ? 1.3D : 1.6D);
        graphics.drawString(font, "SUSLO", left + 315, top + 28, 0xFFB7F8FF);
        graphics.fill(left + 320, top + 45, left + 342, top + 151, 0xFF28323A);
        for (int i = 0; i < 106; i++) {
            double progress = i / 105.0D;
            int color = gradientColor(progress);
            graphics.fill(left + 321, top + 150 - i, left + 341, top + 151 - i, color);
        }
        int marker = (int)Math.round(105.0D * Math.min(1.0D, cost / 100.0D));
        graphics.fill(left + 316, top + 150 - marker, left + 345, top + 152 - marker, 0xFFFFFFFF);
        graphics.drawCenteredString(font, String.format(java.util.Locale.ROOT, "%.1f", cost),
                left + 331, top + 158, 0xFFE7F7FA);

        graphics.fill(left + 200, top + 166, left + 304, top + 190, 0xFF1E2B36);
        graphics.drawCenteredString(font, muted ? "MUTE: ON" : "MUTE: OFF",
                left + 252, top + 174, 0xFFB7F8FF);
        graphics.drawString(font, "LMB: EMIT", left + 10, top + 177, 0xFF8FAEB9);
        graphics.drawString(font, "RMB: SETTINGS", left + 10, top + 190, 0xFF8FAEB9);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static int gradientColor(double progress) {
        int red;
        int green;
        if (progress < 0.5D) {
            double part = progress * 2.0D;
            red = (int)Math.round(45.0D + 210.0D * part);
            green = 235;
        } else {
            double part = (progress - 0.5D) * 2.0D;
            red = 255;
            green = (int)Math.round(235.0D - 190.0D * part);
        }
        return 0xFF000000 | red << 16 | green << 8 | 45;
    }

    private void drawWaveform(GuiGraphics graphics, int x, int y, int w, int h) {
        int center = y + h / 2;
        graphics.fill(x, center, x + w, center + 1, 0xFF24515E);
        double previousValue = wave == 0 ? -1.0D : 0.0D;
        int previousX = x;
        int previousY = center - (int)Math.round(previousValue * (h * 0.42D));
        for (int i = 1; i <= w; i++) {
            double phase = i / (double)w * Math.PI * 4.0D;
            double cycle = phase / (Math.PI * 2.0D);
            double value = wave == 0 ? 2.0D * (cycle - Math.floor(cycle)) - 1.0D : Math.sin(phase);
            int nextY = center - (int)Math.round(value * (h * 0.42D));
            int nextX = x + i;
            if (wave != 0 || value >= previousValue) {
                drawSegment(graphics, previousX, previousY, nextX, nextY, 0xFF36E8FF);
            }
            previousX = nextX;
            previousY = nextY;
            previousValue = value;
        }
    }

    private void drawSegment(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0.0D : i / (double)steps;
            int x = (int)Math.round(x1 + (x2 - x1) * t);
            int y = (int)Math.round(y1 + (y2 - y1) * t);
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private void drawKnob(GuiGraphics graphics, int x, int y, String name, String value, double setting) {
        graphics.fill(x, y, x + 104, y + 31, 0xFF1E2B36);
        int centerX = x + 16;
        int centerY = y + 16;
        for (int dy = -10; dy <= 10; dy++) {
            for (int dx = -10; dx <= 10; dx++) {
                if (dx * dx + dy * dy <= 100) {
                    graphics.fill(centerX + dx, centerY + dy, centerX + dx + 1, centerY + dy + 1,
                            0xFF426171);
                }
            }
        }
        double angle = -Math.PI * 0.75D + setting * Math.PI * 1.5D;
        int pointerX = centerX + (int)Math.round(Math.cos(angle) * 7.0D);
        int pointerY = centerY + (int)Math.round(Math.sin(angle) * 7.0D);
        drawSegment(graphics, centerX, centerY, pointerX, pointerY, 0xFFBDFBFF);
        graphics.drawString(font, name, x + 34, y + 5, 0xFF8FAEB9);
        graphics.drawString(font, value, x + 34, y + 17, 0xFFFFFFFF);
    }

    private void beginKnobDrag(int knob, double mouseY, int value) {
        draggingKnob = knob;
        dragStartY = mouseY;
        dragStartValue = value;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = (int)mouseX - left;
        int y = (int)mouseY - top;
        if (x >= 5 && x <= 195 && y >= 27 && y <= 52) {
            wave = 1 - wave;
            save();
            return true;
        }
        if (x >= 198 && x <= 306 && y >= 34 && y <= 69) {
            beginKnobDrag(KNOB_AMPLITUDE, mouseY, amplitude);
            return true;
        }
        if (x >= 198 && x <= 306 && y >= 74 && y <= 109) {
            beginKnobDrag(KNOB_OCTAVE, mouseY, octave);
            return true;
        }
        if (x >= 198 && x <= 306 && y >= 114 && y <= 149) {
            beginKnobDrag(KNOB_UNISON, mouseY, unison);
            return true;
        }
        if (x >= 195 && x <= 310 && y >= 164 && y <= 194) {
            muted = !muted;
            save();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != 0 || draggingKnob == KNOB_NONE) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        int steps = (int)Math.round((dragStartY - mouseY) / (double)KNOB_DRAG_PIXELS_PER_STEP);
        int previousValue;
        switch (draggingKnob) {
            case KNOB_AMPLITUDE -> {
                previousValue = amplitude;
                amplitude = Math.max(1, Math.min(10, dragStartValue + steps));
            }
            case KNOB_OCTAVE -> {
                previousValue = octave;
                octave = Math.max(-2, Math.min(2, dragStartValue + steps));
            }
            case KNOB_UNISON -> {
                previousValue = unison;
                unison = Math.max(1, Math.min(3, dragStartValue + steps));
            }
            default -> {
                return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            }
        }

        if (previousValue != getDraggingValue()) save();
        return true;
    }

    private int getDraggingValue() {
        return switch (draggingKnob) {
            case KNOB_AMPLITUDE -> amplitude;
            case KNOB_OCTAVE -> octave;
            case KNOB_UNISON -> unison;
            default -> dragStartValue;
        };
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingKnob != KNOB_NONE) {
            draggingKnob = KNOB_NONE;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        draggingKnob = KNOB_NONE;
        save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
