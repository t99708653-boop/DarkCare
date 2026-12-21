package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.KeyMapping;

/** Плавный зум, пока зажата клавиша (по умолчанию C, меняется в управлении). */
public final class Zoom extends DcModule {
    public final NumberSetting zoomFov = add(new NumberSetting("zoom_fov", "FOV при зуме", 30, 30, 70, 1));

    /** Назначается при инициализации мода. */
    public KeyMapping key;

    public Zoom() {
        super("zoom", "Зум", "Приближение при зажатой клавише (по умолчанию C)", Category.CAMERA, true);
    }

    public boolean isHeld() {
        return key != null && key.isDown();
    }

    public double zoomFov() {
        return zoomFov.get();
    }
}
