package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.FpsMeter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;

/** Информационная панель: координаты, направление, FPS, пинг. */
public final class InfoHud extends DcModule {
    public final BoolSetting coords = add(new BoolSetting("coords", "Координаты", true));
    public final BoolSetting direction = add(new BoolSetting("direction", "Направление", true));
    public final BoolSetting fps = add(new BoolSetting("fps", "FPS", true));
    public final BoolSetting ping = add(new BoolSetting("ping", "Пинг", true));

    private static int bottom = 22;

    /** Нижняя граница панели: под ней рисуются другие мини-окна. */
    public static int bottom() {
        return (Modules.INFO_HUD != null && Modules.INFO_HUD.isEnabled()) ? bottom + 4 : 22;
    }

    public InfoHud() {
        super("info_hud", "Инфо-панель", "Координаты, направление, FPS и пинг под ватермарком", Category.HUD, true);
        movable = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker deltaTracker, Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        if (coords.get()) {
            lines.add("XYZ  " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " "
                    + (int) Math.floor(p.getZ()));
        }
        if (direction.get()) {
            lines.add("Курс  " + p.getDirection().getName());
        }
        if (fps.get() && !DynamicIsland.owns()) {
            lines.add("FPS  " + FpsMeter.get());
        }
        if (ping.get()) {
            int latency = Compat.ping(mc);
            if (latency >= 0) {
                lines.add("Пинг  " + latency + " мс");
            }
        }
        if (lines.isEmpty()) {
            bottom = 22;
            return;
        }
        Font font = mc.font;
        int width = 0;
        for (String s : lines) {
            width = Math.max(width, font.width(dev.darkcare.util.UiFont.c(s)));
        }
        int[] pos = place(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), width + 10, lines.size() * 10 + 4, 4, 22);
        int x = pos[0];
        int y = pos[1];
        g.fill(x, y, x + width + 10, y + lines.size() * 10 + 4, 0xB0101018);
        g.fill(x, y, x + 2, y + lines.size() * 10 + 4, GuiTheme.accent());
        bottom = y + lines.size() * 10 + 4;
        int ty = y + 3;
        for (String s : lines) {
            g.drawString(font, dev.darkcare.util.UiFont.c(s), x + 6, ty, 0xFFD8D8EC);
            ty += 10;
        }
    }
}
