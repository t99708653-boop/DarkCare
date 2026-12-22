package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Список включённых модулей в правом верхнем углу. */
public final class ModuleList extends DcModule {
    public ModuleList() {
        super("module_list", "Список модулей", "Показывает включённые модули справа сверху", Category.HUD, true);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker deltaTracker, Minecraft mc) {
        Font font = mc.font;
        List<DcModule> active = new ArrayList<>();
        for (DcModule m : ModuleManager.all()) {
            if (m.isEnabled() && m != this && m.category != Category.HUD) {
                active.add(m);
            }
        }
        active.sort(Comparator.comparingInt((DcModule m) -> font.width(dev.darkcare.util.UiFont.c(m.name))).reversed());
        int screenW = mc.getWindow().getGuiScaledWidth();
        int y = 4;
        for (DcModule m : active) {
            int w = font.width(dev.darkcare.util.UiFont.c(m.name));
            int x = screenW - w - 8;
            g.fill(x - 3, y, screenW - 2, y + 11, 0x9A101018);
            g.fill(screenW - 4, y, screenW - 2, y + 11, GuiTheme.accent());
            g.drawString(font, dev.darkcare.util.UiFont.c(m.name), x, y + 2, 0xFFD8D8EC);
            y += 11;
        }
    }
}
