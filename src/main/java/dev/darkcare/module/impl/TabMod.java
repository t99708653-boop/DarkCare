package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;

import java.util.List;
import dev.darkcare.setting.NumberSetting;

/** Список игроков (Tab): размер, сдвиг и значок DC слева от ника. */
public final class TabMod extends DcModule {
    public final BoolSetting badge = add(new BoolSetting("badge", "Значок DC слева от ника", true));
    public final NumberSetting scale = add(new NumberSetting("scale", "Размер", 1.0, 0.5, 1.5, 0.1));
    public final NumberSetting offsetY = add(new NumberSetting("offset_y", "Сдвиг по вертикали", 0, -20, 60, 2));

    public final BoolSetting animation = add(new BoolSetting("animation", "Анимация появления", true));
    public final ModeSetting animStyle = add(new ModeSetting("anim_style", "Стиль анимации", List.of("Сверху", "Масштаб", "Сверху и масштаб"), 2));

    public final ModeSetting style = add(new ModeSetting("style", "Оформление", List.of("Ванильное", "Скруглённое тёмное", "Скруглённое стекло"), 0));
    public final NumberSetting radius = add(new NumberSetting("radius", "Скругление", 8, 2, 14, 1));
    public final BoolSetting faces = add(new BoolSetting("faces", "Головы игроков", true));
    public final BoolSetting ping = add(new BoolSetting("ping", "Пинг числом", true));

    public TabMod() {
        super("tab", "Таб", "Список игроков: размер, положение и значок DarkCare", Category.HUD, true);
    }
}
