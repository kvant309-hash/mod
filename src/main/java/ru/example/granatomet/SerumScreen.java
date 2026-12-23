package ru.example.granatomet;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class SerumScreen extends Screen {
    private final InteractionHand hand;
    private int wave;
    private int amplitude;
    private int octave;
    private int unison;
    private boolean muted;
    private int left;
    private int top;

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
        left = (width - 330) / 2;
        top = (height - 205) / 2;
    }

    private void save() {
        ItemStack stack = minecraft.player.getItemInHand(hand);
        if (stack.getItem() instanceof SerumItem) {
            SerumItem.setSettings(stack, wave, amplitude, octave, unison, muted);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        RenderSystem.enableBlend();
        graphics.fill(left, top, left + 330, top + 205, 0xF018202A);
        graphics.fill(left, top, left + 330, top + 24, 0xFF10151D);
        graphics.drawString(font, "СЫВОРОТКА  /  OSCILLATOR", left + 10, top + 8, 0xFFB7F8FF);
        graphics.drawString(font, wave == 0 ? "SAWTOOTH  /  ATTACK" : "SINE  /  MINING",
                left + 12, top + 34, 0xFF7DEBFA);
        graphics.fill(left + 10, top + 51, left + 193, top + 144, 0xFF07141D);
        drawWaveform(graphics, left + 15, top + 60, 173, 74);
        drawKnob(graphics, left + 207, top + 42, "AMPLITUDE", amplitude + "/10");
        drawKnob(graphics, left + 207, top + 78, "OCTAVE", (octave > 0 ? "+" : "") + octave);
        drawKnob(graphics, left + 207, top + 114, "UNISON", Integer.toString(unison));
        graphics.drawString(font, "СУСЛО / СЕК", left + 10, top + 158, 0xFFB7F8FF);
        double cost = (amplitude * 5.0D + Math.max(0, octave) * 10.0D)
                * (unison == 1 ? 1.0D : unison == 2 ? 1.3D : 1.6D);
        int color = cost < 30.0D ? 0xFF36E58A : cost < 60.0D ? 0xFFFFD34D : 0xFFFF554F;
        graphics.fill(left + 105, top + 160, left + 310, top + 171, 0xFF28323A);
        graphics.fill(left + 105, top + 160, left + 105 + (int)(205.0D * Math.min(1.0D, cost / 100.0D)), top + 171, color);
        graphics.drawString(font, String.format(java.util.Locale.ROOT, "%.1f", cost),
                left + 105, top + 177, 0xFFE7F7FA);
        graphics.drawString(font, muted ? "MUTE: ON" : "MUTE: OFF", left + 207, top + 181, 0xFFB7F8FF);
        graphics.drawString(font, "WAVE  ◀  " + (wave == 0 ? "SAW" : "SINE") + "  ▶",
                left + 12, top + 188, 0xFFE7F7FA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawWaveform(GuiGraphics graphics, int x, int y, int w, int h) {
        int center = y + h / 2;
        graphics.fill(x, center, x + w, center + 1, 0xFF24515E);
        int previousX = x;
        int previousY = center;
        for (int i = 1; i <= w; i++) {
            double phase = i / (double) w * Math.PI * 4.0D;
            double value = wave == 0 ? 2.0D * (phase / (Math.PI * 2.0D)
                    - Math.floor(0.5D + phase / (Math.PI * 2.0D))) : Math.sin(phase);
            int nextY = center - (int)Math.round(value * (h * 0.42D));
            int nextX = x + i;
            drawSegment(graphics, previousX, previousY, nextX, nextY, 0xFF36E8FF);
            previousX = nextX;
            previousY = nextY;
        }
    }

    private void drawSegment(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0.0D : i / (double) steps;
            int x = (int)Math.round(x1 + (x2 - x1) * t);
            int y = (int)Math.round(y1 + (y2 - y1) * t);
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private void drawKnob(GuiGraphics graphics, int x, int y, String name, String value) {
        graphics.fill(x, y, x + 104, y + 31, 0xFF1E2B36);
        graphics.fill(x + 5, y + 5, x + 27, y + 27, 0xFF426171);
        graphics.fill(x + 15, y + 8, x + 17, y + 17, 0xFFBDFBFF);
        graphics.drawString(font, name, x + 34, y + 5, 0xFF8FAEB9);
        graphics.drawString(font, value, x + 34, y + 17, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = (int)mouseX - left;
        int y = (int)mouseY - top;
        if (y >= 185 && y <= 204 && x >= 5 && x <= 190) {
            wave = 1 - wave;
        } else if (x >= 205 && x <= 315 && y >= 40 && y <= 75) {
            amplitude = amplitude >= 10 ? 1 : amplitude + 1;
        } else if (x >= 205 && x <= 315 && y >= 76 && y <= 111) {
            octave = octave >= 2 ? -2 : octave + 1;
        } else if (x >= 205 && x <= 315 && y >= 112 && y <= 147) {
            unison = unison >= 3 ? 1 : unison + 1;
        } else if (x >= 205 && x <= 315 && y >= 175 && y <= 201) {
            muted = !muted;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        save();
        return true;
    }

    @Override
    public void onClose() {
        save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
