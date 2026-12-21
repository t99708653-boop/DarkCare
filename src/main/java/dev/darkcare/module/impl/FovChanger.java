package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.NumberSetting;

/** Фиксированный FOV. Диапазон ванильный (30..110); применяется через {@code FovController}. */
public final class FovChanger extends DcModule {
    public final NumberSetting fov = add(new NumberSetting("fov", "Угол обзора", 90, 30, 110, 1));

    public FovChanger() {
        super("fov", "FOV", "Фиксирует угол обзора независимо от настроек видео", Category.CAMERA, false);
    }

    public double fov() {
        return fov.get();
    }
}
