package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;

/** Убирает тряску камеры при получении урона (читается миксином GameRenderer). */
public final class NoHurtCam extends DcModule {
    public NoHurtCam() {
        super("no_hurt_cam", "Без тряски камеры", "Камера не дёргается при получении урона", Category.CAMERA, false);
    }

    public static boolean active() {
        return Modules.NO_HURT_CAM != null && Modules.NO_HURT_CAM.isEnabled();
    }
}
