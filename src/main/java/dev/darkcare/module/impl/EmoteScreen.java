package dev.darkcare.module.impl;

import dev.darkcare.util.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Окно выбора эмоции: нажмите на кнопку, и эмоция начнётся сразу. */
public final class EmoteScreen extends Screen {
    private static final int COLS = 3;

    public EmoteScreen() {
        super(Component.literal("Эмоции"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int bw() {
        return 96;
    }

    private int x0() {
        return (this.width - (COLS * (bw() + 6) - 6)) / 2;
    }

    private int y0() {
        return this.height / 2 - 60;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x80000000);
        int accent = GuiTheme.accent();
        int rows = (EmoteAnims.NAMES.length + COLS - 1) / COLS;
        int pw = COLS * (bw() + 6) + 10;
        int ph = rows * 26 + 36;
        int px = x0() - 8;
        int py = y0() - 26;
        Draw.rrect(g, px - 1, py - 1, pw + 2, ph + 2, 9, (accent & 0xFFFFFF) | 0x80000000);
        Draw.rrect(g, px, py, pw, ph, 8, 0xFF12121A);
        g.drawString(this.font, dev.darkcare.util.UiFont.c("Эмоции (видны только вам)"), px + 8, py + 8, 0xFFFFFFFF);
        for (int i = 0; i < EmoteAnims.NAMES.length; i++) {
            int x = x0() + (i % COLS) * (bw() + 6);
            int y = y0() + (i / COLS) * 26;
            boolean hover = mx >= x && mx < x + bw() && my >= y && my < y + 22;
            Draw.rrect(g, x, y, bw(), 22, 5, hover ? ((accent & 0xFFFFFF) | 0xFF000000) : 0xFF1E1E2A);
            String n = EmoteAnims.NAMES[i];
            int tw = this.font.width(dev.darkcare.util.UiFont.c(n));
            g.drawString(this.font, dev.darkcare.util.UiFont.c(n), x + (bw() - tw) / 2, y + 7, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = 0; i < EmoteAnims.NAMES.length; i++) {
                int x = x0() + (i % COLS) * (bw() + 6);
                int y = y0() + (i / COLS) * 26;
                if (event.x() >= x && event.x() < x + bw() && event.y() >= y && event.y() < y + 22) {
                    this.onClose();
                    Emotes.play(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
