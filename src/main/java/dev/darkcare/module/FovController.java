package dev.darkcare.module;

import net.minecraft.client.Minecraft;

/**
 * Единая точка управления FOV: и "FOV", и "Зум" работают через ванильную настройку,
 * поэтому диапазон ограничен ванильными 30..110. Оригинальное значение возвращается при выходе.
 */
public final class FovController {
    private static boolean controlling;
    private static int original;
    private static double current;

    private FovController() {
    }

    public static void tick(Minecraft mc) {
        if (mc.options == null || Modules.ZOOM == null || Modules.FOV == null) {
            return;
        }
        boolean zoom = Modules.ZOOM.isEnabled() && mc.screen == null && Modules.ZOOM.isHeld();
        boolean custom = Modules.FOV.isEnabled();
        if (!zoom && !custom && !controlling) {
            return;
        }
        int live = mc.options.fov().get();
        if (!controlling) {
            original = live;
            current = live;
            controlling = true;
        }
        double target;
        if (zoom) {
            target = Modules.ZOOM.zoomFov();
        } else if (custom) {
            target = Modules.FOV.fov();
        } else {
            target = original;
        }
        double diff = target - current;
        current = Math.abs(diff) < 0.6 ? target : current + diff * 0.35;
        int value = (int) Math.max(30, Math.min(110, Math.round(current)));
        if (value != live) {
            mc.options.fov().set(value);
        }
        if (!zoom && !custom && value == original) {
            controlling = false;
        }
    }

    /** Вернуть FOV игрока при выключении игры. */
    public static void restore(Minecraft mc) {
        if (controlling && mc.options != null) {
            mc.options.fov().set(original);
            controlling = false;
        }
    }
}
