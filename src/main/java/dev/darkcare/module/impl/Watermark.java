package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.FpsMeter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Watermark extends DcModule {
    public final BoolSetting showFps = add(new BoolSetting("show_fps", "Показывать FPS", true));

    public Watermark() {
        super("watermark", "Ватермарк", "Название мода и FPS в углу экрана", Category.HUD, true);
        movable = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker deltaTracker, Minecraft mc) {
        Font font = mc.font;
        String brand = "DarkCare";
        String tail = showFps.get() && !DynamicIsland.owns() ? "  " + FpsMeter.get() + " FPS" : "";
        int w = font.width(dev.darkcare.util.UiFont.c(brand)) + font.width(dev.darkcare.util.UiFont.c(tail)) + 10;
        int[] pos = place(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), w, 14, 4, 4);
        int x = pos[0];
        int y = pos[1];
        g.fill(x, y, x + w, y + 14, 0xB0101018);
        g.fill(x, y, x + 2, y + 14, GuiTheme.accent());
        g.drawString(font, dev.darkcare.util.UiFont.c(brand), x + 6, y + 3, 0xFFB794F6);
        if (!tail.isEmpty()) {
            g.drawString(font, dev.darkcare.util.UiFont.c(tail), x + 6 + font.width(dev.darkcare.util.UiFont.c(brand)), y + 3, 0xFFC8C8DC);
        }
    }
}
