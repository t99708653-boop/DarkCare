package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.waypoint.Waypoint;
import dev.darkcare.waypoint.WaypointManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Метки: рядом с прицелом стрелка в сторону метки и расстояние до неё. Метки создаются во вкладке "Метки". */
public final class Waypoints extends DcModule {
    private static final int[] COLORS = {0xFFFF6B6B, 0xFF4ECDC4, 0xFFFFD93D};

    public final NumberSetting count = add(new NumberSetting("count", "Сколько меток показывать", 3, 1, 3, 1));
    public final NumberSetting radius = add(new NumberSetting("ring", "Расстояние стрелки от прицела", 34, 20, 70, 2));
    public final BoolSetting hideNear = add(new BoolSetting("hide_near", "Скрывать, когда ближе 5 блоков", true));

    public Waypoints() {
        super("waypoints", "Метки", "Стрелка у прицела к вашим меткам с названием и расстоянием", Category.HUD, true);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null || WaypointManager.all().isEmpty()) {
            return;
        }
        String dim = WaypointManager.currentDim();
        List<Waypoint> list = new ArrayList<>();
        for (Waypoint w : WaypointManager.all()) {
            if (w.visible && (w.dim.isEmpty() || w.dim.equals(dim))) {
                list.add(w);
            }
        }
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        list.sort(Comparator.comparingDouble(w -> Math.hypot(w.x + 0.5 - px, w.z + 0.5 - pz)));
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        float yaw = mc.player.getYRot();
        int shown = 0;
        for (Waypoint w : list) {
            if (shown >= count.getInt()) {
                break;
            }
            double dx = w.x + 0.5 - px;
            double dz = w.z + 0.5 - pz;
            double dist = Math.hypot(dx, dz);
            if (hideNear.get() && dist < 5) {
                continue;
            }
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            double rel = Math.toRadians(((bearing - yaw) % 360 + 540) % 360 - 180);
            int col = COLORS[shown % COLORS.length];
            double r = radius.get();
            int ax = cx + (int) Math.round(Math.sin(rel) * r);
            int ay = cy - (int) Math.round(Math.cos(rel) * r);

            g.pose().pushMatrix();
            g.pose().translate(ax, ay);
            g.pose().rotate((float) rel);
            for (int i = 0; i < 9; i++) {
                int half = i / 2;
                g.fill(-half, -5 + i, half + 1, -4 + i, col);
            }
            g.pose().popMatrix();

            String label = w.name + "  " + (int) Math.round(dist) + "м";
            int tw = mc.font.width(dev.darkcare.util.UiFont.c(label));
            int tx = ax - tw / 2;
            int ty = ay + 8;
            g.fill(tx - 2, ty - 1, tx + tw + 2, ty + 9, 0x90000000);
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(label), tx, ty, col);
            shown++;
        }
    }
}
