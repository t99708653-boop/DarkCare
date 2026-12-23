package dev.darkcare.util;

import net.minecraft.client.gui.GuiGraphics;

/** Мелкие помощники рисования. */
public final class Draw {
    private Draw() {
    }

    /** Скруглённый прямоугольник. */
    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        // Углы рисуются не больше чем тремя полосками: так в разы меньше вызовов отрисовки на слабых телефонах.
        int n = Math.min(r, 3);
        for (int b = 0; b < n; b++) {
            int y0 = b * r / n;
            int y1 = (b + 1) * r / n;
            if (y1 <= y0) {
                continue;
            }
            double d = r - (y0 + y1) / 2.0;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
            g.fill(x + inset, y + y0, x + w - inset, y + y1, color);
            g.fill(x + inset, y + h - y1, x + w - inset, y + h - y0, color);
        }
    }
}
